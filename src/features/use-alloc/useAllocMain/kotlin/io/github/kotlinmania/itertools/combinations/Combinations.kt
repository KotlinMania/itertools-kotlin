// port-lint: source combinations.rs
package io.github.kotlinmania.itertools.combinations

import io.github.kotlinmania.itertools.adaptors.checkedBinomial
import io.github.kotlinmania.itertools.lazybuffer.LazyBuffer
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.array.fromFn
import io.github.kotlinmania.rustlang.core.borrow.BorrowMut
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * Iterator for `Vec` valued combinations returned by [`combinations`](Itertools.combinations)
 */
public typealias Combinations<I> = CombinationsGeneric<I, Vec<Int, Global>, Item>

/**
 * Iterator for const generic combinations returned by [`arrayCombinations`](Itertools.arrayCombinations)
 */
public typealias ArrayCombinations<I> = CombinationsGeneric<I, IntArray, Item>

/**
 * Create a new `Combinations` from a clonable iterator.
 */
public fun <Item, I : Iterator<Item>> combinations(iter: I, k: Int): Combinations<I> = CombinationsGeneric.new(iter, (0 until k).collect())

/**
 * Create a new `ArrayCombinations` from a clonable iterator.
 */
public fun <Item, I : Iterator<Item>> arrayCombinations(iter: I, k: Int = 0): ArrayCombinations<I> = CombinationsGeneric.new(iter, fromFn({ i -> i }))

/**
 * An iterator to iterate through all the `k`-length combinations in an iterator.
 *
 * See [`combinations`](Itertools.combinations) and [`arrayCombinations`](Itertools.arrayCombinations) for more information.
 */
public open class CombinationsGeneric<I : Iterator<Item>, Idx, Item> internal constructor(
    public var indices: Idx,
    poolCtorArg: LazyBuffer<I, Item>,
    public var first: Boolean,
) {
    public var pool: LazyBuffer<I, Item> = poolCtorArg
        internal set

    public open fun clone(): CombinationsGeneric<I, Idx, Item> = CombinationsGeneric(indices = this.indices.clone(), pool = this.pool.clone(), first = this.first.clone())

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Combinations").field("indices", this.indices).field("pool", this.pool).field("first", this.first).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun <I : Iterator<Item>, Idx, Item> invoke(
            indices: Idx,
            pool: LazyBuffer<I, Item>,
            first: Boolean,
        ): CombinationsGeneric<I, Idx, Item> = CombinationsGeneric<I, Idx, Item>(
            indices = indices,
            poolCtorArg = pool,
            first = first,
        )

        /**
         * Constructor with arguments the inner iterator and the initial state for the indices.
         */
        public fun <ItemI, ItemIdx, I : Iterator<Item>, Idx : PoolIndex<ItemI, ItemIdx>> new(iter: I, indices: Idx): CombinationsGeneric<I, Idx, Item> = CombinationsGeneric(indices = indices, pool = LazyBuffer.new(iter), first = true)
    }
}

/**
 * A type holding indices of elements in a pool or buffer of items from an inner iterator
 * and used to pick out different combinations in a generic way.
 */
public interface PoolIndex<T, out Item> : BorrowMut<List<Int>> {
    public fun <I : Iterator<T>> extractItem(pool: LazyBuffer<I, Item>): Item

    public fun len(): Int = this.borrow().len()
}

public fun <T, I : Iterator<T>> Vec<Int, Global>.extractItem(pool: LazyBuffer<I, T>): Vec<T, Global> = pool.getAt(this)

public fun Vec<Int, Global>.len(): Int = this.borrow().len()

public fun <T, I : Iterator<T>> IntArray.extractItemTFromIntArrayk(pool: LazyBuffer<I, T>, k: Int = 0): List<T> = pool.getArray(this, k)

/**
 * Returns the length of a combination produced by this iterator.
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.k(): Int = this.indices.len()

/**
 * Returns the (current) length of the pool from which combination elements are
 * selected. This value can change between invocations of [`next`](Combinations.next).
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.n(): Int = this.pool.len()

/**
 * Returns a reference to the source pool.
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.src(): LazyBuffer<I, ItemI> = this.pool

/**
 * Return the length of the inner iterator and the count of remaining combinations.
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.nAndCount(): Pair<Int, Int> {
    val indices = this.indices
    val pool = this.pool
    val first = this.first
    val n = pool.count()
    return Pair(n, remainingFor(n, first, indices.borrow())!!)
}

/**
 * Initialises the iterator by filling a buffer with elements from the
 * iterator. Returns true if there are no combinations, false otherwise.
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.init(): Boolean {
    this.pool.prefill(this.k())
    val done = this.k() > this.n()
    if (!done) {
        this.first = false
    }
    return done
}

/**
 * Increments indices representing the combination to advance to the next
 * (in lexicographic order by increasing sequence) combination. For example
 * if we have n=4 & k=2 then `[0, 1] -> [0, 2] -> [0, 3] -> [1, 2] -> ...`
 *
 * Returns true if we've run out of combinations, false otherwise.
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.incrementIndices(): Boolean {
    // Borrow once instead of noise each time it's indexed
    val indices = this.indices.borrowMut()
    if (indices.isEmpty()) {
        return true
        // Done
    }
    // Scan from the end, looking for an index to increment
    var i: Int = indices.len() - 1
    // Check if we need to consume more from the iterator
    if (indices[i] == this.pool.len() - 1) {
        this.pool.getNext()
        // may change pool size
    }
    while (indices[i] == i + this.pool.len() - indices.len()) {
        if (i > 0) {
            i -= 1
        } else {
            // Reached the last combination
            return true
        }
    }
    // Increment index, and reset the ones to its right
    indices[i] += 1
    for (j in i + 1 until indices.len()) {
        indices[j] = indices[j - 1] + 1
    }
    // If we've made it this far, we haven't run out of combos
    return false
}

/**
 * Returns the n-th item or the number of successful steps.
 */
