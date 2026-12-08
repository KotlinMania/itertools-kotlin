// port-lint: source grouping_map.rs
package io.github.kotlinmania.itertools.groupingmap

import io.github.kotlinmania.itertools.adaptors.map.MapSpecialCase
import io.github.kotlinmania.itertools.minmax.MinMaxResult
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.traits.collect.Extend
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.ops.arith.Add
import io.github.kotlinmania.rustlang.core.ops.arith.Mul
import io.github.kotlinmania.rustlang.core.result.Result

public typealias Out<V, K> = Pair<K, V>

/**
 * A wrapper to allow for an easy [`intoGroupingMapBy`](Itertools.intoGroupingMapBy)
 */
public typealias MapForGrouping<I, F> = MapSpecialCase<I, GroupingMapFn<F>>

public open class GroupingMapFn<F>(
    public var value: F,
) {
    public var field0: F
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): GroupingMapFn<F> = GroupingMapFn(value)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "GroupingMapFn").finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <V, K> (GroupingMapFn<(V) -> K>).call(v: V): Pair<K, V> = Pair((this.value)(v), v)

public fun <Item, K, I : Iterator<Item>> newMapForGrouping(iter: I, keyMapper: (Item) -> K): MapForGrouping<I, (Item) -> K> = MapSpecialCase(iter = iter, f = GroupingMapFn(keyMapper))

/**
 * Creates a new `GroupingMap` from `iter`
 */
public fun <I, K, V> new(iter: I): GroupingMap<I> where I : Iterator<Pair<K, V>> = GroupingMap(iter = iter)

/**
 * `GroupingMapBy` is an intermediate struct for efficient group-and-fold operations.
 *
 * See [GroupingMap] for more informations.
 */
public typealias GroupingMapBy<I, F> = GroupingMap<MapForGrouping<I, F>>

/**
 * `GroupingMap` is an intermediate struct for efficient group-and-fold operations.
 * It groups elements by their key and at the same time fold each group
 * using some aggregating operation.
 *
 * No method on this struct performs temporary allocations.
 */
public open class GroupingMap<I>(
    public var iter: I,
) {
    public open fun clone(): GroupingMap<I> = GroupingMap(iter)

    public companion object
}

/**
 * This is the generic way to perform any operation on a `GroupingMap`.
 * It's suggested to use this method only to implement custom operations
 * when the already provided ones are not enough.
 *
 * Groups elements from the `GroupingMap` source by key and applies `operation` to the elements
 * of each group sequentially, passing the previously accumulated value, a reference to the key
 * and the current element as arguments, and stores the results in an `HashMap`.
 *
 * The `operation` function is invoked on each element with the following parameters:
 *  - the current value of the accumulator of the group if there is currently one;
 *  - a reference to the key of the group this element belongs to;
 *  - the element from the source being aggregated;
 *
 * If `operation` returns `Some(element)` then the accumulator is updated with `element`,
 * otherwise the previous accumulation is discarded.
 *
 * Return a `HashMap` associating the key of each group with the result of aggregation of
 * that group's elements. If the aggregation of the last element of a group discards the
 * accumulator then there won't be an entry associated to that group's key.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val data = Vec.from(listOf(2, 8, 5, 7, 9, 0, 4, 10))
 * val lookup = ArrayDeque(data.asSlice()).intoGroupingMapBy({ n -> n % 4 }).aggregate({ acc, key, value ->
 *     if (value == 0 || value == 10) {
 *         null
 *     } else {
 *         acc.unwrapOr(0) + value
 *     }
 * })
 * check(lookup[0] == 4)
 * // 0 resets the accumulator so only 4 is summed
 * check(lookup[1] == 5 + 9)
 * check(lookup.get(2) == null)
 * // 10 resets the accumulator and nothing is summed afterward
 * check(lookup[3] == 7)
 * check(lookup.len() == 3)
 * // The final keys are only 0, 1 and 2
 * ```
 */
public fun <I, K, V, R> GroupingMap<I>.aggregate(operation: (R?, K, V) -> R?): MutableMap<K, R> where I : Iterator<Pair<K, V>> {
    val destinationMap = mutableMapOf()
    this.iter.forEach({ (key, value) ->
        val acc = destinationMap.remove(key)
        when (val matchVal = operation(acc, key, value)) {
            null -> {}
            else -> {
                val opRes = matchVal
                destinationMap.put(key, opRes)
            }
        }
    })
    return destinationMap
}

