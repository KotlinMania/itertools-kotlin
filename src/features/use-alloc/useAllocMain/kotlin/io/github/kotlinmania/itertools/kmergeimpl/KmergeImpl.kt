// port-lint: source kmerge_impl.rs
package io.github.kotlinmania.itertools.kmergeimpl

import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Head element and Tail iterator pair
 *
 * `PartialEq`, `Eq`, `PartialOrd` and `Ord` are implemented by comparing sequences based on
 * first items (which are guaranteed to exist).
 *
 * The meanings of `PartialOrd` and `Ord` are reversed so as to turn the heap used in
 * `KMerge` into a min-heap.
 */
public open class HeadTail<I, Item>(
    public var head: Item,
    public var tail: I,
) where I : Iterator<Item> {
    /**
     * Get the next element and update `head`, returning the old head in `Some`.
     *
     * Returns `None` when the tail is exhausted (only `head` then remains).
     */
    public open fun next(): Item? =
        when (val matchVal = if (this.tail.hasNext()) this.tail.next() else null) {
            null -> {
                null
            }
            else -> {
                val next = matchVal
                (this.head).also { this.head = next }
            }
        }

    /**
     * Hints at the size of the sequence, same as the `Iterator` method.
     */
    public open fun sizeHint(): Pair<Int, Int?> = addScalar(Pair(0, null), 1)

    public open fun clone(): HeadTail<I, Item> = HeadTail(head = this.head.clone(), tail = this.tail.clone())

    public companion object {
        /**
         * Constructs a `HeadTail` from an `Iterator`. Returns `None` if the `Iterator` is empty.
         */
        public fun <Item, I> new(it: I): HeadTail<I, Item>? where I : Iterator<Item> {
            val head = if (it.hasNext()) it.next() else null
            return head.map({ h -> HeadTail(head = h, tail = it) })
        }
    }
}

/**
 * Make `data` a heap (min-heap w.r.t the sorting).
 */
internal fun <T> heapify(data: MutableList<T>, lessThan: (T, T) -> Boolean) {
    for (i in ArrayDeque((0 until data.size / 2).reversed().toList())) {
        siftDown(data, i, lessThan)
    }
}

/**
 * Sift down element at `index` (`heap` is a min-heap wrt the ordering)
 */
internal fun <T> siftDown(heap: MutableList<T>, index: Int, lessThan: (T, T) -> Boolean) {
    check(index <= heap.size)
    var pos = index
    var child = 2 * pos + 1
    // Require the right child to be present
    // This allows to find the index of the smallest child without a branch
    // that wouldn't be predicted if present
    while (child + 1 < heap.size) {
        // pick the smaller of the two children
        // use arithmetic to avoid an unpredictable branch
        child += (if (lessThan(heap[child + 1], heap[child])) 1 else 0)
        // sift down is done if we are already in order
        if (!lessThan(heap[child], heap[pos])) {
            return
        }
        heap.swap(pos, child)
        pos = child
        child = 2 * pos + 1
    }
    // Check if the last (left) child was an only child
    // if it is then it has to be compared with the parent
    if (child + 1 == heap.size && lessThan(heap[child], heap[pos])) {
        heap.swap(pos, child)
    }
}

/**
 * An iterator adaptor that merges an abitrary number of base iterators in ascending order.
 * If all base iterators are sorted (ascending), the result is sorted.
 *
 * Iterator element type is `I.Item`.
 *
 * See [`kmerge`](Itertools.kmerge) for more information.
 */
public typealias KMerge<I> = KMergeBy<I, KMergeByLt, Item>

public interface KMergePredicate<T> {
    public fun kmergePred(a: T, b: T): Boolean
}

public open class KMergeByLt {
    public open fun clone(): KMergeByLt = KMergeByLt()

    public companion object
}

public fun <T> KMergeByLt.kmergePred(a: T, b: T): Boolean = (kmCompareValues(a, b) < 0)

public fun <T> ((T, T) -> Boolean).kmergePred(a: T, b: T): Boolean = this(a, b)

/**
 * Create an iterator that merges elements of the contained iterators using
 * the ordering function.
 *
 * [IntoIterator] enabled version of [`Itertools.kmerge`](Itertools.kmerge).
 *
 * ```kotlin
 * import itertools.kmerge
 *
 * for (elt in kmerge(Vec.from(listOf(Vec.from(listOf(0, 2, 4)), Vec.from(listOf(1, 3, 5)), Vec.from(listOf(6, 7)))))) {
 *     // loop body
 * }
 * ```
 */
public fun <I> kmerge(iterable: I): KMerge<IntoIter> = kmergeBy(iterable, KMergeByLt())

/**
 * An iterator adaptor that merges an abitrary number of base iterators
 * according to an ordering function.
 *
 * Iterator element type is `I.Item`.
 *
 * See [`kmergeBy`](Itertools.kmergeBy) for more
 * information.
 */
public open class KMergeBy<I, F, Item> internal constructor(
    heapCtorArg: Vec<HeadTail<I, Item>, Global>,
    public var lessThan: F,
) where I : Iterator<Item> {
    public var heap: Vec<HeadTail<I, Item>, Global> = heapCtorArg
        internal set

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "KMergeBy").field("heap", this.heap).finish(); Result.Ok<Unit, Error>(Unit) }

    public open fun clone(): KMergeBy<I, F, Item> = KMergeBy(heap = this.heap.clone(), lessThan = this.lessThan.clone())

    public companion object {
        public operator fun <I, F, Item> invoke(
            heap: Vec<HeadTail<I, Item>, Global>,
            lessThan: F,
        ): KMergeBy<I, F, Item> where I : Iterator<Item> = KMergeBy<I, F, Item>(
            heapCtorArg = heap,
            lessThan = lessThan,
        )
    }
}

/**
 * Create an iterator that merges elements of the contained iterators.
 *
 * [IntoIterator] enabled version of [`Itertools.kmergeBy`](Itertools.kmergeBy).
 */
public fun <I, F> kmergeBy(iterable: I, lessThan: F): KMergeBy<IntoIter, F, Item> where F : KMergePredicate<Item> {
    val iter = iterable.iterator()
    val (lower, _) = iter.sizeHint()
    val heap = Vec.withCapacity<T>(lower.toInt())
    heap.extend(iter.mapNotNull({ it -> HeadTail.new(it.intoIter()) }))
    heapify(heap, { a, b -> lessThan.kmergePred(a.head, b.head) })
    return KMergeBy(heap = heap, lessThan = lessThan)
}

public fun <Item, I, F> KMergeBy<I, F, Item>.next(): Item? where I : Iterator<Item>, F : KMergePredicate<Item> {
    if (this.heap.isEmpty()) {
        return null
    }
    val result =
        when (val matchVal = this.heap.get(0).next()) {
            null -> {
                this.heap.swapRemove(0).head
            }
            else -> {
                val next = matchVal
                next
            }
        }
    val lessThan = this.lessThan
    siftDown(this.heap, 0, { a, b ->
        lessThan.kmergePred(a.head, b.head)
    })
    return result
}

public fun <Item, I, F> KMergeBy<I, F, Item>.sizeHint(): Pair<Int, Int?> where I : Iterator<Item>, F : KMergePredicate<Item> = this.heap.map({ i -> i.sizeHint() }).reduce(::add).unwrapOr(Pair(0, 0))
