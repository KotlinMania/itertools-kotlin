// port-lint: source exactly_one_err.rs
package io.github.kotlinmania.itertools.exactlyoneerr

import io.github.kotlinmania.either.Either
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.result.Result as FmtResult

/**
 * Iterator returned for the error case of `Itertools.exactlyOne()`
 * This iterator yields exactly the same elements as the input iterator.
 *
 * During the execution of `exactlyOne` the iterator must be mutated.  This wrapper
 * effectively "restores" the state of the input iterator when it's handed back.
 *
 * This is very similar to `PutBackN` except this iterator only supports 0-2 elements and does not
 * use a `Vec`.
 */
public open class ExactlyOneError<I, Item> internal constructor(
    firstTwoCtorArg: Either<List<Item>, Item>?,
    public var inner: I,
) : Iterable<Item> where I : Iterator<Item> {
    public var firstTwo: Either<List<Item>, Item>? = firstTwoCtorArg
        internal set

    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@ExactlyOneError.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): ExactlyOneError<I, Item> = ExactlyOneError(firstTwo, inner)

    public open fun additionalLen(): Int =
        when (this.firstTwo) {
            is Either.Left -> 2
            is Either.Right -> 1
            null -> 0
        }

    public open fun next(): Item? =
        run {
            val matchVal = this.firstTwo.also { this.firstTwo = null }
            when {
                matchVal != null && matchVal is Either.Left && matchVal.value.size == 2 -> {
                    val first = matchVal.value[0]
                    val second = matchVal.value[1]
                    this.firstTwo = Either.Right(second)
                    first
                }
                matchVal != null && matchVal is Either.Right -> {
                    val (second1) = matchVal
                    second1
                }
                else -> if (this.inner.hasNext()) this.inner.next() else null
            }
        }

    public open fun sizeHint(): Pair<Int, Int?> = addScalar(Pair(0, null), this.additionalLen())

    public open fun <B> fold(init: B, f: (B, Item) -> B): B {
        var init1 = init
        run {
            val matchVal = this.firstTwo
            when {
                matchVal != null && matchVal is Either.Left && matchVal.value.size == 2 -> {
                    val first = (matchVal as Either.Left<List<Item>, Item>).value[0]
                    val second = (matchVal as Either.Left<List<Item>, Item>).value[1]
                    init1 = f(init1, first)
                    init1 = f(init1, second)
                }
                matchVal != null && matchVal is Either.Right -> {
                    val (second1) = matchVal as Either.Right<List<Item>, Item>
                    init1 = f(init1, second1)
                }
                else -> {}
            }
        }
        return this.inner.fold(init1, f)
    }

    public open fun fmt(f: StringBuilder): FmtResult {
        val additional = this.additionalLen()
        return if (additional > 0) {
            f.append("got at least 2 elements when exactly one was expected")
        } else {
            f.append("got zero elements when exactly one was expected")
        }
    }

    public open fun fmtDebug(f: StringBuilder): FmtResult {
        val dbg = DebugStruct(f, "ExactlyOneError")
        run {
            val matchVal = this.firstTwo
            when {
                matchVal != null && matchVal is Either.Left && matchVal.value.size == 2 -> {
                    val first = (matchVal as Either.Left<List<Item>, Item>).value[0]
                    val second = (matchVal as Either.Left<List<Item>, Item>).value[1]
                    dbg.field("first", first).field("second", second)
                }
                matchVal != null && matchVal is Either.Right -> {
                    val (second1) = matchVal as Either.Right<List<Item>, Item>
                    dbg.field("second", second1)
                }
                else -> {}
            }
        }
        return dbg.field("inner", this.inner).finish()
    }

    public companion object {
        public operator fun <I, Item> invoke(
            firstTwo: Either<List<Item>, Item>?,
            inner: I,
        ): ExactlyOneError<I, Item> where I : Iterator<Item> = ExactlyOneError<I, Item>(
            firstTwoCtorArg = firstTwo,
            inner = inner,
        )

        /**
         * Creates a new `ExactlyOneErr` iterator.
         */
        public fun <Item, I> new(firstTwo: Either<List<Item>, Item>?, inner: I): ExactlyOneError<I, Item> where I : Iterator<Item> = ExactlyOneError(firstTwo = firstTwo, inner = inner)
    }
}