/**
 * Groups elements from the `GroupingMap` source by key and applies `operation` to the elements
 * of each group sequentially, passing the previously accumulated value, a reference to the key
 * and the current element as arguments, and stores the results in a new map.
 *
 * `init` is called to obtain the initial value of each accumulator.
 *
 * `operation` is a function that is invoked on each element with the following parameters:
 *  - the current value of the accumulator of the group;
 *  - a reference to the key of the group this element belongs to;
 *  - the element from the source being accumulated.
 *
 * Return a `HashMap` associating the key of each group with the result of folding that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * open class Accumulator(public var acc: Int)
 * val lookup = (1..7).intoGroupingMapBy({ n -> n % 3 }).foldWith({ key, value -> Default.default() }, { param0: Accumulator, key, value ->
 *     val acc = param0.acc
 *     val acc1 = acc + value
 *     Accumulator(acc = acc1)
 * })
 * check(lookup[0].acc == 3 + 6)
 * check(lookup[1].acc == 1 + 4 + 7)
 * check(lookup[2].acc == 2 + 5)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V, R> GroupingMap<I>.foldWith(init: (K, V) -> R, operation: (R, K, V) -> R): MutableMap<K, R> where I : Iterator<Pair<K, V>> =
    this.aggregate({ acc, key, value ->
        val acc1 = (acc ?: init(key, value))
        operation(acc1, key, value)
    })

/**
 * Groups elements from the `GroupingMap` source by key and applies `operation` to the elements
 * of each group sequentially, passing the previously accumulated value, a reference to the key
 * and the current element as arguments, and stores the results in a new map.
 *
 * `init` is the value from which will be cloned the initial value of each accumulator.
 *
 * `operation` is a function that is invoked on each element with the following parameters:
 *  - the current value of the accumulator of the group;
 *  - a reference to the key of the group this element belongs to;
 *  - the element from the source being accumulated.
 *
 * Return a `HashMap` associating the key of each group with the result of folding that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = (1..7).intoGroupingMapBy({ n -> n % 3 }).fold(0, { acc, key, value -> acc + value })
 * check(lookup[0] == 3 + 6)
 * check(lookup[1] == 1 + 4 + 7)
 * check(lookup[2] == 2 + 5)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V, R> GroupingMap<I>.fold(init: R, operation: (R, K, V) -> R, cloneRFn: (R) -> R = { it }): MutableMap<K, R> where I : Iterator<Pair<K, V>> = this.foldWith({ _, _ -> cloneRFn(init) }, operation)

/**
 * Groups elements from the `GroupingMap` source by key and applies `operation` to the elements
 * of each group sequentially, passing the previously accumulated value, a reference to the key
 * and the current element as arguments, and stores the results in a new map.
 *
 * This is similar to [fold] but the initial value of the accumulator is the first element of the group.
 *
 * `operation` is a function that is invoked on each element with the following parameters:
 *  - the current value of the accumulator of the group;
 *  - a reference to the key of the group this element belongs to;
 *  - the element from the source being accumulated.
 *
 * Return a `HashMap` associating the key of each group with the result of folding that group's elements.
 *
 * [fold]: GroupingMap.fold
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = (1..7).intoGroupingMapBy({ n -> n % 3 }).reduce({ acc, key, value -> acc + value })
 * check(lookup[0] == 3 + 6)
 * check(lookup[1] == 1 + 4 + 7)
 * check(lookup[2] == 2 + 5)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.reduce(operation: (V, K, V) -> V): MutableMap<K, V> where I : Iterator<Pair<K, V>> =
    this.aggregate({ acc, key, value ->
        when (acc) {
            null -> value
            else -> {
                val acc1 = acc
                operation(acc1, key, value)
            }
        }
    })

/**
 * See [`reduce`](GroupingMap.reduce).
 */
public fun <I, K, V> GroupingMap<I>.foldFirst(operation: (V, K, V) -> V): MutableMap<K, V> where I : Iterator<Pair<K, V>> = this.reduce(operation)

