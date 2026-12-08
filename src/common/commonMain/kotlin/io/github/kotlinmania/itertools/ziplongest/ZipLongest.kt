// port-lint: source zip_longest.rs
package io.github.kotlinmania.itertools.ziplongest

import io.github.kotlinmania.itertools.eitherorboth.EitherOrBoth
import io.github.kotlinmania.itertools.sizehint.max
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.option.Option
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

// ZipLongest originally written by SimonSapin,
// and dedicated to itertools https://github.com/rust-lang/rust/pull/19283

/**
 * An iterator which iterates two other iterators simultaneously
 * and wraps the elements in [EitherOrBoth].
 *
 * This iterator is *fused*.
 *
 * See [`zipLongest`](Itertools.zipLongest) for more information.
 */
public open class ZipLongest<T, U>(
    public var a: Fuse<T>,
    public var b: Fuse<U>,
) : Iterable<EitherOrBoth<Item, Item>> {
    override fun iterator(): Iterator<EitherOrBoth<Item, Item>> = object : AbstractIterator<EitherOrBoth<Item, Item>>() {
        override fun computeNext() {
            when (val v = this@ZipLongest.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): ZipLongest<T, U> = ZipLongest(a, b)

    public open fun next(): EitherOrBoth<ItemT, ItemU>? =
        run {
            val matchVal = Pair(this.a.next(), this.b.next())
            when {
                matchVal.first == null && matchVal.second == null -> null
                matchVal.first != null && matchVal.second == null -> {
                    val a = matchVal.first!!
                    Option.Some<A?>(a.left())
                }
                matchVal.first == null && matchVal.second != null -> {
                    val b = matchVal.second!!
                    Option.Some<B?>(b.right())
                }
                else -> {
                    val a1 = matchVal.first!!
                    val b1 = matchVal.second!!
                    a1.both(b1)
                }
            }
        }

    public open fun sizeHint(): Pair<Int, Int?> = max(this.a.sizeHint(), this.b.sizeHint())

    public open fun <B> fold(init: B, f: (B, EitherOrBoth<ItemT, ItemU>) -> B): B {
        var a = this.a
        var b = this.b
        val res =
            a.tryFold(init, { init1, a1 -> when (val matchVal = b.next()) {
                null -> Result.Err(f(init1, a1.left()))
                else -> {
                    val b1 = matchVal
                    Result.Ok(f(init1, a1.both(b1)))
                }
            } })
        return when (res) { is Result.Ok -> {
            val acc = res.okValue()
            b.map({ EitherOrBoth.Right(it) }).fold(acc, f)
        }; is Result.Err -> {
            val acc1 = res.errValue()
            a.map({ EitherOrBoth.Left(it) }).fold(acc1, f)
        } }
    }

    public open fun nextBack(): EitherOrBoth<ItemT, ItemU>? =
        when (kmCompareValues(this.a.len(), this.b.len()).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } }) {
            Equal -> run {
                val matchVal = Pair(this.a.nextBack(), this.b.nextBack())
                when {
                    matchVal.first == null && matchVal.second == null -> null
                    matchVal.first != null && matchVal.second != null -> {
                        val a = matchVal.first!!
                        val b = matchVal.second!!
                        a.both(b)
                    }
                    // These can only happen if .len() is inconsistent with .nextBack()
                    matchVal.first != null && matchVal.second == null -> {
                        val a1 = matchVal.first!!
                        Option.Some<A?>(a1.left())
                    }
                    else -> {
                        val b1 = matchVal.second!!
                        Option.Some<B?>(b1.right())
                    }
                }
            }
            Greater -> this.a.nextBack()?.let({ EitherOrBoth.Left(it) })
            Less -> this.b.nextBack()?.let({ EitherOrBoth.Right(it) })
        }

    public open fun <B> rfold(init: B, f: (B, EitherOrBoth<ItemT, ItemU>) -> B): B {
        var init1 = init
        var a = this.a
        var b = this.b
        val aLen = a.len()
        val bLen = b.len()
        when (kmCompareValues(aLen, bLen).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } }) {
            Equal -> {}
            Greater -> {
                init1 = a.byRef().rev().take(aLen - bLen)?.let({ EitherOrBoth.Left(it) }).fold(init1, f)
            }
            Less -> {
                init1 = b.byRef().rev().take(bLen - aLen)?.let({ EitherOrBoth.Right(it) }).fold(init1, f)
            }
        }
        return a.rfold(init1, { acc, itemA ->
            f(acc, itemA.both(b.nextBack()!!))
        })
    }

    public companion object
}

/**
 * Create a new `ZipLongest` iterator.
 */
public fun <ItemT, ItemU, T, U> zipLongest(a: T, b: U): ZipLongest<T, U> = ZipLongest(a = a.fuse(), b = b.fuse())