public fun <ItemI, ItemIdx, I, Idx : PoolIndex<ItemI, ItemIdx>> CombinationsGeneric<I, Idx, ItemI>.tryNth(n: Int): Result<ItemIdx, Int> {
    val done =
        if (this.first) {
            this.init()
        } else {
            this.incrementIndices()
        }
    if (done) {
        return Result.Err<ItemIdx, Int>(0)
    }
    for (i in 0 until n) {
        if (this.incrementIndices()) {
            return Result.Err<ItemIdx, Int>(i + 1)
        }
    }
    return Result.Ok<ItemIdx, Int>(this.indices.extractItem(this.pool))
}

public fun <ItemI, ItemIdx, I, Idx> CombinationsGeneric<I, Idx, ItemI>.next(): ItemIdx? where Idx : PoolIndex<ItemI, ItemIdx> {
    val done =
        if (this.first) {
            this.init()
        } else {
            this.incrementIndices()
        }
    if (done) {
        return null
    }
    return this.indices.extractItem(this.pool)
}

public fun <ItemI, ItemIdx, I, Idx> CombinationsGeneric<I, Idx, ItemI>.nth(n: Int): ItemIdx? where Idx : PoolIndex<ItemI, ItemIdx> = this.tryNth(n).ok()

public fun <ItemI, ItemIdx, I, Idx> CombinationsGeneric<I, Idx, ItemI>.sizeHint(): Pair<Int, Int?> where Idx : PoolIndex<ItemI, ItemIdx> {
    var (low, upp) = this.pool.sizeHint()
    low = (remainingFor(low, this.first, this.indices.borrow()) ?: Int.MAX_VALUE)
    upp = upp.andThen({ upp1 -> remainingFor(upp1, this.first, this.indices.borrow()) })
    return Pair(low, upp)
}

public fun <ItemI, ItemIdx, I, Idx> CombinationsGeneric<I, Idx, ItemI>.count(): Int where Idx : PoolIndex<ItemI, ItemIdx> = this.nAndCount().second

/**
 * Resets this `Combinations` back to an initial state for combinations of length
 * `k` over the same pool data source. If `k` is larger than the current length
 * of the data pool an attempt is made to prefill the pool so that it holds `k`
 * elements.
 */
public fun <Item, I : Iterator<Item>> Combinations<I>.reset(k: Int) {
    this.first = true
    if (k < this.indices.len()) {
        this.indices.truncate(k)
        for (i in 0 until k) {
            this.indices[i] = i
        }
    } else {
        for (i1 in 0 until this.indices.len()) {
            this.indices[i1] = i1
        }
        this.indices.extend(this.indices.len() until k)
        this.pool.prefill(k)
    }
}

/**
 * For a given size `n`, return the count of remaining combinations or None if it would overflow.
 */
internal fun remainingFor(n: Int, first: Boolean, indices: List<Int>): Int? {
    val k = indices.size
    return if (n < k) {
        0
    } else if (first) {
        checkedBinomial(n, k)
    } else {
        // https://en.wikipedia.org/wiki/CombinatorialNumberSystem
        // http://www.site.uottawa.ca/~lucia/courses/5165-09/GenCombObj.pdf
        // The combinations generated after the current one can be counted by counting as follows:
        // - The subsequent combinations that differ in indices[0]:
        // If subsequent combinations differ in indices[0], then their value for indices[0]
        // must be at least 1 greater than the current indices[0].
        // As indices is strictly monotonically sorted, this means we can effectively choose k values
        // from (n - 1 - indices[0]), leading to binomial(n - 1 - indices[0], k) possibilities.
        // - The subsequent combinations with same indices[0], but differing indices[1]:
        // Here we can choose k - 1 values from (n - 1 - indices[1]) values,
        // leading to binomial(n - 1 - indices[1], k - 1) possibilities.
        // - (...)
        // - The subsequent combinations with same indices[0..=i], but differing indices[i]:
        // Here we can choose k - i values from (n - 1 - indices[i]) values: binomial(n - 1 - indices[i], k - i).
        // Since subsequent combinations can in any index, we must sum up the aforementioned binomial coefficients.
        // Below, `n0` resembles indices[i].
        indices.mapIndexed { index, item -> Pair(index, item) }.tryFold(0, closure@{ sum, (i, n0) ->
            sum.checkedAdd((checkedBinomial(n - 1 - n0, k - i) ?: return@closure null))
        })
    }
}