/**
 * Groups elements from the `GroupingMap` source by key and collects the elements of each group in
 * an instance of `C`. The iteration order is preserved when inserting elements.
 *
 * Return a `HashMap` associating the key of each group with the collection containing that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(0, 1, 2, 3, 4, 5, 6, 2, 3, 6)).intoIter().intoGroupingMapBy({ n -> n % 3 }).collect<HashSet>()
 * check(lookup.get(0) == Vec.from(listOf(0, 3, 6)).intoIter().collect<HashSet>())
 * check(lookup.get(1) == Vec.from(listOf(1, 4)).intoIter().collect<HashSet>())
 * check(lookup.get(2) == Vec.from(listOf(2, 5)).intoIter().collect<HashSet>())
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V, C> GroupingMap<I>.collect(defaultCFn: () -> C): MutableMap<K, C> where I : Iterator<Pair<K, V>>, C : Extend<V> {
    val destinationMap = mutableMapOf()
    this.iter.forEach({ (key, value) ->
        destinationMap.entry(key).orInsertWith(defaultCFn).extend(value, defaultCFn)
    })
    return destinationMap
}

/**
 * Groups elements from the `GroupingMap` source by key and finds the maximum of each group.
 *
 * If several elements are equally maximum, the last element is picked.
 *
 * Returns a `HashMap` associating the key of each group with the maximum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).max()
 * check(lookup.get(0) == 12)
 * check(lookup.get(1) == 7)
 * check(lookup.get(2) == 8)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.max(): MutableMap<K, V> where I : Iterator<Pair<K, V>> = this.maxBy({ _, v1, v2 -> kmCompareValues(v1, v2).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })

/**
 * Groups elements from the `GroupingMap` source by key and finds the maximum of each group
 * with respect to the specified comparison function.
 *
 * If several elements are equally maximum, the last element is picked.
 *
 * Returns a `HashMap` associating the key of each group with the maximum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).maxBy({ key, x, y -> y.cmp(x) })
 * check(lookup.get(0) == 3)
 * check(lookup.get(1) == 1)
 * check(lookup.get(2) == 5)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.maxBy(compare: (K, V, V) -> Ordering): MutableMap<K, V> where I : Iterator<Pair<K, V>> =
    this.reduce({ acc, key, value -> when (compare(key, acc, value)) {
        Ordering.Less, Ordering.Equal -> value
        Ordering.Greater -> acc
    } })

/**
 * Groups elements from the `GroupingMap` source by key and finds the element of each group
 * that gives the maximum from the specified function.
 *
 * If several elements are equally maximum, the last element is picked.
 *
 * Returns a `HashMap` associating the key of each group with the maximum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).maxByKey({ key, value -> value % 4 })
 * check(lookup.get(0) == 3)
 * check(lookup.get(1) == 7)
 * check(lookup.get(2) == 5)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V, CK> GroupingMap<I>.maxByKey(f: (K, V) -> CK): MutableMap<K, V> where I : Iterator<Pair<K, V>> = this.maxBy({ key, v1, v2 -> kmCompareValues(f(key, v1), f(key, v2)).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })

/**
 * Groups elements from the `GroupingMap` source by key and finds the minimum of each group.
 *
 * If several elements are equally minimum, the first element is picked.
 *
 * Returns a `HashMap` associating the key of each group with the minimum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).min()
 * check(lookup.get(0) == 3)
 * check(lookup.get(1) == 1)
 * check(lookup.get(2) == 5)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.min(): MutableMap<K, V> where I : Iterator<Pair<K, V>> = this.minBy({ _, v1, v2 -> kmCompareValues(v1, v2).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })

/**
 * Groups elements from the `GroupingMap` source by key and finds the minimum of each group
 * with respect to the specified comparison function.
 *
 * If several elements are equally minimum, the first element is picked.
 *
 * Returns a `HashMap` associating the key of each group with the minimum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).minBy({ key, x, y -> y.cmp(x) })
 * check(lookup.get(0) == 12)
 * check(lookup.get(1) == 7)
 * check(lookup.get(2) == 8)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.minBy(compare: (K, V, V) -> Ordering): MutableMap<K, V> where I : Iterator<Pair<K, V>> =
    this.reduce({ acc, key, value -> when (compare(key, acc, value)) {
        Ordering.Less, Ordering.Equal -> acc
        Ordering.Greater -> value
    } })

/**
 * Groups elements from the `GroupingMap` source by key and finds the element of each group
 * that gives the minimum from the specified function.
 *
 * If several elements are equally minimum, the first element is picked.
 *
 * Returns a `HashMap` associating the key of each group with the minimum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).minByKey({ key, value -> value % 4 })
 * check(lookup.get(0) == 12)
 * check(lookup.get(1) == 4)
 * check(lookup.get(2) == 8)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V, CK> GroupingMap<I>.minByKey(f: (K, V) -> CK): MutableMap<K, V> where I : Iterator<Pair<K, V>> = this.minBy({ key, v1, v2 -> kmCompareValues(f(key, v1), f(key, v2)).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })

/**
 * Groups elements from the `GroupingMap` source by key and find the maximum and minimum of
 * each group.
 *
 * If several elements are equally maximum, the last element is picked.
 * If several elements are equally minimum, the first element is picked.
 *
 * See [`Itertools.minmax`](Itertools.minmax) for the non-grouping version.
 *
 * Differences from the non grouping version:
 * - It never produces a `MinMaxResult.NoElements`
 * - It doesn't have any speedup
 *
 * Returns a `HashMap` associating the key of each group with the minimum and maximum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 * import itertools.minmaxresult.MinMax
 * import itertools.minmaxresult.OneElement
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).minmax()
 * check(lookup.get(0) == MinMax(3, 12))
 * check(lookup.get(1) == MinMax(1, 7))
 * check(lookup.get(2) == OneElement(5))
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.minmax(): MutableMap<K, MinMaxResult<V>> where I : Iterator<Pair<K, V>> = this.minmaxBy({ _, v1, v2 -> kmCompareValues(v1, v2).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })

/**
 * Groups elements from the `GroupingMap` source by key and find the maximum and minimum of
 * each group with respect to the specified comparison function.
 *
 * If several elements are equally maximum, the last element is picked.
 * If several elements are equally minimum, the first element is picked.
 *
 * It has the same differences from the non-grouping version as `minmax`.
 *
 * Returns a `HashMap` associating the key of each group with the minimum and maximum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 * import itertools.minmaxresult.MinMax
 * import itertools.minmaxresult.OneElement
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).minmaxBy({ key, x, y -> y.cmp(x) })
 * check(lookup.get(0) == MinMax(12, 3))
 * check(lookup.get(1) == MinMax(7, 1))
 * check(lookup.get(2) == OneElement(5))
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.minmaxBy(compare: (K, V, V) -> Ordering): MutableMap<K, MinMaxResult<V>> where I : Iterator<Pair<K, V>> =
    this.aggregate({ acc, key, value ->
        when (acc) {
            is MinMaxResult.OneElement -> {
                check(acc is MinMaxResult.OneElement)
                val (e) = acc
                if (compare(key, value, e) == Ordering.Less) {
                    MinMaxResult.MinMax(value, e)
                } else {
                    MinMaxResult.MinMax(e, value)
                }
            }
            is MinMaxResult.MinMax -> {
                check(acc is MinMaxResult.MinMax)
                val (min, max) = acc
                if (compare(key, value, min) == Ordering.Less) {
                    MinMaxResult.MinMax(value, max)
                } else if (compare(key, value, max) != Ordering.Less) {
                    MinMaxResult.MinMax(min, value)
                } else {
                    MinMaxResult.MinMax(min, max)
                }
            }
            null -> MinMaxResult.OneElement(value)
            is MinMaxResult.NoElements -> error("unreachable")
        }
    })

/**
 * Groups elements from the `GroupingMap` source by key and find the elements of each group
 * that gives the minimum and maximum from the specified function.
 *
 * If several elements are equally maximum, the last element is picked.
 * If several elements are equally minimum, the first element is picked.
 *
 * It has the same differences from the non-grouping version as `minmax`.
 *
 * Returns a `HashMap` associating the key of each group with the minimum and maximum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 * import itertools.minmaxresult.MinMax
 * import itertools.minmaxresult.OneElement
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).minmaxByKey({ key, value -> value % 4 })
 * check(lookup.get(0) == MinMax(12, 3))
 * check(lookup.get(1) == MinMax(4, 7))
 * check(lookup.get(2) == OneElement(5))
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V, CK> GroupingMap<I>.minmaxByKey(f: (K, V) -> CK): MutableMap<K, MinMaxResult<V>> where I : Iterator<Pair<K, V>> = this.minmaxBy({ key, v1, v2 -> kmCompareValues(f(key, v1), f(key, v2)).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })

/**
 * Groups elements from the `GroupingMap` source by key and sums them.
 *
 * This is just a shorthand for `self.reduce(| acc, _, val | acc + val)`.
 * It is more limited than `Iterator.sum` since it doesn't use the `Sum` trait.
 *
 * Returns a `HashMap` associating the key of each group with the sum of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).sum()
 * check(lookup.get(0) == 3 + 9 + 12)
 * check(lookup.get(1) == 1 + 4 + 7)
 * check(lookup.get(2) == 5 + 8)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.sum(): MutableMap<K, V> where I : Iterator<Pair<K, V>>, V : Add<V, V> = this.reduce({ acc, _, value -> acc + value })

/**
 * Groups elements from the `GroupingMap` source by key and multiply them.
 *
 * This is just a shorthand for `self.reduce(| acc, _, val | acc * val)`.
 * It is more limited than `Iterator.product` since it doesn't use the `Product` trait.
 *
 * Returns a `HashMap` associating the key of each group with the product of that group's elements.
 *
 * ```kotlin
 * import itertools.Itertools
 *
 * val lookup = Vec.from(listOf(1, 3, 4, 5, 7, 8, 9, 12)).intoIter().intoGroupingMapBy({ n -> n % 3 }).product()
 * check(lookup.get(0) == 3 * 9 * 12)
 * check(lookup.get(1) == 1 * 4 * 7)
 * check(lookup.get(2) == 5 * 8)
 * check(lookup.len() == 3)
 * ```
 */
public fun <I, K, V> GroupingMap<I>.product(): MutableMap<K, V> where I : Iterator<Pair<K, V>>, V : Mul<V, V> = this.reduce({ acc, _, value -> acc * value })
