// port-lint: source combinations_with_replacement.rs
package io.github.kotlinmania.itertools.combinationswithreplacement

import io.github.kotlinmania.itertools.adaptors.checkedBinomial
import io.github.kotlinmania.itertools.lazybuffer.LazyBuffer
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.saturatingSub
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * An iterator to iterate through all the `n`-length combinations in an iterator, with replacement.
 *
 * See [`combinationsWithReplacement`](Itertools.combinationsWithReplacement)
 * for more information.
 */
public open class CombinationsWithReplacement<I, Item> internal constructor(
    public var indices: List<Int>,
    poolCtorArg: LazyBuffer<I, Item>,
    public var first: Boolean,
) : Iterable<Vec<Item, Global>> where I : Iterator<Item> {
    public var pool: LazyBuffer<I, Item> = poolCtorArg
        internal set

    override fun iterator(): Iterator<Vec<Item, Global>> = object : AbstractIterator<Vec<Item, Global>>() {
        override fun computeNext() {
            when (val v = this@CombinationsWithReplacement.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): CombinationsWithReplacement<I, Item> = CombinationsWithReplacement(indices, pool, first)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "CombinationsWithReplacement").field("indices", this.indices).field("pool", this.pool).field("first", this.first).finish(); Result.Ok<Unit, Error>(Unit) }

    /**
     * Increments indices representing the combination to advance to the next
     * (in lexicographic order by increasing sequence) combination.
     *
     * Returns true if we've run out of combinations, false otherwise.
     */
    public open fun incrementIndices(): Boolean {
        // Check if we need to consume more from the iterator
        // This will run while we increment our first index digit
        this.pool.getNext()
        // Work out where we need to update our indices
        var increment = null
        for ((i, indicesInt) in (this.indices.mapIndexed { index, item -> Pair(index, item) }).asReversed()) {
            if (indicesInt < this.pool.len() - 1) {
                increment = Pair(i, indicesInt + 1)
                break
            }
        }
        return when (increment) {
            // Otherwise, we're done
            null -> true
            // If we can update the indices further
            else -> {
                val incrementFrom = increment.first
                val incrementValue = increment.second
                // We need to update the rightmost non-max value
                // and all those to the right
                ((this.indices).subList(incrementFrom, (this.indices).size)).fill(incrementValue)
                false
            }
        }
    }

    public open fun next(): Vec<Item, Global>? {
        if (this.first) {
            // In empty edge cases, stop iterating immediately
            if (!(this.indices.isEmpty() || this.pool.getNext())) {
                return null
            }
            this.first = false
        } else if (this.incrementIndices()) {
            return null
        }
        return this.pool.getAt(this.indices)
    }

    public open fun nth(n: Int): Vec<Item, Global>? {
        if (this.first) {
            // In empty edge cases, stop iterating immediately
            if (!(this.indices.isEmpty() || this.pool.getNext())) {
                return null
            }
            this.first = false
        } else if (this.incrementIndices()) {
            return null
        }
        for (unused in 0 until n) {
            if (this.incrementIndices()) {
                return null
            }
        }
        return this.pool.getAt(this.indices)
    }

    public open fun sizeHint(): Pair<Int, Int?> {
        var (low, upp) = this.pool.sizeHint()
        low = (remainingFor(low, this.first, this.indices) ?: Int.MAX_VALUE)
        upp = upp.andThen({ upp1 -> remainingFor(upp1, this.first, this.indices) })
        return Pair(low, upp)
    }

    public open fun count(): Int {
        val indices = this.indices
        val pool = this.pool
        val first = this.first
        val n = pool.count()
        return remainingFor(n, first, indices)!!
    }

    public companion object {
        public operator fun <I, Item> invoke(
            indices: List<Int>,
            pool: LazyBuffer<I, Item>,
            first: Boolean,
        ): CombinationsWithReplacement<I, Item> where I : Iterator<Item> = CombinationsWithReplacement<I, Item>(
            indices = indices,
            poolCtorArg = pool,
            first = first,
        )
    }
}

/**
 * Create a new `CombinationsWithReplacement` from a clonable iterator.
 */
public fun <Item, I> combinationsWithReplacement(iter: I, k: Int): CombinationsWithReplacement<I, Item> where I : Iterator<Item> {
    val indices = Vec.fromElem(0, k).intoBoxedSlice()
    val pool: LazyBuffer<I, Item> = LazyBuffer.new(iter)
    return CombinationsWithReplacement(indices = indices, pool = pool, first = true)
}

/**
 * For a given size `n`, return the count of remaining combinations with replacement or None if it would overflow.
 */
internal fun remainingFor(n: Int, first: Boolean, indices: List<Int>): Int? {
    // With a "stars and bars" representation, choose k values with replacement from n values is
    // like choosing k out of k + n − 1 positions (hence binomial(k + n - 1, k) possibilities)
    // to place k stars and therefore n - 1 bars.
    // Example (n=4, k=6): ***|*||** represents [0,0,0,1,3,3].
    val count =
        closure@{ n1: Int, k: Int ->
            val positions =
                if (n1 == 0) {
                    k.saturatingSub(1)
                } else {
                    ((n1 - 1).checkedAdd(k) ?: return@closure null)
                }
            checkedBinomial(positions, k)
        }
    val k = indices.size
    return if (first) {
        count(n, k)
    } else {
        // The algorithm is similar to the one for combinations *without replacement*,
        // except we choose values *with replacement* and indices are *non-strictly* monotonically sorted.
        // The combinations generated after the current one can be counted by counting as follows:
        // - The subsequent combinations that differ in indices[0]:
        // If subsequent combinations differ in indices[0], then their value for indices[0]
        // must be at least 1 greater than the current indices[0].
        // As indices is monotonically sorted, this means we can effectively choose k values with
        // replacement from (n - 1 - indices[0]), leading to count(n - 1 - indices[0], k) possibilities.
        // - The subsequent combinations with same indices[0], but differing indices[1]:
        // Here we can choose k - 1 values with replacement from (n - 1 - indices[1]) values,
        // leading to count(n - 1 - indices[1], k - 1) possibilities.
        // - (...)
        // - The subsequent combinations with same indices[0..=i], but differing indices[i]:
        // Here we can choose k - i values with replacement from (n - 1 - indices[i]) values: count(n - 1 - indices[i], k - i).
        // Since subsequent combinations can in any index, we must sum up the aforementioned binomial coefficients.
        // Below, `n0` resembles indices[i].
        indices.mapIndexed { index, item -> Pair(index, item) }.tryFold(0, closure1@{ sum, (i, n0) ->
            sum.checkedAdd((count(n - 1 - n0, k - i) ?: return@closure1 null))
        })
    }
}
