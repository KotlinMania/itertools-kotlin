// port-lint: source zip_eq_impl.rs
package io.github.kotlinmania.itertools.zipeqimpl

import io.github.kotlinmania.itertools.sizehint.min

/**
 * An iterator which iterates two other iterators simultaneously
 * and panic if they have different lengths.
 *
 * See [`zipEq`](Itertools.zipEq) for more information.
 */
public open class ZipEq<I, J>(
    public var a: I,
    public var b: J,
) : Iterable<Pair<Item, Item>> {
    override fun iterator(): Iterator<Pair<Item, Item>> = object : AbstractIterator<Pair<Item, Item>>() {
        override fun computeNext() {
            when (val v = this@ZipEq.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): ZipEq<I, J> = ZipEq(a, b)

    public open fun next(): Pair<ItemI, ItemJ>? =
        run {
            val matchVal = Pair(if (this.a.hasNext()) this.a.next() else null, if (this.b.hasNext()) this.b.next() else null)
            when {
                matchVal.first == null && matchVal.second == null -> null
                matchVal.first != null && matchVal.second != null -> {
                    val a = matchVal.first!!
                    val b = matchVal.second!!
                    Pair(a, b)
                }
                matchVal.first == null && matchVal.second != null -> {
                    error("itertools: .zip_eq() reached end of one iterator before the other")
                }
                else -> {
                    error("itertools: .zip_eq() reached end of one iterator before the other")
                }
            }
        }

    public open fun sizeHint(): Pair<Int, Int?> = min(Pair(0, null), Pair(0, null))

    public companion object
}

/**
 * Zips two iterators but **panics** if they are not of the same length.
 *
 * [IntoIterator] enabled version of [`Itertools.zipEq`](Itertools.zipEq).
 *
 * ```kotlin
 * import itertools.zipEq
 *
 * val data = listOf(1, 2, 3, 4, 5)
 * for ((a, b) in zipEq(data[0 until data.len() - 1], data[1 until data.size])) {
 *     // loop body
 * }
 * ```
 */
public fun <I, J> zipEq(i: I, j: J): ZipEq<IntoIter, IntoIter> = ZipEq(a = i.iterator(), b = j.iterator())
