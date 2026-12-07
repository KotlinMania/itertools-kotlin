// port-lint: source unique_impl.rs
package io.github.kotlinmania.itertools

import io.github.kotlinmania.itertools.adaptors.DoubleEndedSource
import kotlin.jvm.JvmName

/**
 * An iterator adapter to filter out duplicate elements.
 *
 * See `Itertools.uniqueBy` for more information.
 */
public class UniqueBy<T, V> internal constructor(
    private val iter: Iterator<T>,
    private val sourceHint: SizeHint,
    internal val f: (T) -> V,
) : Iterator<T> {
    internal val used: HashMap<V, Unit> = HashMap()
    private val source: DoubleEndedSource<T> = DoubleEndedSource(iter)
    private val buffered: ArrayDeque<T> = ArrayDeque()
    private var iterConsumed: Int = 0
    private var sourceDrained: Boolean = false

    /** Drives the source iterator until either a unique element is buffered or the source is drained. */
    private fun pump(): Boolean {
        if (buffered.isNotEmpty()) return true
        if (sourceDrained) return false
        while (source.hasNext()) {
            val v = source.nextFront()
            iterConsumed += 1
            val key = f(v)
            if (used.put(key, Unit) == null) {
                buffered.addLast(v)
                return true
            }
        }
        sourceDrained = true
        return false
    }

    override fun hasNext(): Boolean = pump()

    override fun next(): T {
        if (!pump()) throw NoSuchElementException()
        return buffered.removeFirst()
    }

    /** Equivalent to upstream size hint, accounting for consumed and buffered items. */
    fun sizeHint(): SizeHint {
        if (sourceDrained) {
            return SizeHint(buffered.size, buffered.size)
        }
        val (lower, upper) = sourceHint
        val remLow = maxOf(0, lower - iterConsumed)
        val remUpper = upper?.let { maxOf(0, it - iterConsumed) }
        val newLow =
            if (buffered.isNotEmpty()) {
                buffered.size
            } else if (remLow > 0 && used.isEmpty()) {
                1
            } else {
                0
            }
        val newUpper = remUpper?.let { it + buffered.size }
        return SizeHint(newLow, newUpper)
    }

    /**
     * Consumes and counts remaining unique elements.
     */
    fun count(): Int {
        val currentUsed = used.size
        while (source.hasNext()) {
            val v = source.nextFront()
            iterConsumed += 1
            used[f(v)] = Unit
        }
        val extra = buffered.size
        buffered.clear()
        sourceDrained = true
        return used.size - currentUsed + extra
    }

    /**
     * Returns the previous unique element from the back, or null when exhausted.
     */
    fun nextBack(): T? {
        if (!sourceDrained) {
            while (source.hasBack()) {
                val v = source.nextBack()
                iterConsumed += 1
                val key = f(v)
                if (used.put(key, Unit) == null) {
                    return v
                }
            }
            sourceDrained = true
        }
        return if (buffered.isNotEmpty()) buffered.removeLast() else null
    }

    companion object {
        fun <T, V> new(iter: Iterator<T>, sourceHint: SizeHint = SizeHint(0, null), f: (T) -> V): UniqueBy<T, V> =
            UniqueBy(iter, sourceHint, f)
    }
}

/** Count the number of new unique keys in iterable (`used` is the set already seen). */
internal fun <K> countNewKeys(used: HashMap<K, Unit>, iterable: Iterable<K>): Int {
    val currentUsed = used.size
    for (key in iterable) {
        used[key] = Unit
    }
    return used.size - currentUsed
}

/** Create a new `UniqueBy` iterator. */
@JvmName("uniqueByIter")
public fun <T, V> uniqueBy(iter: Iterator<T>, sourceHint: SizeHint = SizeHint(0, null), f: (T) -> V): UniqueBy<T, V> =
    UniqueBy(iter, sourceHint, f)

/** Filter duplicate elements from [iterable], comparing by the key produced by [f]. */
@JvmName("uniqueByIterable")
public fun <T, V> uniqueBy(iterable: Iterable<T>, f: (T) -> V): UniqueBy<T, V> =
    uniqueBy(iterable.iterator(), hintOfIterable(iterable), f)

/**
 * An iterator adapter to filter out duplicate elements.
 *
 * See `Itertools.unique` for more information.
 */
public typealias Unique<T> = UniqueBy<T, T>

/** Create a new `Unique` iterator. */
@JvmName("uniqueIter")
public fun <T> unique(iter: Iterator<T>, sourceHint: SizeHint = SizeHint(0, null)): Unique<T> =
    UniqueBy(iter, sourceHint) { it }

/** Filter duplicate elements from [iterable], comparing by identity. */
@JvmName("uniqueIterable")
public fun <T> unique(iterable: Iterable<T>): Unique<T> =
    unique(iterable.iterator(), hintOfIterable(iterable))

private fun hintOfIterable(it: Iterable<*>): SizeHint =
    when (it) {
        is Collection<*> -> SizeHint(it.size, it.size)
        else -> SizeHint(0, null)
    }
