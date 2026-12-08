// port-lint: source k_smallest.rs
package io.github.kotlinmania.itertools.ksmallest

import io.github.kotlinmania.itertools.combinations.len
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * Consumes a given iterator, returning the minimum elements in **ascending** order.
 */
public fun <Item, I> kSmallestGeneral(iter: I, k: Int, comparator: (Item, Item) -> Ordering): Vec<Item, Global> where I : Iterator<Item> {
    /**
     * Sift the element currently at `origin` away from the root until it is properly ordered.
     *
     * This will leave **larger** elements closer to the root of the heap.
     */
    fun <T> siftDown(heap: MutableList<T>, isLessThan: (T, T) -> Boolean, origin: Int) {
        var origin1 = origin
        fun childrenOf(n: Int): Pair<Int, Int> = Pair(2 * n + 1, 2 * n + 2)
        while (origin1 < heap.size) {
            val (leftIdx, rightIdx) = childrenOf(origin1)
            if (leftIdx >= heap.size) {
                return
            }
            val replacementIdx =
                if (rightIdx < heap.size && isLessThan(heap[leftIdx], heap[rightIdx])) {
                    rightIdx
                } else {
                    leftIdx
                }
            if (isLessThan(heap[origin1], heap[replacementIdx])) {
                heap.swap(origin1, replacementIdx)
                origin1 = replacementIdx
            } else {
                return
            }
        }
    }
    if (k == 0) {
        iter.last()
        return Vec.new()
    }
    if (k == 1) {
        return Vec.from(iter.minBy(comparator).intoIter().toList())
    }
    val iter1 = iter.fuse()
    val storage: Vec<Item, Global> = Vec.from(iter1.byRef().take(k).toList())
    val isLessThan = { a: Any?, b: Item -> comparator(a, b) == Ordering.Less }
    // Rearrange the storage into a valid heap by reordering from the second-bottom-most layer up to the root.
    // Slightly faster than ordering on each insert, but only by a factor of lg(k).
    // The resulting heap has the **largest** item on top.
    for (i in ArrayDeque((0..(storage.len() / 2)).reversed().toList())) {
        siftDown(storage, isLessThan, i)
    }
    iter1.forEach({ value ->
        check(storage.len() == k)
        if (isLessThan(value, storage.get(0))) {
            // Treating this as an push-and-pop saves having to write a sift-up implementation.
            // https://en.wikipedia.org/wiki/BinaryHeap#InsertThenExtract
            storage.set(0, value)
            // We retain the smallest items we've seen so far, but ordered largest first so we can drop the largest efficiently.
            siftDown(storage, isLessThan, 0)
        }
    })
    // Ultimately the items need to be in least-first, strict order, but the heap is currently largest-first.
    // To achieve this, repeatedly,
    // 1) "pop" the largest item off the heap into the tail slot of the underlying storage,
    // 2) shrink the logical size of the heap by 1,
    // 3) restore the heap property over the remaining items.
    var heap = storage.asSlice()
    while (heap.size > 1) {
        val lastIdx = heap.size - 1
        heap.swap(0, lastIdx)
        // Sifting over a truncated slice means that the sifting will not disturb already popped elements.
        heap = ((heap).subList(0, lastIdx))
        siftDown(heap.toMutableList(), isLessThan, 0)
    }
    return storage
}

public fun <Item, I> kSmallestRelaxedGeneral(iter: I, k: Int, comparator: (Item, Item) -> Ordering): Vec<Item, Global> where I : Iterator<Item> {
    if (k == 0) {
        iter.last()
        return Vec.new()
    }
    val iter1 = iter.fuse()
    val buf = Vec.from(iter1.byRef().take(2 * k).toList())
    if (buf.len() < k) {
        buf.sortUnstableBy(comparator)
        return buf
    }
    buf.selectNthUnstableBy(k - 1, comparator)
    buf.truncate(k)
    iter1.forEach(closure@{ value ->
        if (comparator(value, buf.get(k - 1)) != Ordering.Less) {
            return@closure
        }
        check(buf.len() != buf.capacity())
        buf.push(value)
        if (buf.len() == 2 * k) {
            buf.selectNthUnstableBy(k - 1, comparator)
            buf.truncate(k)
        }
    })
    buf.sortUnstableBy(comparator)
    buf.truncate(k)
    return buf
}

public fun <T, K> keyToCmp(key: (T) -> K): (T, T) -> Ordering = { a, b -> kmCompareValues(key(a), key(b)).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }
