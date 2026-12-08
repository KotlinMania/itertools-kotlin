// port-lint: source minmax.rs
package io.github.kotlinmania.itertools.minmax

/**
 * `MinMaxResult` is an enum returned by `minmax`.
 *
 * See [`minmax`](Itertools.minmax) for more detail.
 */
public sealed class MinMaxResult<T> {
    /**
     * Empty iterator
     */
    public class NoElements<T>() : MinMaxResult<T>()
    /**
     * Iterator with one element, so the minimum and maximum are the same
     */
    public data class OneElement<T>(public var value: T) : MinMaxResult<T>()
    /**
     * More than one element in the iterator, the first element is not larger
     * than the second
     */
    public data class MinMax<T>(public var field0: T, public var field1: T) : MinMaxResult<T>()

    public fun rustEquals(other: MinMaxResult<T>): Boolean = this == other

    /**
     * `intoOption` creates an `Option` of type `(T, T)`. The returned `Option`
     * has variant `None` if and only if the `MinMaxResult` has variant
     * `NoElements`. Otherwise `Some((x, y))` is returned where `x <= y`.
     * If the `MinMaxResult` has variant `OneElement(x)`, performing this
     * operation will make one clone of `x`.
     *
     * # Examples
     *
     * ```kotlin
     * import itertools.MinMaxResult
     * import itertools.minmaxresult.MinMax
     * import itertools.minmaxresult.NoElements
     * import itertools.minmaxresult.OneElement
     *
     * val r: MinMaxResult<Int> = NoElements
     * check(r.intoOption() == null)
     * val r1 = OneElement(1)
     * check(r1.intoOption() == Pair(1, 1))
     * val r2 = MinMax(1, 2)
     * check(r2.intoOption() == Pair(1, 2))
     * ```
     */
    public open fun intoOption(cloneTFn: (T) -> T = { it }): Pair<T, T>? =
        when (this) {
            is MinMaxResult.NoElements -> null
            is MinMaxResult.OneElement -> {
                val (x) = this
                Pair(cloneTFn(x), x)
            }
            is MinMaxResult.MinMax -> {
                val (x1, y) = this
                Pair(x1, y)
            }
        }
}

/**
 * Implementation guts for `minmax` and `minmaxByKey`.
 */
public fun <Item, I, K> minmaxImpl(it: I, keyFor: (Item) -> K, lt: (Item, Item, K, K) -> Boolean): MinMaxResult<Item> where I : Iterator<Item> {
    val tupleVal = when (val matchVal = if (it.hasNext()) it.next() else null) {
        null -> { return MinMaxResult.NoElements() }
        else -> {
            val x = matchVal
            when (val matchVal1 = if (it.hasNext()) it.next() else null) {
                null -> { return MinMaxResult.OneElement(x) }
                else -> {
                    val y = matchVal1
                    val xk = keyFor(x)
                    val yk = keyFor(y)
                    if (!lt(y, x, yk, xk)) {
                        listOf(x, y, xk, yk)
                    } else {
                        listOf(y, x, yk, xk)
                    }
                }
            }
        }
    }
    var min = tupleVal[0]
    var max = tupleVal[1]
    var minKey = tupleVal[2]
    var maxKey = tupleVal[3]
    while (true) {
        // `first` and `second` are the two next elements we want to look
        // at.  We first compare `first` and `second` (#1). The smaller one
        // is then compared to current minimum (#2). The larger one is
        // compared to current maximum (#3). This way we do 3 comparisons
        // for 2 elements.
        val first =
            when (val matchVal2 = if (it.hasNext()) it.next() else null) {
                null -> { break }
                else -> {
                    val x1 = matchVal2
                    x1
                }
            }
        val second =
            when (val matchVal3 = if (it.hasNext()) it.next() else null) {
                null -> {
                    val firstKey = keyFor(first)
                    if (lt(first, min, firstKey, minKey)) {
                        min = first
                    } else if (!lt(first, max, firstKey, maxKey)) {
                        max = first
                    }
                    break
                }
                else -> {
                    val x2 = matchVal3
                    x2
                }
            }
        val firstKey1 = keyFor(first)
        val secondKey = keyFor(second)
        if (!lt(second, first, secondKey, firstKey1)) {
            if (lt(first, min, firstKey1, minKey)) {
                min = first
                minKey = firstKey1
            }
            if (!lt(second, max, secondKey, maxKey)) {
                max = second
                maxKey = secondKey
            }
        } else {
            if (lt(second, min, secondKey, minKey)) {
                min = second
                minKey = secondKey
            }
            if (!lt(first, max, firstKey1, maxKey)) {
                max = first
                maxKey = firstKey1
            }
        }
    }
    return MinMaxResult.MinMax(min, max)
}
