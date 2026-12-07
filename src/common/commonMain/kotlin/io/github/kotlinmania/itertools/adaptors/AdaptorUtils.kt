package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.SizeHint

/**
 * Shared lazy double-ended cursor over a single-ended Kotlin [Iterator].
 *
 * Forward-only iteration stays completely lazy (O(1) memory, works on infinite
 * iterators). Calling any back-facing method materializes the remaining unread
 * items once into an [ArrayDeque] shared by both front and back operations so
 * mixed `next()` / `nextBack()` calls never double-yield, skip, or drop items.
 */
internal class DoubleEndedSource<T>(
    private val iter: Iterator<T>,
) {
    private var deque: ArrayDeque<T>? = null

    private fun ensureDeque(): ArrayDeque<T> {
        val existing = deque
        if (existing != null) return existing
        val materialized = ArrayDeque<T>()
        while (iter.hasNext()) {
            materialized.addLast(iter.next())
        }
        deque = materialized
        return materialized
    }

    fun hasNext(): Boolean {
        val d = deque
        return if (d != null) d.isNotEmpty() else iter.hasNext()
    }

    fun nextFront(): T {
        val d = deque
        if (d != null) {
            if (d.isEmpty()) throw NoSuchElementException()
            return d.removeFirst()
        }
        return iter.next()
    }

    fun hasBack(): Boolean = ensureDeque().isNotEmpty()

    fun remainingCountForBack(): Int = ensureDeque().size

    fun nextBack(): T {
        val d = ensureDeque()
        if (d.isEmpty()) throw NoSuchElementException()
        return d.removeLast()
    }
}

internal fun sizeHintOf(it: Any?): SizeHint =
    when (it) {
        is Collection<*> -> SizeHint(it.size, it.size)
        is Interleave<*> -> it.sizeHint()
        is InterleaveShortest<*> -> it.sizeHint()
        is PutBack<*> -> it.sizeHint()
        is Product<*, *> -> it.sizeHint()
        is MultiProduct<*> -> it.sizeHint()
        is TakeWhileRef<*> -> it.sizeHint()
        is WhileSome<*> -> it.sizeHint()
        is Tuple1Combination<*> -> it.sizeHint()
        is Tuple2Combination<*> -> it.sizeHint()
        is Tuple3Combination<*> -> it.sizeHint()
        is BaseTupleKCombination<*> -> it.sizeHint()
        is TupleCombinations<*, *> -> it.sizeHint()
        is FilterOk<*, *> -> it.sizeHint()
        is FilterMapOk<*, *, *> -> it.sizeHint()
        is Positions<*> -> it.sizeHint()
        is Update<*> -> it.sizeHint()
        is CoalesceBy<*> -> it.sizeHint()
        is DedupBy<*> -> it.sizeHint()
        is DedupByWithCount<*> -> it.sizeHint()
        is MapSpecialCase<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.RepeatN<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.MultiPeek<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.PeekNth<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.ZipLongest<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.ZipEq<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.DuplicatesBy<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.UniqueBy<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.Powerset<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.MergeBy<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.MergeJoinBy<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.KMergeBy<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.TakeWhileInclusive<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.PadUsing<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.PutBackN<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.WithPosition<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.Permutations<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.Combinations<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.CombinationsWithReplacement<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.FlattenOk<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.ProcessResults<*, *> -> it.sizeHint()
        is io.github.kotlinmania.itertools.ExactlyOneError<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.IntersperseWith<*> -> it.sizeHint()
        is io.github.kotlinmania.itertools.Tee<*> -> it.sizeHint()
        else -> SizeHint(0, null)
    }
