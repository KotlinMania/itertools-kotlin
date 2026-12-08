// port-lint: source format.rs
package io.github.kotlinmania.itertools.format

import io.github.kotlinmania.rustlang.core.cell.Cell
import io.github.kotlinmania.rustlang.core.ffi.cstr.Display
import io.github.kotlinmania.rustlang.core.fmt.Binary
import io.github.kotlinmania.rustlang.core.fmt.Debug
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.LowerExp
import io.github.kotlinmania.rustlang.core.fmt.LowerHex
import io.github.kotlinmania.rustlang.core.fmt.Octal
import io.github.kotlinmania.rustlang.core.fmt.Pointer
import io.github.kotlinmania.rustlang.core.fmt.UpperExp
import io.github.kotlinmania.rustlang.core.fmt.UpperHex
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.result.Result

public fun interface FnCallback {
    public operator fun invoke(arg0: Item, arg1: StringBuilder): Result<Unit, Error>
}

/**
 * Format all iterator elements lazily, separated by `sep`.
 *
 * The format value can only be formatted once, after that the iterator is
 * exhausted.
 *
 * See [`formatWith`](Itertools.formatWith) for more information.
 */
public open class FormatWith<I, F> internal constructor(
    public var sep: String,
    innerCtorArg: Cell<Pair<I, F>?>,
) {
    /**
     * `FormatWith` uses interior mutability because `Display.fmt` takes `self`.
     */
    public var inner: Cell<Pair<I, F>?> = innerCtorArg
        internal set

    public open fun clone(): FormatWith<I, F> {
        open class PutBackOnDrop<I, F>(
            public var into: FormatWith<I, F>,
            public var inner: Pair<I, F>?,
        ) {
            // This ensures we preserve the state of the original `FormatWith` if `Clone` panics
            public open fun drop() {
                this.into.inner.set(this.inner.also { this.inner = null })
            }
        }
        val pbod = PutBackOnDrop(inner = this.inner.take(defaultTFn = { null }), into = this)
        return FormatWith(inner = Cell.new(pbod.inner), sep = this.sep)
    }

    public companion object {
        public operator fun <I, F> invoke(
            sep: String,
            inner: Cell<Pair<I, F>?>,
        ): FormatWith<I, F> = FormatWith<I, F>(
            sep = sep,
            innerCtorArg = inner,
        )
    }
}

/**
 * Format all iterator elements lazily, separated by `sep`.
 *
 * The format value can only be formatted once, after that the iterator is
 * exhausted.
 *
 * See [`format`](Itertools.format)
 * for more information.
 */
public open class Format<I>(
    public var sep: String,
    /**
     * `Format` uses interior mutability because `Display.fmt` takes `self`.
     */
    public var inner: Cell<I?>,
) {
    public open fun format(f: StringBuilder, cb: FnCallback): Result<Unit, Error> {
        var iter =
            when (val matchVal = this.inner.take(defaultTFn = { null })) {
                null -> error("Format: was already formatted once")
                else -> {
                    val t = matchVal
                    t
                }
            }
        when (val matchVal1 = if (iter.hasNext()) iter.next() else null) {
            null -> {}
            else -> {
                val fst = matchVal1
                when (val tryResult = cb(fst, f)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
                when (val tryResult = iter.tryForEach(closure@{ elt ->
                    if (!this.sep.isEmpty()) {
                        f.append(this.sep)
                    }
                    cb(elt, f)
                })) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
            }
        }
        return Result.Ok<Unit, Error>(Unit)
    }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = this.format(f, Display::fmt)

    public open fun fmtDebug(f: StringBuilder): Result<Unit, Error> = this.format(f, Debug::fmt)

    public open fun fmtUpperExp(f: StringBuilder): Result<Unit, Error> = this.format(f, UpperExp::fmt)

    public open fun fmtLowerExp(f: StringBuilder): Result<Unit, Error> = this.format(f, LowerExp::fmt)

    public open fun fmtUpperHex(f: StringBuilder): Result<Unit, Error> = this.format(f, UpperHex::fmt)

    public open fun fmtLowerHex(f: StringBuilder): Result<Unit, Error> = this.format(f, LowerHex::fmt)

    public open fun fmtOctal(f: StringBuilder): Result<Unit, Error> = this.format(f, Octal::fmt)

    public open fun fmtBinary(f: StringBuilder): Result<Unit, Error> = this.format(f, Binary::fmt)

    public open fun fmtPointer(f: StringBuilder): Result<Unit, Error> = this.format(f, Pointer::fmt)

    public open fun clone(): Format<I> {
        open class PutBackOnDrop<I>(
            public var into: Format<I>,
            public var inner: I?,
        ) {
            // This ensures we preserve the state of the original `FormatWith` if `Clone` panics
            public open fun drop() {
                this.into.inner.set(this.inner.also { this.inner = null })
            }
        }
        val pbod = PutBackOnDrop(inner = this.inner.take(defaultTFn = { null }), into = this)
        return Format(inner = Cell.new(pbod.inner), sep = this.sep)
    }

    public companion object
}

public fun <Item, I> newFormat(iter: I, separator: String, f: (Item, (Any) -> Result<Unit, Error>) -> Result<Unit, Error>): FormatWith<I, (Item, (Any) -> Result<Unit, Error>) -> Result<Unit, Error>> where I : Iterator<Item> = FormatWith(sep = separator, inner = Cell.new(Pair(iter, f)))

public fun <Item, I> newFormatDefault(iter: I, separator: String): Format<I> where I : Iterator<Item> = Format(sep = separator, inner = Cell.new(iter))

public fun <Item, I> (FormatWith<I, (Item, (Any) -> Result<Unit, Error>) -> Result<Unit, Error>>).fmt(f: StringBuilder): Result<Unit, Error> where I : Iterator<Item> {
    var (iter, format) =
        when (val matchVal = this.inner.take(defaultTFn = { null })) {
            null -> error("FormatWith: was already formatted once")
            else -> {
                val t = matchVal
                t
            }
        }
    when (val matchVal1 = if (iter.hasNext()) iter.next() else null) {
        null -> {}
        else -> {
            val fst = matchVal1
            when (val tryResult = format(fst, { disp: Any -> disp.fmt(f) })) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
            when (val tryResult = iter.tryForEach(closure1@{ elt ->
                if (!this.sep.isEmpty()) {
                    f.append(this.sep)
                }
                format(elt, { disp: Any -> disp.fmt(f) })
            })) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
        }
    }
    return Result.Ok<Unit, Error>(Unit)
}
