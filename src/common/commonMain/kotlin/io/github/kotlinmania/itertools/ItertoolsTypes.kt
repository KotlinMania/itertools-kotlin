package io.github.kotlinmania.itertools

import io.github.kotlinmania.either.Either
import io.github.kotlinmania.itertools.adaptors.Batching
import io.github.kotlinmania.itertools.adaptors.Coalesce
import io.github.kotlinmania.itertools.adaptors.Dedup
import io.github.kotlinmania.itertools.adaptors.DedupBy
import io.github.kotlinmania.itertools.adaptors.DedupByWithCount
import io.github.kotlinmania.itertools.adaptors.DedupWithCount
import io.github.kotlinmania.itertools.adaptors.FilterMapOk
import io.github.kotlinmania.itertools.adaptors.FilterOk
import io.github.kotlinmania.itertools.adaptors.Interleave
import io.github.kotlinmania.itertools.adaptors.InterleaveShortest
import io.github.kotlinmania.itertools.adaptors.Positions
import io.github.kotlinmania.itertools.adaptors.Product
import io.github.kotlinmania.itertools.adaptors.TakeWhileRef
import io.github.kotlinmania.itertools.adaptors.TupleCombinations
import io.github.kotlinmania.itertools.adaptors.Update
import io.github.kotlinmania.itertools.adaptors.WhileSome
import io.github.kotlinmania.itertools.adaptors.batching
import io.github.kotlinmania.itertools.adaptors.cartesianProduct
import io.github.kotlinmania.itertools.adaptors.coalesce
import io.github.kotlinmania.itertools.adaptors.dedup
import io.github.kotlinmania.itertools.adaptors.dedupBy
import io.github.kotlinmania.itertools.adaptors.dedupByWithCount
import io.github.kotlinmania.itertools.adaptors.dedupWithCount
import io.github.kotlinmania.itertools.adaptors.filterMapOk
import io.github.kotlinmania.itertools.adaptors.filterOk
import io.github.kotlinmania.itertools.adaptors.interleaveShortest
import io.github.kotlinmania.itertools.adaptors.map.MapInto
import io.github.kotlinmania.itertools.adaptors.map.MapOk
import io.github.kotlinmania.itertools.adaptors.map.mapInto
import io.github.kotlinmania.itertools.adaptors.map.mapOk
import io.github.kotlinmania.itertools.adaptors.positions
import io.github.kotlinmania.itertools.adaptors.takeWhileRef
import io.github.kotlinmania.itertools.adaptors.tupleCombinations
import io.github.kotlinmania.itertools.adaptors.update
import io.github.kotlinmania.itertools.adaptors.whileSome
import io.github.kotlinmania.itertools.concatimpl.concat
import io.github.kotlinmania.itertools.exactlyoneerr.ExactlyOneError
import io.github.kotlinmania.itertools.flattenok.FlattenOk
import io.github.kotlinmania.itertools.flattenok.flattenOk
import io.github.kotlinmania.itertools.format.Format
import io.github.kotlinmania.itertools.format.FormatWith
import io.github.kotlinmania.itertools.format.newFormat
import io.github.kotlinmania.itertools.format.newFormatDefault
import io.github.kotlinmania.itertools.free.intersperse
import io.github.kotlinmania.itertools.intersperse.Intersperse
import io.github.kotlinmania.itertools.intersperse.IntersperseWith
import io.github.kotlinmania.itertools.iterindex.IteratorIndex
import io.github.kotlinmania.itertools.iterindex.get
import io.github.kotlinmania.itertools.mergejoin.Merge
import io.github.kotlinmania.itertools.mergejoin.MergeBy
import io.github.kotlinmania.itertools.mergejoin.MergeJoinBy
import io.github.kotlinmania.itertools.mergejoin.mergeByNew
import io.github.kotlinmania.itertools.mergejoin.nth
import io.github.kotlinmania.itertools.minmax.MinMaxResult
import io.github.kotlinmania.itertools.minmax.MinMaxResult.MinMax
import io.github.kotlinmania.itertools.minmax.MinMaxResult.NoElements
import io.github.kotlinmania.itertools.minmax.MinMaxResult.OneElement
import io.github.kotlinmania.itertools.minmax.minmaxImpl
import io.github.kotlinmania.itertools.nextarray.nextArray
import io.github.kotlinmania.itertools.padtail.PadUsing
import io.github.kotlinmania.itertools.padtail.padUsing
import io.github.kotlinmania.itertools.peekingtakewhile.PeekingNext
import io.github.kotlinmania.itertools.peekingtakewhile.PeekingTakeWhile
import io.github.kotlinmania.itertools.peekingtakewhile.peekingTakeWhile
import io.github.kotlinmania.itertools.processresultsimpl.ProcessResults
import io.github.kotlinmania.itertools.processresultsimpl.processResults
import io.github.kotlinmania.itertools.sizehint.SizeHint
import io.github.kotlinmania.itertools.takewhileinclusive.TakeWhileInclusive
import io.github.kotlinmania.itertools.tupleimpl.CircularTupleWindows
import io.github.kotlinmania.itertools.tupleimpl.TupleWindows
import io.github.kotlinmania.itertools.tupleimpl.Tuples
import io.github.kotlinmania.itertools.tupleimpl.circularTupleWindows
import io.github.kotlinmania.itertools.tupleimpl.tupleWindows
import io.github.kotlinmania.itertools.tupleimpl.tuples
import io.github.kotlinmania.itertools.unziptuple.multiunzip
import io.github.kotlinmania.itertools.withposition.WithPosition
import io.github.kotlinmania.itertools.withposition.withPosition
import io.github.kotlinmania.itertools.zipeqimpl.ZipEq
import io.github.kotlinmania.itertools.ziplongest.ZipLongest
import io.github.kotlinmania.itertools.ziplongest.zipLongest
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.convert.AsMut
import io.github.kotlinmania.rustlang.core.convert.AsRef
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.traits.accum.Sum
import io.github.kotlinmania.rustlang.core.iter.traits.collect.Extend
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.ops.controlflow.ControlFlow
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.result.Result.Err as Break
import io.github.kotlinmania.rustlang.core.result.Result.Ok as Continue

public typealias State<T> = Result<T, T?>

/**
 * An [Iterator] blanket implementation that provides extra adaptors and
 * methods.
 *
 * This trait defines a number of methods. They are divided into two groups:
 *
 * * *Adaptors* take an iterator and parameter as input, and return
 *   a new iterator value. These are listed first in the trait. An example
 *   of an adaptor is [`interleave`](Itertools.interleave)
 *
 * * *Regular methods* are those that don't return iterators and instead
 *   return a regular value of some other kind.
 *   [`nextTuple`](Itertools.nextTuple) is an example and the first regular
 *   method in the list.
 */
public interface Itertools<SelfType : Itertools<SelfType>> {
    /**
     * Alternate elements from two iterators until both have run out.
     *
     * Iterator element type is `Self.Item`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val it = (1 until 7).interleave(Vec.from(listOf(-1, -2)))
     * Itertools.assertEqual(it, Vec.from(listOf(1, -1, 2, -2, 3, 4, 5, 6)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> interleave(other: J): Interleave<SelfType, Iterator<Item>> where J : Iterable<Item> = Interleave((this as SelfType), other)

    /**
     * Alternate elements from two iterators until at least one of them has run
     * out.
     *
     * Iterator element type is `Self.Item`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val it = (1 until 7).interleaveShortest(Vec.from(listOf(-1, -2)))
     * Itertools.assertEqual(it, Vec.from(listOf(1, -1, 2, -2, 3)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> interleaveShortest(other: J): InterleaveShortest<SelfType, Iterator<Item>, Item, Item> where J : Iterable<Item> = interleaveShortest((this as SelfType), other.iterator())

    /**
     * An iterator adaptor to insert a particular value
     * between each element of the adapted iterator.
     *
     * Iterator element type is `Self.Item`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * Itertools.assertEqual((0 until 3).intersperse(8), Vec.from(listOf(0, 8, 1, 8, 2)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun intersperse(element: Item): Intersperse<SelfType> = intersperse((this as SelfType), element)

    /**
     * An iterator adaptor to insert a particular value created by a function
     * between each element of the adapted iterator.
     *
     * Iterator element type is `Self.Item`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * var i = 10
     * Itertools.assertEqual((0 until 3).intersperseWith({
     *     i -= 1
     *     i
     * }), Vec.from(listOf(0, 9, 1, 8, 2)))
     * check(i == 8)
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun intersperseWith(element: () -> Item): IntersperseWith<SelfType, () -> Item, Item> = IntersperseWith((this as SelfType), element)

    /**
     * Returns an iterator over a subsection of the iterator.
     *
     * Works similarly to [`slice.get`](https://doc.rust-lang.org/std/primitive.slice.html#method.get).
     *
     * **Panics** for ranges `..= Int.MAX` and `0 ..= Int.MAX`.
     *
     * It's a generalisation of [Iterator.take] and [Iterator.skip],
     * and uses these under the hood.
     * Therefore, the resulting iterator is:
     * - [ExactSizeIterator] if the adapted iterator is [ExactSizeIterator].
     * - [DoubleEndedIterator] if the adapted iterator is [DoubleEndedIterator] and [ExactSizeIterator].
     *
     * # Unspecified Behavior
     * The result of indexing with an exhausted [core.ops.RangeInclusive] is unspecified.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val vec = Vec.from(listOf(3, 1, 4, 1, 5))
     * var range = ArrayDeque(vec.asSlice()).get(1..3).collect()
     * check(range.asSlice() == listOf(1, 4, 1))
     * // It works with other types of ranges, too
     * range = ArrayDeque(vec.asSlice()).get(0 until 2).collect()
     * check(range.asSlice() == listOf(3, 1))
     * range = ArrayDeque(vec.asSlice()).get(0 until 1).collect()
     * check(range.asSlice() == listOf(3))
     * range = ArrayDeque(vec.asSlice()).get(2 until Int.MAX_VALUE).collect()
     * check(range.asSlice() == listOf(4, 1, 5))
     * range = ArrayDeque(vec.asSlice()).get(0..2).collect()
     * check(range.asSlice() == listOf(3, 1, 4))
     * range = ArrayDeque(vec.asSlice()).get(0 until 0).collect()
     * check(range == vec)
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <Output, R> get(index: R): Output where R : IteratorIndex<SelfType, Output> = get((this as SelfType), index)

    /**
     * Create an iterator which iterates over both this and the specified
     * iterator simultaneously, yielding pairs of two optional elements.
     *
     * This iterator is *fused*.
     *
     * As long as neither input iterator is exhausted yet, it yields two values
     * via `EitherOrBoth.Both`.
     *
     * When the parameter iterator is exhausted, it only yields a value from the
     * `self` iterator via `EitherOrBoth.Left`.
     *
     * When the `self` iterator is exhausted, it only yields a value from the
     * parameter iterator via `EitherOrBoth.Right`.
     *
     * When both iterators return `None`, all further invocations of `.next()`
     * will return `None`.
     *
     * Iterator element type is
     * [`EitherOrBoth.Self.Item.J.Item`](EitherOrBoth).
     *
     * ```kotlin
     * import free.*
     * import itertools.eitherorboth.Both
     * import itertools.eitherorboth.Right
     * import structs.*
     *
     * val it = (0 until 1).zipLongest(1 until 3)
     * Itertools.assertEqual(it, Vec.from(listOf(Both(0, 1), Right(2))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> zipLongest(other: J): ZipLongest<SelfType, IntoIter> = zipLongest((this as SelfType), other.iterator())

    /**
     * Create an iterator which iterates over both this and the specified
     * iterator simultaneously, yielding pairs of elements.
     *
     * **Panics** if the iterators reach an end and they are not of equal
     * lengths.
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> zipEq(other: J): ZipEq<SelfType, IntoIter> = ZipEq((this as SelfType), other)

    /**
     * A “meta iterator adaptor”. Its closure receives a reference to the
     * iterator and may pick off as many elements as it likes, to produce the
     * next iterator element.
     *
     * Iterator element type is `B`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * // An adaptor that gathers elements in pairs
     * val pit = (0 until 4).batching({ it ->
     *     when (val matchVal = it.next()) {
     *         null -> null
     *         else -> {
     *             val x = matchVal
     *             when (val matchVal1 = it.next()) {
     *                 null -> null
     *                 else -> {
     *                     val y = matchVal1
     *                     Pair(x, y)
     *                 }
     *             }
     *         }
     *     }
     * })
     * Itertools.assertEqual(pit, Vec.from(listOf(Pair(0, 1), Pair(2, 3))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <B> batching(f: (SelfType) -> B?): Batching<SelfType, (SelfType) -> B?> = batching((this as SelfType), f)

    /**
     * Return an iterator over all contiguous windows producing tuples of
     * a specific size (up to 12).
     *
     * `tupleWindows` clones the iterator elements so that they can be
     * part of successive windows, this makes it most suited for iterators
     * of references and other values that are cheap to copy.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.ops.range.Range
     * import itertools.TupleWindows
     * import structs.*
     *
     * val v = Vec.new()
     * // pairwise iteration
     * for ((a, b) in (1 until 5).tupleWindows()) {
     *     v.push(Pair(a, b))
     * }
     * check(v == Vec.from(listOf(Pair(1, 2), Pair(2, 3), Pair(3, 4))))
     * var it = (1 until 5).tupleWindows()
     * check(Triple(1, 2, 3) == it.next())
     * check(Triple(2, 3, 4) == it.next())
     * check(null == it.next())
     * // this requires a type hint
     * val it1 = (1 until 5).tupleWindows<Triple<Any?, Any?, Any?>>()
     * Itertools.assertEqual(it1, Vec.from(listOf(Triple(1, 2, 3), Triple(2, 3, 4))))
     * val it2: TupleWindows<Range<UInt>, Triple<UInt, UInt, UInt>> = (1 until 5).tupleWindows()
     * Itertools.assertEqual(it2, Vec.from(listOf(Triple(1, 2, 3), Triple(2, 3, 4))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <Item, Buffer, T> tupleWindows(): TupleWindows<SelfType, T, Item, Item, Buffer> where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = tupleWindows((this as SelfType))

    /**
     * Return an iterator over all windows, wrapping back to the first
     * elements when the window would otherwise exceed the length of the
     * iterator, producing tuples of a specific size (up to 12).
     *
     * `circularTupleWindows` clones the iterator elements so that they can be
     * part of successive windows, this makes it most suited for iterators
     * of references and other values that are cheap to copy.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val v = Vec.new()
     * for ((a, b) in (1 until 5).circularTupleWindows()) {
     *     v.push(Pair(a, b))
     * }
     * check(v == Vec.from(listOf(Pair(1, 2), Pair(2, 3), Pair(3, 4), Pair(4, 1))))
     * var it = (1 until 5).circularTupleWindows()
     * check(Triple(1, 2, 3) == it.next())
     * check(Triple(2, 3, 4) == it.next())
     * check(Triple(3, 4, 1) == it.next())
     * check(Triple(4, 1, 2) == it.next())
     * check(null == it.next())
     * // this requires a type hint
     * val it1 = (1 until 5).circularTupleWindows<Triple<Any?, Any?, Any?>>()
     * Itertools.assertEqual(it1, Vec.from(listOf(Triple(1, 2, 3), Triple(2, 3, 4), Triple(3, 4, 1), Triple(4, 1, 2))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <Item, Buffer, T> circularTupleWindows(): CircularTupleWindows<SelfType, T, Item, Item, Buffer> where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = circularTupleWindows((this as SelfType))

    /**
     * Return an iterator that groups the items in tuples of a specific size
     * (up to 12).
     *
     * See also the method [`nextTuple`](Itertools.nextTuple).
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.ops.range.Range
     * import itertools.Tuples
     * import structs.*
     *
     * val v = Vec.new()
     * for ((a, b) in (1 until 5).tuples()) {
     *     v.push(Pair(a, b))
     * }
     * check(v == Vec.from(listOf(Pair(1, 2), Pair(3, 4))))
     * var it = (1 until 7).tuples()
     * check(Triple(1, 2, 3) == it.next())
     * check(Triple(4, 5, 6) == it.next())
     * check(null == it.next())
     * // this requires a type hint
     * val it1 = (1 until 7).tuples<Triple<Any?, Any?, Any?>>()
     * Itertools.assertEqual(it1, Vec.from(listOf(Triple(1, 2, 3), Triple(4, 5, 6))))
     * val it2: Tuples<Range<UInt>, Triple<UInt, UInt, UInt>> = (1 until 7).tuples()
     * Itertools.assertEqual(it2, Vec.from(listOf(Triple(1, 2, 3), Triple(4, 5, 6))))
     * ```
     *
     * See also [Tuples.intoBuffer].
     */
    @Suppress("UNCHECKED_CAST")
    public fun <Item, Buffer, T> tuples(defaultBufferFn: () -> Buffer): Tuples<SelfType, T, Item, Item, Buffer> where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = tuples((this as SelfType), defaultBufferFn)

    /**
     * Convert each item of the iterator using the [Into] trait.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * (1 until 42).mapInto<Double>().collectVec()
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <R> mapInto(): MapInto<SelfType, R> = mapInto((this as SelfType))

    /**
     * Return an iterator adaptor that applies the provided closure
     * to every `Result.Ok` value. `Result.Err` values are
     * unchanged.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val input = Vec.from(listOf(Result.Ok(41), Result.Err(false), Result.Ok(11)))
     * val it = ArrayDeque(input.asSlice()).mapOk({ i -> i + 1 })
     * Itertools.assertEqual(it, Vec.from(listOf(Result.Ok(42), Result.Err(false), Result.Ok(12))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <T, U, E> mapOk(f: (T) -> U): MapOk<SelfType, (T) -> U> = mapOk((this as SelfType), f)

    /**
     * Return an iterator adaptor that filters every `Result.Ok`
     * value with the provided closure. `Result.Err` values are
     * unchanged.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val input = Vec.from(listOf(Result.Ok(22), Result.Err(false), Result.Ok(11)))
     * val it = ArrayDeque(input.asSlice()).filterOk({ i -> i > 20 })
     * Itertools.assertEqual(it, Vec.from(listOf(Result.Ok(22), Result.Err(false))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <T, E> filterOk(f: (T) -> Boolean): FilterOk<SelfType, (T) -> Boolean> = filterOk((this as SelfType), f)

    /**
     * Return an iterator adaptor that filters and transforms every
     * `Result.Ok` value with the provided closure. `Result.Err`
     * values are unchanged.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val input = Vec.from(listOf(Result.Ok(22), Result.Err(false), Result.Ok(11)))
     * val it = ArrayDeque(input.asSlice()).filterMapOk({ i -> if (i > 20) {
     *     i * 2
     * } else {
     *     null
     * } })
     * Itertools.assertEqual(it, Vec.from(listOf(Result.Ok(44), Result.Err(false))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <T, U, E> filterMapOk(f: (T) -> U?): FilterMapOk<SelfType, (T) -> U?> = filterMapOk((this as SelfType), f)

    /**
     * Return an iterator adaptor that flattens every `Result.Ok` value into
     * a series of `Result.Ok` values. `Result.Err` values are unchanged.
     *
     * This is useful when you have some common error type for your crate and
     * need to propagate it upwards, but the `Result.Ok` case needs to be flattened.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val input = Vec.from(listOf(Result.Ok(0 until 2), Result.Err(false), Result.Ok(2 until 4)))
     * val it = ArrayDeque(input.asSlice()).flattenOk()
     * Itertools.assertEqual(it.clone(), Vec.from(listOf(Result.Ok(0), Result.Ok(1), Result.Err(false), Result.Ok(2), Result.Ok(3))))
     * // This can also be used to propagate errors when collecting.
     * val outputResult: Result<Vec<Int, Global>, Boolean> = it.collect()
     * check((outputResult).rustEquals(Result.Err<Vec<Int, Global>, Boolean>(false)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <T, E> flattenOk(): FlattenOk<SelfType, T, E, Item, Item, IntoIter> = flattenOk((this as SelfType))

    /**
     * “Lift” a function of the values of the current iterator so as to process
     * an iterator of `Result` values instead.
     *
     * `processor` is a closure that receives an adapted version of the iterator
     * as the only argument — the adapted iterator produces elements of type `T`,
     * as long as the original iterator produces `Ok` values.
     *
     * If the original iterable produces an error at any point, the adapted
     * iterator ends and it will return the error iself.
     *
     * Otherwise, the return value from the closure is returned wrapped
     * inside `Ok`.
     *
     * # Example
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import processresultsimpl.processResults
     * import structs.*
     *
     * public typealias Item = Result<Int, String>
     *
     * internal fun doctestEntry() {
     *     val firstValues: Vec<Item, Global> = Vec.from(listOf(Result.Ok(1), Result.Ok(0), Result.Ok(3)))
     *     val secondValues: Vec<Item, Global> = Vec.from(listOf(Result.Ok(2), Result.Ok(1), Result.Err("overflow")))
     *     // “Lift” the iterator .max() method to work on the Ok-values.
     *     val firstMax = ArrayDeque(firstValues.asSlice()).processResults({ iter -> iter.max().unwrapOr(0) })
     *     val secondMax = ArrayDeque(secondValues.asSlice()).processResults({ iter -> iter.max().unwrapOr(0) })
     *     check((firstMax).rustEquals(Result.Ok(3)))
     *     check(secondMax.isErr())
     * }
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <T, E, R> processResults(processor: (ProcessResults<SelfType, E>) -> R): Result<R, E> = processResults((this as SelfType), processor)

    /**
     * Return an iterator adaptor that merges the two base iterators in
     * ascending order.  If both base iterators are sorted (ascending), the
     * result is sorted.
     *
     * Iterator element type is `Self.Item`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a = (0 until 11).stepBy(3)
     * val b = (0 until 11).stepBy(5)
     * val it = a.merge(b)
     * Itertools.assertEqual(it, Vec.from(listOf(0, 0, 3, 5, 6, 9, 10)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> merge(other: J): Merge<SelfType, Iterator<Item>> where J : Iterable<Item> = Merge((this as SelfType), other)

    /**
     * Return an iterator adaptor that merges the two base iterators in order.
     * This is much like [`merge`](Itertools.merge) but allows for a custom ordering.
     *
     * This can be especially useful for sequences of tuples.
     *
     * Iterator element type is `Self.Item`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a = ((0 until Int.MAX_VALUE).zip("bc".rustChars()))
     * val b = ((0 until Int.MAX_VALUE).zip("ad".rustChars()))
     * val it = a.mergeBy(b, { x, y -> x.second <= y.second })
     * Itertools.assertEqual(it, Vec.from(listOf(Pair(0, 'a'), Pair(0, 'b'), Pair(1, 'c'), Pair(1, 'd'))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> mergeBy(other: J, isFirst: (Item, Item) -> Boolean): MergeBy<SelfType, Iterator<Item>, (Item, Item) -> Boolean, Item, Item> where J : Iterable<Item> = mergeByNew((this as SelfType), other, isFirst)

    /**
     * Create an iterator that merges items from both this and the specified
     * iterator in ascending order.
     *
     * The function can either return an `Ordering` variant or a boolean.
     *
     * If `cmpFn` returns `Ordering`,
     * it chooses whether to pair elements based on the `Ordering` returned by the
     * specified compare function. At any point, inspecting the tip of the
     * iterators `I` and `J` as items `i` of type `I.Item` and `j` of type
     * `J.Item` respectively, the resulting iterator will:
     *
     * - Emit `EitherOrBoth.Left(i)` when `i<j`,
     *   and remove `i` from its source iterator
     * - Emit `EitherOrBoth.Right(j)` when `i> j`,
     *   and remove `j` from its source iterator
     * - Emit `EitherOrBoth.Both(i, j)` when  `i == j`,
     *   and remove both `i` and `j` from their respective source iterators
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.std.cmp.Ordering
     * import itertools.eitherorboth.Both
     * import itertools.eitherorboth.Left
     * import itertools.eitherorboth.Right
     * import structs.*
     *
     * val a = Vec.from(listOf(0, 2, 4, 6, 1)).intoIter()
     * val b = (0 until 10).stepBy(3)
     * Itertools.assertEqual(a.mergeJoinBy(b, { a, b -> kmCompareValues(a, b).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }), Vec.from(listOf(Both(0, 0), Left(2), Right(3), Left(4), Both(6, 6), Left(1), Right(9))))
     * ```
     *
     * If `cmpFn` returns `Boolean`,
     * it chooses whether to pair elements based on the boolean returned by the
     * specified function. At any point, inspecting the tip of the
     * iterators `I` and `J` as items `i` of type `I.Item` and `j` of type
     * `J.Item` respectively, the resulting iterator will:
     *
     * - Emit `Either.Left(i)` when `true`,
     *   and remove `i` from its source iterator
     * - Emit `Either.Right(j)` when `false`,
     *   and remove `j` from its source iterator
     *
     * It is similar to the `Ordering` case if the first argument is considered
     * "less" than the second argument.
     *
     * ```kotlin
     * import free.*
     * import itertools.either.Left
     * import itertools.either.Right
     * import structs.*
     *
     * val a = Vec.from(listOf(0, 2, 4, 6, 1)).intoIter()
     * val b = (0 until 10).stepBy(3)
     * Itertools.assertEqual(a.mergeJoinBy(b, { i, j -> i <= j }), Vec.from(listOf(Left(0), Right(0), Left(2), Right(3), Left(4), Left(6), Left(1), Right(6), Right(9))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J, T> mergeJoinBy(other: J, cmpFn: (Item, Item) -> T): MergeJoinBy<SelfType, IntoIter, (Item, Item) -> T> = MergeJoinBy((this as SelfType), other, cmpFn)

    /**
     * Return an iterator adaptor that iterates over the cartesian product of
     * the element sets of two iterators `self` and `J`.
     *
     * Iterator element type is `(Self.Item, J.Item)`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val it = (0 until 2).cartesianProduct("αβ".rustChars())
     * Itertools.assertEqual(it, Vec.from(listOf(Pair(0, '\u03b1'), Pair(0, '\u03b2'), Pair(1, '\u03b1'), Pair(1, '\u03b2'))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <J> cartesianProduct(other: J): Product<SelfType, IntoIter, Item> = cartesianProduct((this as SelfType), other.iterator(), { wArg0 -> wArg0.clone() })

    /**
     * Return an iterator adaptor that uses the passed-in closure to
     * optionally merge together consecutive elements.
     *
     * The closure `f` is passed two elements, `previous` and `current` and may
     * return either (1) `Ok(combined)` to merge the two values or
     * (2) `Err((previous', current'))` to indicate they can't be merged.
     * In (2), the value `previous'` is emitted by the iterator.
     * Either (1) `combined` or (2) `current'` becomes the previous value
     * when coalesce continues with the next pair of elements to merge. The
     * value that remains at the end is also emitted by the iterator.
     *
     * Iterator element type is `Self.Item`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * // sum same-sign runs together
     * val data = Vec.from(listOf(-1.0, -2.0, -3.0, 3.0, 1.0, 0.0, -1.0))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).coalesce({ x, y -> if ((x >= 0.0) == (y >= 0.0)) {
     *     Result.Ok(x + y)
     * } else {
     *     Result.Err(Pair(x, y))
     * } }), Vec.from(listOf(-6.0, 4.0, -1.0)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun coalesce(f: (Item, Item) -> Result<Item, Pair<Item, Item>>): Coalesce<SelfType, (Item, Item) -> Result<Item, Pair<Item, Item>>> = coalesce((this as SelfType), f)

    /**
     * Remove duplicates from sections of consecutive identical elements.
     * If the iterator is sorted, all elements will be unique.
     *
     * Iterator element type is `Self.Item`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val data = Vec.from(listOf(1.0, 1.0, 2.0, 3.0, 3.0, 2.0, 2.0))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).dedup(), Vec.from(listOf(1.0, 2.0, 3.0, 2.0)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun dedup(): Dedup<SelfType> = dedup((this as SelfType))

    /**
     * Remove duplicates from sections of consecutive identical elements,
     * determining equality using a comparison function.
     * If the iterator is sorted, all elements will be unique.
     *
     * Iterator element type is `Self.Item`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val data = Vec.from(listOf(Pair(0, 1.0), Pair(1, 1.0), Pair(0, 2.0), Pair(0, 3.0), Pair(1, 3.0), Pair(1, 2.0), Pair(2, 2.0)))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).dedupBy({ x, y -> x.second == y.second }), Vec.from(listOf(Pair(0, 1.0), Pair(0, 2.0), Pair(0, 3.0), Pair(1, 2.0))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun dedupBy(cmp: (Item, Item) -> Boolean): DedupBy<SelfType, (Item, Item) -> Boolean> = dedupBy((this as SelfType), cmp)

    /**
     * Remove duplicates from sections of consecutive identical elements, while keeping a count of
     * how many repeated elements were present.
     * If the iterator is sorted, all elements will be unique.
     *
     * Iterator element type is `(Int, Self.Item)`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val data = Vec.from(listOf('a', 'a', 'b', 'c', 'c', 'b', 'b'))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).dedupWithCount(), Vec.from(listOf(Pair(2, 'a'), Pair(1, 'b'), Pair(2, 'c'), Pair(2, 'b'))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun dedupWithCount(): DedupWithCount<SelfType> = dedupWithCount((this as SelfType))

    /**
     * Remove duplicates from sections of consecutive identical elements, while keeping a count of
     * how many repeated elements were present.
     * This will determine equality using a comparison function.
     * If the iterator is sorted, all elements will be unique.
     *
     * Iterator element type is `(Int, Self.Item)`.
     *
     * This iterator is *fused*.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val data = Vec.from(listOf(Pair(0, 'a'), Pair(1, 'a'), Pair(0, 'b'), Pair(0, 'c'), Pair(1, 'c'), Pair(1, 'b'), Pair(2, 'b')))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).dedupByWithCount({ x, y -> x.second == y.second }), Vec.from(listOf(Pair(2, Pair(0, 'a')), Pair(1, Pair(0, 'b')), Pair(2, Pair(0, 'c')), Pair(2, Pair(1, 'b')))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun dedupByWithCount(cmp: (Item, Item) -> Boolean): DedupByWithCount<SelfType, (Item, Item) -> Boolean> = dedupByWithCount((this as SelfType), cmp)

    /**
     * Return an iterator adaptor that borrows from a `Clone`-able iterator
     * to only pick off elements while the predicate `accept` returns `true`.
     *
     * It uses the `Clone` trait to restore the original iterator so that the
     * last and rejected element (first `false`) is still available when
     * `takeWhileRef` is done.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
     * import structs.*
     *
     * var hexadecimals = "0123456789abcdef".rustChars()
     * val decimals = hexadecimals.takeWhileRef({ c -> c.isNumeric() }).collect<RustAllocString>()
     * check(decimals == "0123456789")
     * check(hexadecimals.next() == 'a')
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun takeWhileRef(accept: (Item) -> Boolean): TakeWhileRef<SelfType, (Item) -> Boolean> = takeWhileRef((this as SelfType), accept)

    /**
     * Returns an iterator adaptor that consumes elements while the given
     * predicate is `true`, *including* the element for which the predicate
     * first returned `false`.
     *
     * The [`takeWhile`][std.iter.Iterator.takeWhile] adaptor is useful
     * when you want items satisfying a predicate, but to know when to stop
     * taking elements, we have to consume that first element that doesn't
     * satisfy the predicate. This adaptor includes that element where
     * [`takeWhile`][std.iter.Iterator.takeWhile] would drop it.
     *
     * The [`takeWhileRef`][Itertools.takeWhileRef] adaptor
     * serves a similar purpose, but this adaptor doesn't require [Clone]ing
     * the underlying elements.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val items = Vec.from(listOf(1, 2, 3, 4, 5))
     * val filtered = ArrayDeque(items.asSlice()).takeWhileInclusive({ n -> n % 3 != 0 }).collect()
     * check(filtered == Vec.from(listOf(1, 2, 3)))
     * ```
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val items = Vec.from(listOf(1, 2, 3, 4, 5))
     * val takeWhileInclusiveResult = ArrayDeque(items.asSlice()).takeWhileInclusive({ n -> n % 3 != 0 }).collect()
     * val takeWhileResult = ArrayDeque(items.asSlice()).takeWhile({ n -> n % 3 != 0 }).collect()
     * check(takeWhileInclusiveResult == Vec.from(listOf(1, 2, 3)))
     * check(takeWhileResult == Vec.from(listOf(1, 2)))
     * // both iterators have the same items remaining at this point---the 3
     * // is lost from the `takeWhile` vec
     * ```
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * open class NoCloneImpl(public var value: Int) {
     *     public var field0: Int
     *         get() = value
     *         set(v) {
     *             value = v
     *         }
     * }
     * val nonClonableItems = Vec.from(listOf(1, 2, 3, 4, 5)).intoIter().map({ NoCloneImpl(it) }).collect()
     * val filtered = ArrayDeque(nonClonableItems.asSlice()).takeWhileInclusive({ n -> n.first % 3 != 0 }).collect()
     * val expected = Vec.from(listOf(1, 2, 3)).intoIter().map({ NoCloneImpl(it) }).collect()
     * check(filtered == expected)
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun takeWhileInclusive(accept: (Item) -> Boolean): TakeWhileInclusive<SelfType, (Item) -> Boolean> = TakeWhileInclusive.new((this as SelfType), accept)

    /**
     * Return an iterator adaptor that filters `Option<A>` iterator elements
     * and produces `A`. Stops on the first `None` encountered.
     *
     * Iterator element type is `A`, the unwrapped element.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.std.char.fromDigit
     * import structs.*
     *
     * // List all hexadecimal digits
     * Itertools.assertEqual((0 until Int.MAX_VALUE).map({ i -> fromDigit(i, 16) }).whileSome(), "0123456789abcdef".rustChars())
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <A> whileSome(): WhileSome<SelfType> = whileSome((this as SelfType))

    /**
     * Return an iterator adaptor that iterates over the combinations of the
     * elements from an iterator.
     *
     * Iterator element can be any homogeneous tuple of type `Self.Item` with
     * size up to 12.
     *
     * # Guarantees
     *
     * If the adapted iterator is deterministic,
     * this iterator adapter yields items in a reliable order.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.ops.range.Range
     * import itertools.TupleCombinations
     * import structs.*
     *
     * val v = Vec.new()
     * for ((a, b) in (1 until 5).tupleCombinations()) {
     *     v.push(Pair(a, b))
     * }
     * check(v == Vec.from(listOf(Pair(1, 2), Pair(1, 3), Pair(1, 4), Pair(2, 3), Pair(2, 4), Pair(3, 4))))
     * var it = (1 until 5).tupleCombinations()
     * check(Triple(1, 2, 3) == it.next())
     * check(Triple(1, 2, 4) == it.next())
     * check(Triple(1, 3, 4) == it.next())
     * check(Triple(2, 3, 4) == it.next())
     * check(null == it.next())
     * // this requires a type hint
     * val it1 = (1 until 5).tupleCombinations<Triple<Any?, Any?, Any?>>()
     * Itertools.assertEqual(it1, Vec.from(listOf(Triple(1, 2, 3), Triple(1, 2, 4), Triple(1, 3, 4), Triple(2, 3, 4))))
     * val it2: TupleCombinations<Range<UInt>, Triple<UInt, UInt, UInt>> = (1 until 5).tupleCombinations()
     * Itertools.assertEqual(it2, Vec.from(listOf(Triple(1, 2, 3), Triple(1, 2, 4), Triple(1, 3, 4), Triple(2, 3, 4))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <Combination, T> tupleCombinations(fromCombinationFn: (Any?) -> Combination): TupleCombinations<SelfType, T, Item, Combination> where Combination : Iterable<T> = tupleCombinations((this as SelfType), fromCombinationFn)

    /**
     * Return an iterator adaptor that pads the sequence to a minimum length of
     * `min` by filling missing elements using a closure `f`.
     *
     * Iterator element type is `Self.Item`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val it = (0 until 5).padUsing(10, { i -> 2 * i })
     * Itertools.assertEqual(it, Vec.from(listOf(0, 1, 2, 3, 4, 10, 12, 14, 16, 18)))
     * val it1 = (0 until 10).padUsing(5, { i -> 2 * i })
     * Itertools.assertEqual(it1, Vec.from(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)))
     * val it2 = (0 until 5).padUsing(10, { i -> 2 * i }).rev()
     * Itertools.assertEqual(it2, Vec.from(listOf(18, 16, 14, 12, 10, 4, 3, 2, 1, 0)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun padUsing(min: Int, f: (Int) -> Item): PadUsing<SelfType, (Int) -> Item> = padUsing((this as SelfType), min, f)

    /**
     * Return an iterator adaptor that combines each element with a `Position` to
     * ease special-case handling of the first or last elements.
     *
     * Iterator element type is
     * [`(Position, Self.Item)`](Position)
     *
     * ```kotlin
     * import free.*
     * import structs.*
     * import withposition.Position
     *
     * val it = (0 until 4).withPosition()
     * Itertools.assertEqual(it, Vec.from(listOf(Pair(Position.First, 0), Pair(Position.Middle, 1), Pair(Position.Middle, 2), Pair(Position.Last, 3))))
     * val it1 = (0 until 1).withPosition()
     * Itertools.assertEqual(it1, Vec.from(listOf(Pair(Position.Only, 0))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun withPosition(): WithPosition<SelfType, Item> = withPosition((this as SelfType))

    /**
     * Return an iterator adaptor that yields the indices of all elements
     * satisfying a predicate, counted from the start of the iterator.
     *
     * Equivalent to `iter.enumerate().filter(|(_, v) | predicate(* v)).map(|(i, _) | i)`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val data = Vec.from(listOf(1, 2, 3, 3, 4, 6, 7, 9))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).positions({ v -> v % 2 == 0 }), Vec.from(listOf(1, 4, 5)))
     * Itertools.assertEqual(ArrayDeque(data.asSlice()).positions({ v -> v % 2 == 1 }).rev(), Vec.from(listOf(7, 6, 3, 2, 0)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun positions(predicate: (Item) -> Boolean): Positions<SelfType, (Item) -> Boolean> = positions((this as SelfType), predicate)

    /**
     * Return an iterator adaptor that applies a mutating function
     * to each element before yielding it.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val input = Vec.from(listOf(Vec.from(listOf(1)), Vec.from(listOf(3, 2, 1))))
     * val it = ArrayDeque(input.asSlice()).update({ v -> v.push(0) })
     * Itertools.assertEqual(it, Vec.from(listOf(Vec.from(listOf(1, 0)), Vec.from(listOf(3, 2, 1, 0)))))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun update(updater: (Item) -> Unit): Update<SelfType, (Item) -> Unit> = update((this as SelfType), updater)

    /**
     * Advances the iterator and returns the next items grouped in an array of
     * a specific size.
     *
     * If there are enough elements to be grouped in an array, then the array
     * is returned inside `Some`, otherwise `None` is returned.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * var iter = 1 until 5
     * check(listOf(1, 2) == iter.nextArray())
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun nextArray(n: Int = 0): List<Item>? = nextArray((this as SelfType), n)

    /**
     * Collects all items from the iterator into an array of a specific size.
     *
     * If the number of elements inside the iterator is **exactly** equal to
     * the array size, then the array is returned inside `Some`, otherwise
     * `None` is returned.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val iter = 1 until 3
     * run {
     *     val matchVal = iter.collectArray()
     *     if (matchVal != null && matchVal.size == 2) {
     *         val x = matchVal[0]
     *         val y = matchVal[1]
     *         check(listOf(x, y) == listOf(1, 2))
     *     } else {
     *         return error("Expected two elements")
     *     }
     * }
     * ```
     */
    public fun collectArray(n: Int = 0): List<Item>? = this.nextArray().filter({ this.next() == null })

    /**
     * Advances the iterator and returns the next items grouped in a tuple of
     * a specific size (up to 12).
     *
     * If there are enough elements to be grouped in a tuple, then the tuple is
     * returned inside `Some`, otherwise `None` is returned.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * var iter = 1 until 5
     * check(Pair(1, 2) == iter.nextTuple())
     * ```
     */
    public fun <Item, Buffer, T> nextTuple(collectFromIterNoBufTFn: (SelfType) -> T?): T? where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = collectFromIterNoBufTFn(this)

    /**
     * Collects all items from the iterator into a tuple of a specific size
     * (up to 12).
     *
     * If the number of elements inside the iterator is **exactly** equal to
     * the tuple size, then the tuple is returned inside `Some`, otherwise
     * `None` is returned.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val iter = 1 until 3
     * when (val matchVal = iter.collectTuple()) {
     *     null -> {
     *         return error("Expected two elements")
     *     }
     *     else -> {
     *         val x = matchVal.first
     *         val y = matchVal.second
     *         check(Pair(x, y) == Pair(1, 2))
     *     }
     * }
     * ```
     */
    public fun <Item, Buffer, T> collectTuple(): T? where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> =
        when (val matchVal = this.nextTuple()) {
            else -> {
                val elt = matchVal
                when (this.next()) {
                    null -> elt
                    else -> null
                }
            }
            else -> null
        }

    /**
     * Find the position and value of the first element satisfying a predicate.
     *
     * The iterator is not advanced past the first element found.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val text = "Hα"
     * check(text.rustChars().findPosition({ ch -> ch.isLowercase() }) == Pair(1, '\u03b1'))
     * ```
     */
    public fun findPosition(pred: (Item) -> Boolean): Pair<Int, Item>? = (this.mapIndexed { index, item -> Pair(index, item) }).find({ (_, elt) -> pred(elt) })

    /**
     * Find the value of the first element satisfying a predicate or return the last element, if any.
     *
     * The iterator is not advanced past the first element found.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import io.github.kotlinmania.rustlang.std.iter.empty
     * import structs.*
     *
     * val numbers = listOf(1, 2, 3, 4)
     * check(numbers.iter().findOrLast({ x -> x > 5 }) == 4)
     * check(numbers.iter().findOrLast({ x -> x > 2 }) == 3)
     * check(empty<Int>().findOrLast({ x -> x > 5 }) == null)
     * // An iterator of Results can return the first Ok or the last Err:
     * val input = Vec.from(listOf(Result.Err(Unit), Result.Ok(11), Result.Err(Unit), Result.Ok(22)))
     * check(ArrayDeque(input.asSlice()).findOrLast(Result.isOk) == Result.Ok(11))
     * val input1: Vec<Result<Unit, Int>, Global> = Vec.from(listOf(Result.Err<Unit, Int>(11), Result.Err<Unit, Int>(22)))
     * check(ArrayDeque(input1.asSlice()).findOrLast(Result.isOk) == Result.Err(22))
     * check(empty<Result<Unit, Int>>().findOrLast(Result.isOk) == null)
     * ```
     */
    public fun findOrLast(predicate: (Item) -> Boolean): Item? {
        var prev = null
        return this.findMap({ x ->
            if (predicate(x)) {
                x
            } else {
                prev = x
                null
            }
        }).or(prev)
    }

    /**
     * Find the value of the first element satisfying a predicate or return the first element, if any.
     *
     * The iterator is not advanced past the first element found.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import io.github.kotlinmania.rustlang.std.iter.empty
     * import structs.*
     *
     * val numbers = listOf(1, 2, 3, 4)
     * check(numbers.iter().findOrFirst({ x -> x > 5 }) == 1)
     * check(numbers.iter().findOrFirst({ x -> x > 2 }) == 3)
     * check(empty<Int>().findOrFirst({ x -> x > 5 }) == null)
     * // An iterator of Results can return the first Ok or the first Err:
     * val input = Vec.from(listOf(Result.Err(Unit), Result.Ok(11), Result.Err(Unit), Result.Ok(22)))
     * check(ArrayDeque(input.asSlice()).findOrFirst(Result.isOk) == Result.Ok(11))
     * val input1: Vec<Result<Unit, Int>, Global> = Vec.from(listOf(Result.Err<Unit, Int>(11), Result.Err<Unit, Int>(22)))
     * check(ArrayDeque(input1.asSlice()).findOrFirst(Result.isOk) == Result.Err(11))
     * check(empty<Result<Unit, Int>>().findOrFirst(Result.isOk) == null)
     * ```
     */
    public fun findOrFirst(predicate: (Item) -> Boolean): Item? {
        val first = (this.next() ?: return null)
        return if (predicate(first)) {
            first
        } else {
            (this.find({ x -> predicate(x) }) ?: first)
        }
    }

    /**
     * Returns `true` if the given item is present in this iterator.
     *
     * This method is short-circuiting. If the given item is present in this
     * iterator, this method will consume the iterator up-to-and-including
     * the item. If the given item is not present in this iterator, the
     * iterator will be exhausted.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * sealed class Enum {
     *     public data object A : Enum()
     *     public data object B : Enum()
     *     public data object C : Enum()
     *     public data object D : Enum()
     *     public data object E : Enum()
     *
     *     public fun rustEquals(other: Enum): Boolean = this == other
     *
     *     private fun kmDiscriminant(): Int =
     *         when (this) {
     *         A -> 0
     *         B -> 1
     *         C -> 2
     *         D -> 3
     *         E -> 4
     *         }
     *
     *     public fun toByte(): Byte = kmDiscriminant().toByte()
     *
     *     public fun toUByte(): UByte = kmDiscriminant().toUByte()
     *
     *     public fun toShort(): Short = kmDiscriminant().toShort()
     *
     *     public fun toUShort(): UShort = kmDiscriminant().toUShort()
     *
     *     public fun toInt(): Int = kmDiscriminant()
     *
     *     public fun toUInt(): UInt = kmDiscriminant().toUInt()
     *
     *     public fun toLong(): Long = kmDiscriminant().toLong()
     *
     *     public fun toULong(): ULong = kmDiscriminant().toULong()
     * }
     * val iter = Vec.from(listOf(Enum.A, Enum.B, Enum.C, Enum.D)).intoIter()
     * // search `iter` for `B`
     * check(iter.contains(Enum.B) == true)
     * // `B` was found, so the iterator now rests at the item after `B` (i.e, `C`).
     * check(iter.next() == Enum.C)
     * // search `iter` for `E`
     * check(iter.contains(Enum.E) == false)
     * // `E` wasn't found, so `iter` is now exhausted
     * check(iter.next() == null)
     * ```
     */
    public fun <Q> contains(query: Q): Boolean = this.any({ x -> x.borrow() == query })

    /**
     * Check whether all elements compare equal.
     *
     * Empty iterators are considered to have equal elements:
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val data = Vec.from(listOf(1, 1, 1, 2, 2, 3, 3, 3, 4, 5, 5))
     * check(!ArrayDeque(data.asSlice()).allEqual())
     * check(ArrayDeque(((data).asSlice().subList(0, 3))).allEqual())
     * check(ArrayDeque(((data).asSlice().subList(3, 5))).allEqual())
     * check(ArrayDeque(((data).asSlice().subList(5, 8))).allEqual())
     * val data1: Int? = null
     * check(ArrayDeque(listOfNotNull(data1)).allEqual())
     * ```
     */
    public fun allEqual(): Boolean =
        when (val matchVal = this.next()) {
            null -> true
            else -> {
                val a = matchVal
                this.all({ x -> a == x })
            }
        }

    /**
     * If there are elements and they are all equal, return a single copy of that element.
     * If there are no elements, return an Error containing None.
     * If there are elements and they are not all equal, return a tuple containing the first
     * two non-equal elements found.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val data = Vec.from(listOf(1, 1, 1, 2, 2, 3, 3, 3, 4, 5, 5))
     * check((ArrayDeque(data.asSlice()).allEqualValue()).rustEquals(Result.Err(Pair(1, 2))))
     * check((ArrayDeque(((data).asSlice().subList(0, 3))).allEqualValue()).rustEquals(Result.Ok(1)))
     * check((ArrayDeque(((data).asSlice().subList(3, 5))).allEqualValue()).rustEquals(Result.Ok(2)))
     * check((ArrayDeque(((data).asSlice().subList(5, 8))).allEqualValue()).rustEquals(Result.Ok(3)))
     * val data1: Int? = null
     * check((ArrayDeque(listOfNotNull(data1)).allEqualValue()).rustEquals(Result.Err(null)))
     * ```
     */
    public fun allEqualValue(): Result<Item, Pair<Item, Item>?> {
        val first = when (val tryResult = (this.next()?.let { Result.Ok<Item, Pair<Item, Item>?>(it) } ?: Result.Err<Item, Pair<Item, Item>?>(null))) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Item, Pair<Item, Item>?>(tryResult.errValue()) }
        val other = this.find({ x -> x != first })
        return if (other != null) {
            val other1 = other
            Result.Err<Item, Pair<Item, Item>?>(Pair(first, other1))
        } else {
            Result.Ok<Item, Pair<Item, Item>?>(first)
        }
    }

    /**
     * Consume the first `n` elements from the iterator eagerly,
     * and return the same iterator again.
     *
     * It works similarly to `.skip(n)` except it is eager and
     * preserves the iterator type.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val iter = "αβγ".rustChars().dropping(2)
     * Itertools.assertEqual(iter, "γ".rustChars())
     * ```
     *
     * *Fusing notes: if the iterator is exhausted by dropping,
     * the result of calling `.next()` again depends on the iterator implementation.*
     */
    @Suppress("UNCHECKED_CAST")
    public fun dropping(n: Int): SelfType {
        if (n > 0) {
            this.nth(n - 1)
        }
        return (this as SelfType)
    }

    /**
     * Consume the last `n` elements from the iterator eagerly,
     * and return the same iterator again.
     *
     * This is only possible on double ended iterators. `n` may be
     * larger than the number of elements.
     *
     * Note: This method is eager, dropping the back elements immediately and
     * preserves the iterator type.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val init = Vec.from(listOf(0, 3, 6, 9)).intoIter().droppingBack(1)
     * Itertools.assertEqual(init, Vec.from(listOf(0, 3, 6)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun <Item> droppingBack(n: Int): SelfType {
        if (n > 0) {
            (this).rev().nth(n - 1)
        }
        return (this as SelfType)
    }

    /**
     * Combine all an iterator's elements into one element by using [Extend].
     *
     * This combinator will extend the first item with each of the rest of the
     * items of the iterator. If the iterator is empty, the default value of
     * `I.Item` is returned.
     *
     * ```kotlin
     * import concatimpl.concat
     * import free.*
     * import structs.*
     *
     * val input = Vec.from(listOf(Vec.from(listOf(1)), Vec.from(listOf(2, 3)), Vec.from(listOf(4, 5, 6))))
     * check(ArrayDeque(input.asSlice()).concat() == Vec.from(listOf(1, 2, 3, 4, 5, 6)))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun concat(defaultItemFn: () -> Item): Item = concat((this as SelfType), defaultItemFn)

    /**
     * `.tryCollect()` is more convenient way of writing
     * `.collect<Result<_, _ >>()`
     *
     * # Example
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.io.error.Error
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import io.github.kotlinmania.rustlang.std.fs.DirEntry
     * import io.github.kotlinmania.rustlang.std.fs.readDir
     * import structs.*
     *
     * fun processDirEntries(entries: List<DirEntry>) {
     *     // ...
     * }
     * fun doStuff(): Result<Unit, Error> {
     *     val entries = when (val tryResult = when (val tryResult = readDir(".")) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }.tryCollect()) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
     *     processDirEntries(entries)
     *     return Result.Ok<Unit, Error>(Unit)
     * }
     * return Result.Ok<Unit, Error>(Unit)
     * ```
     */
    public fun <T, U, E> tryCollect(): Result<U, E> = this.collect()

    /**
     * Assign to each reference in `self` from the `from` iterator,
     * stopping at the shortest of the two iterators.
     *
     * The `from` iterator is queried for its next element before the `self`
     * iterator, and if either is exhausted the method is done.
     *
     * Return the number of elements written.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val xs = MutableList(4) { 0 }
     * xs.iterMut().setFrom(1 until Int.MAX_VALUE)
     * check(xs == listOf(1, 2, 3, 4))
     * ```
     */
    public fun <A, J> setFrom(from: J): Int where J : Iterable<A> = (from.zip(this)).map({ (new, old) -> old = new }).count()

    /**
     * Format all iterator elements, separated by `sep`.
     *
     * All elements are formatted (any formatting trait)
     * with `sep` inserted between each element.
     *
     * **Panics** if the formatter helper is formatted more than once.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
     * import structs.*
     *
     * val data = listOf(1.1, 2.71828, -3.0)
     * check(RustAllocString.from((data.iter().format(", ")).toString()) == "1.10, 2.72, -3.00")
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun format(sep: String): Format<SelfType> = newFormatDefault((this as SelfType), sep)

    /**
     * Format all iterator elements, separated by `sep`.
     *
     * This is a customizable version of [`format`](Itertools.format).
     *
     * The supplied closure `format` is called once per iterator element,
     * with two arguments: the element and a callback that takes a
     * `Display` value, i.e. any reference to type that implements `Display`.
     *
     * Using `formatArgs(...)` is the most versatile way to apply custom
     * element formatting. The callback can be called multiple times if needed.
     *
     * **Panics** if the formatter helper is formatted more than once.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
     * import structs.*
     *
     * val data = listOf(1.1, 2.71828, -3.0)
     * val dataFormatter = data.iter().formatWith(", ", { elt, f -> f("$elt") })
     * check(RustAllocString.from("$dataFormatter") == "1.10, 2.72, -3.00")
     * // .formatWith() is recursively composable
     * val matrix = listOf(listOf(1.0, 2.0, 3.0), listOf(4.0, 5.0, 6.0))
     * val matrixFormatter = matrix.iter().formatWith("\n", { row, f ->
     *     f(row.iter().formatWith(", ", { elt, g -> g(elt) }))
     * })
     * check(RustAllocString.from("$matrixFormatter") == "1, 2, 3\n4, 5, 6")
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun formatWith(sep: String, format: (Item, (Any) -> Result<Unit, Error>) -> Result<Unit, Error>): FormatWith<SelfType, (Item, (Any) -> Result<Unit, Error>) -> Result<Unit, Error>> = newFormat((this as SelfType), sep, format)

    /**
     * Fold `Result` values from an iterator.
     *
     * Only `Ok` values are folded. If no error is encountered, the folded
     * value is returned inside `Ok`. Otherwise, the operation terminates
     * and returns the first `Err` value it encounters. No iterator elements are
     * consumed after the first error.
     *
     * The first accumulator value is the `start` parameter.
     * Each iteration passes the accumulator value and the next value inside `Ok`
     * to the fold function `f` and its return value becomes the new accumulator value.
     *
     * For example the sequence *Ok(1), Ok(2), Ok(3)* will result in a
     * computation like this:
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * var accum = start
     * accum = f(accum, 1)
     * accum = f(accum, 2)
     * accum = f(accum, 3)
     * ```
     *
     * With a `start` value of 0 and an addition as folding function,
     * this effectively results in *((0 + 1) + 2) + 3*
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import io.github.kotlinmania.rustlang.std.ops.Add
     * import structs.*
     *
     * val values = listOf(1, 2, -2, -1, 2, 1)
     * check((values.iter().map({ Ok(it) }).foldOk(0, Add.add)).rustEquals(Result.Ok(3)))
     * check(values.iter().map({ x -> if (x >= 0) {
     *     Result.Ok(x)
     * } else {
     *     Result.Err("Negative number")
     * } }).foldOk(0, Add.add).isErr())
     * ```
     */
    public fun <A, E, B> foldOk(start: B, f: (B, A) -> B): Result<B, E> {
        var start1 = start
        for (elt in this) {
            when (elt) { is Result.Ok -> {
                val v = elt.okValue()
                start1 = f(start1, v)
            }; is Result.Err -> {
                val u = elt.errValue()
                return Result.Err<B, E>(u)
            } }
        }
        return Result.Ok<B, E>(start1)
    }

    /**
     * Fold `Option` values from an iterator.
     *
     * Only `Some` values are folded. If no `None` is encountered, the folded
     * value is returned inside `Some`. Otherwise, the operation terminates
     * and returns `None`. No iterator elements are consumed after the `None`.
     *
     * This is the `Option` equivalent to [`foldOk`](Itertools.foldOk).
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.std.ops.Add
     * import structs.*
     *
     * val values = Vec.from(listOf(1, 2, -2)).intoIter()
     * check(values.foldOptions(5, Add.add) == 5 + 1 + 2 - 2)
     * val moreValues = Vec.from(listOf(2, null, 0)).intoIter()
     * check(moreValues.foldOptions(0, Add.add) == null)
     * check(moreValues.next()!! == 0)
     * ```
     */
    public fun <A, B> foldOptions(start: B, f: (B, A) -> B): B? {
        var start1 = start
        for (elt in this) {
            when (elt) {
                null -> { return null }
                else -> {
                    val v = elt
                    start1 = f(start1, v)
                }
            }
        }
        return start1
    }

    /**
     * Accumulator of the elements in the iterator.
     *
     * Like `.fold()`, without a base case. If the iterator is
     * empty, return `None`. With just one element, return it.
     * Otherwise elements are accumulated in sequence using the closure `f`.
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * check((0 until 10).fold1({ x, y -> x + y }).unwrapOr(0) == 45)
     * check((0 until 0).fold1({ x, y -> x * y }) == null)
     * ```
     */
    public fun fold1(f: (Item, Item) -> Item): Item? = this.next()?.let({ x -> this.fold(x, f) })

    /**
     * Accumulate the elements in the iterator in a tree-like manner.
     *
     * You can think of it as, while there's more than one item, repeatedly
     * combining adjacent items.  It does so in bottom-up-merge-sort order,
     * however, so that it needs only logarithmic stack space.
     *
     * This produces a call tree like the following (where the calls under
     * an item are done after reading that item):
     *
     * ```text
     * 1 2 3 4 5 6 7
     * │ │ │ │ │ │ │
     * └─f └─f └─f │
     *   │   │   │ │
     *   └───f   └─f
     *       │     │
     *       └─────f
     * ```
     *
     * Which, for non-associative functions, will typically produce a different
     * result than the linear call tree used by [Iterator.reduce]:
     *
     * ```text
     * 1 2 3 4 5 6 7
     * │ │ │ │ │ │ │
     * └─f─f─f─f─f─f
     * ```
     *
     * If `f` is associative you should also decide carefully:
     *
     * For an iterator producing `n` elements, both [Iterator.reduce] and `treeReduce` will
     * call `f` `n - 1` times. However, `treeReduce` will call `f` on earlier intermediate
     * results, which is beneficial for `f` that allocate and produce longer results for longer
     * arguments. For example if `f` combines arguments using `format`, then `treeReduce` will
     * operate on average on shorter arguments resulting in less bytes being allocated overall.
     *
     * Moreover, the output of `treeReduce` is preferable to that of [Iterator.reduce] in
     * certain cases. For example, building a binary search tree using `treeReduce` will result in
     * a balanced tree with height `O(ln(n))`, while [Iterator.reduce] will output a tree with
     * height `O(n)`, essentially a linked list.
     *
     * If `f` does not benefit from such a reordering, like `UInt.wrappingAdd`, prefer the
     * normal [Iterator.reduce] instead since it will most likely result in the generation of
     * simpler code because the compiler is able to optimize it.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
     * import structs.*
     *
     * val f = { a: RustAllocString, b: RustAllocString ->
     *     RustAllocString.from("f($a, $b)")
     * }
     * // The same tree as above
     * check((1 until 8).map({ x -> x.toString() }).treeReduce(f) == RustAllocString.from("f(f(f(1, 2), f(3, 4)), f(f(5, 6), 7))"))
     * // Like reduce, an empty iterator produces None
     * check((0 until 0).treeReduce({ x, y -> x * y }) == null)
     * // treeReduce matches reduce for associative operations...
     * check((0 until 10).treeReduce({ x, y -> x + y }) == (0 until 10).reduce({ x, y -> x + y }))
     * // ...but not for non-associative ones
     * check((0 until 10).treeReduce({ x, y -> x - y }) != (0 until 10).reduce({ x, y -> x - y }))
     * var totalLenReduce = 0
     * val reduceRes = (1 until 100).map({ x -> x.toString() }).reduce({ a, b ->
     *     val r = f(a, b)
     *     totalLenReduce += r.len()
     *     r
     * }).unwrap()
     * var totalLenTreeReduce = 0
     * val treeReduceRes = (1 until 100).map({ x -> x.toString() }).treeReduce({ a, b ->
     *     val r = f(a, b)
     *     totalLenTreeReduce += r.len()
     *     r
     * }).unwrap()
     * check(totalLenReduce == 33299)
     * check(totalLenTreeReduce == 4228)
     * check(reduceRes.len() == treeReduceRes.len())
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun treeReduce(f: (Item, Item) -> Item): Item? {
        fun <T, II> inner0(it: II, f1: (T, T) -> T): State<T> where II : Iterator<T> {
            // This function could be replaced with `it.next().okOr(None)`,
            // but half the useful treeReduce work is combining adjacent items,
            // so put that in a form that LLVM is more likely to optimize well.
            val a =
                when (val matchVal = if (it.hasNext()) it.next() else null) {
                    null -> {
                        return Result.Err(null)
                    }
                    else -> {
                        val v = matchVal
                        v
                    }
                }
            val b =
                when (val matchVal1 = if (it.hasNext()) it.next() else null) {
                    null -> {
                        return Result.Err(a)
                    }
                    else -> {
                        val v1 = matchVal1
                        v1
                    }
                }
            return Result.Ok(f1(a, b))
        }
        fun <T, II> inner(stop: Int, it: II, f1: (T, T) -> T): State<T> where II : Iterator<T> {
            var x = when (val tryResult = inner0(it, f1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()); else -> error("Unexpected Result variant: $tryResult") }
            for (height in 0 until stop) {
                // Try to get another tree the same size with which to combine it,
                // creating a new tree that's twice as big for next time around.
                val next =
                    if (height == 0) {
                        inner0(it, f1)
                    } else {
                        inner(height, it, f1)
                    }
                when {
                    next is Result.Ok -> {
                        val y = next.okValue()
                        x = f1(x, y)
                    }
                    // If we ran out of items, combine whatever we did manage
                    // to get.  It's better combined with the current value
                    // than something in a parent frame, because the tree in
                    // the parent is always as least as big as this one.
                    next is Result.Err && next.errValue() == null -> { return Result.Err(x) }
                    next is Result.Err && next.errValue() != null -> {
                        val errValueVal = next.errValue()!!
                        val y1 = errValueVal
                        return Result.Err(f1(x, y1))
                    }
                    else -> error("unreachable")
                }
            }
            return Result.Ok(x)
        }
        return when (val matchVal = inner(Int.MAX_VALUE, (this as SelfType), f)) {
            is Result.Err -> {
                val x = matchVal.errValue()
                x
            }
            else -> error("unreachable")
        }
    }

    /**
     * See [`treeReduce`](Itertools.treeReduce).
     */
    public fun treeFold1(f: (Item, Item) -> Item): Item? = this.treeReduce(f)

    /**
     * An iterator method that applies a function, producing a single, final value.
     *
     * `foldWhile()` is basically equivalent to [Iterator.fold] but with additional support for
     * early exit via short-circuiting.
     *
     * ```kotlin
     * import free.*
     * import itertools.FoldWhile.Done
     * import result.Ok as Continue
     * import structs.*
     *
     * val numbers = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
     * var result = 0
     * // for loop:
     * for (i in numbers) {
     *     if (i > 5) {
     *         break
     *     }
     *     result = result + i
     * }
     * // fold:
     * val result2 = numbers.iter().fold(0, { acc, x ->
     *     if (x > 5) {
     *         acc
     *     } else {
     *         acc + x
     *     }
     * })
     * // foldWhile:
     * val result3 = numbers.iter().foldWhile(0, { acc, x ->
     *     if (x > 5) {
     *         Done(acc)
     *     } else {
     *         Continue(acc + x)
     *     }
     * }).intoInner()
     * // they're the same
     * check(result == result2)
     * check(result2 == result3)
     * ```
     *
     * The big difference between the computations of `result2` and `result3` is that while
     * `fold()` called the provided closure for every item of the callee iterator,
     * `foldWhile()` actually stopped iterating as soon as it encountered `Fold.Done(_)`.
     */
    public fun <B> foldWhile(init: B, f: (B, Item) -> FoldWhile<B>): FoldWhile<B> {
        val result =
            this.tryFold(init, { acc, v -> when (val matchVal = f(acc, v)) {
                is FoldWhile.Continue -> {
                    val (acc1) = matchVal
                    Continue(acc1)
                }
                is FoldWhile.Done -> {
                    val (acc2) = matchVal
                    Break(acc2)
                }
            } })
        return when (result) {
            is ControlFlow.Continue -> {
                val acc = result.cfContinueValue()
                FoldWhile.Continue(acc)
            }
            is ControlFlow.Break -> {
                val acc1 = result.cfBreakValue()
                FoldWhile.Done(acc1)
            }
        }
    }

    /**
     * Iterate over the entire iterator and add all the elements.
     *
     * An empty iterator returns `None`, otherwise `Some(sum)`.
     *
     * # Panics
     *
     * When calling `sum1()` and a primitive integer type is being returned, this
     * method will panic if the computation overflows and debug assertions are
     * enabled.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val emptySum = (1 until 1).sum1<Int>()
     * check(emptySum == null)
     * val nonemptySum = (1 until 11).sum1<Int>()
     * check(nonemptySum == 55)
     * ```
     */
    public fun <S> sum1(): S? where S : Sum<Item> = this.next()?.let({ first -> listOf(first).chain(this).sum() })

    /**
     * Iterate over the entire iterator and multiply all the elements.
     *
     * An empty iterator returns `None`, otherwise `Some(product)`.
     *
     * # Panics
     *
     * When calling `product1()` and a primitive integer type is being returned,
     * method will panic if the computation overflows and debug assertions are
     * enabled.
     *
     * # Examples
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val emptyProduct = (1 until 1).product1<Int>()
     * check(emptyProduct == null)
     * val nonemptyProduct = (1 until 11).product1<Int>()
     * check(nonemptyProduct == 3628800)
     * ```
     */
    public fun <P> product1(): P? where P : io.github.kotlinmania.rustlang.core.iter.traits.accum.Product<Item> = this.next()?.let({ first -> listOf(first).chain(this).product() })

    /**
     * Collect all iterator elements into one of two
     * partitions. Unlike [Iterator.partition], each partition may
     * have a distinct type.
     *
     * ```kotlin
     * import either.Either
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val successesAndFailures = Vec.from(listOf(Result.Ok(1), Result.Err(false), Result.Err(true), Result.Ok(2)))
     * val (successes: Vec, failures: Vec) = ArrayDeque(successesAndFailures.asSlice()).partitionMap({ r ->
     *     when (r) { is Result.Ok -> {
     *         val v = r.okValue()
     *         Either.Left(v)
     *     }; is Result.Err -> {
     *         val v1 = r.errValue()
     *         Either.Right(v1)
     *     } }
     * })
     * check(successes.asSlice() == listOf(1, 2))
     * check(failures == booleanArrayOf(false, true))
     * ```
     */
    public fun <A, B, L, R> partitionMap(predicate: (Item) -> Either<L, R>, defaultAFn: () -> A, defaultBFn: () -> B): Pair<A, B> where A : Extend<L>, B : Extend<R> {
        val left = defaultAFn()
        val right = defaultBFn()
        this.forEach({ value -> when (val matchVal = predicate(value)) {
            is Either.Left -> {
                val (v) = matchVal
                left.extend(v)
            }
            is Either.Right -> {
                val (v1) = matchVal
                right.extend(v1)
            }
        } })
        return Pair(left, right)
    }

    /**
     * Partition a sequence of `Result`s into one list of all the `Ok` elements
     * and another list of all the `Err` elements.
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * val successesAndFailures = Vec.from(listOf(Result.Ok(1), Result.Err(false), Result.Err(true), Result.Ok(2)))
     * val (successes: Vec, failures: Vec) = ArrayDeque(successesAndFailures.asSlice()).partitionResult()
     * check(successes.asSlice() == listOf(1, 2))
     * check(failures == booleanArrayOf(false, true))
     * ```
     */
    public fun <A, B, T, E> partitionResult(): Pair<A, B> where A : Extend<T>, B : Extend<E> =
        this.partitionMap({ r -> when (r) { is Result.Ok -> {
            val v = r.okValue()
            Either.Left(v)
        }; is Result.Err -> {
            val v1 = r.errValue()
            Either.Right(v1)
        } } })

    /**
     * Return the minimum and maximum elements in the iterator.
     *
     * The return type `MinMaxResult` is an enum of three variants:
     *
     * - `NoElements` if the iterator is empty.
     * - `OneElement(x)` if the iterator has exactly one element.
     * - `MinMax(x, y)` is returned otherwise, where `x <= y`. Two
     *    values are equal if and only if there is more than one
     *    element in the iterator and all elements are equal.
     *
     * On an iterator of length `n`, `minmax` does `1.5 * n` comparisons,
     * and so is faster than calling `min` and `max` separately which does
     * `2 * n` comparisons.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import minmaxresult.MinMax
     * import minmaxresult.NoElements
     * import minmaxresult.OneElement
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().minmax() == NoElements)
     * val a1 = listOf(1)
     * check(a1.iter().minmax() == OneElement(1))
     * val a2 = listOf(1, 2, 3, 4, 5)
     * check(a2.iter().minmax() == MinMax(1, 5))
     * val a3 = listOf(1, 1, 1, 1)
     * check(a3.iter().minmax() == MinMax(1, 1))
     * ```
     *
     * The elements can be floats but no particular result is guaranteed
     * if an element is NaN.
     */
    @Suppress("UNCHECKED_CAST")
    public fun minmax(): MinMaxResult<Item> = minmaxImpl((this as SelfType), { Unit }, { x: SelfType.Item, y: SelfType.Item, _, _ -> x < y })

    /**
     * Return the minimum and maximum element of an iterator, as determined by
     * the specified function.
     *
     * The return value is a variant of [MinMaxResult] like for [`minmax`](Itertools.minmax).
     *
     * For the minimum, the first minimal element is returned.  For the maximum,
     * the last maximal element wins.  This matches the behavior of the standard
     * [Iterator.min] and [Iterator.max] methods.
     *
     * The keys can be floats but no particular result is guaranteed
     * if a key is NaN.
     */
    @Suppress("UNCHECKED_CAST")
    public fun <K> minmaxByKey(key: (Item) -> K): MinMaxResult<Item> = minmaxImpl((this as SelfType), key, { _, _, xk: K, yk: K -> (kmCompareValues(xk, yk) < 0) })

    /**
     * Return the minimum and maximum element of an iterator, as determined by
     * the specified comparison function.
     *
     * The return value is a variant of [MinMaxResult] like for [`minmax`](Itertools.minmax).
     *
     * For the minimum, the first minimal element is returned.  For the maximum,
     * the last maximal element wins.  This matches the behavior of the standard
     * [Iterator.min] and [Iterator.max] methods.
     */
    @Suppress("UNCHECKED_CAST")
    public fun minmaxBy(compare: (Item, Item) -> Ordering): MinMaxResult<Item> = minmaxImpl((this as SelfType), { Unit }, { x: SelfType.Item, y: SelfType.Item, _, _ -> Ordering.Less == compare(x, y) })

    /**
     * Return the position of the maximum element in the iterator.
     *
     * If several elements are equally maximum, the position of the
     * last of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMax() == null)
     * val a1 = listOf(-3, 0, 1, 5, -10)
     * check(a1.iter().positionMax() == 3)
     * val a2 = listOf(1, 1, -1, -1)
     * check(a2.iter().positionMax() == 1)
     * ```
     */
    public fun positionMax(): Int? = this.mapIndexed { index, item -> Pair(index, item) }.maxBy({ x, y -> kmCompareValues(x.second, y.second).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }).map({ x -> x.first })

    /**
     * Return the position of the maximum element in the iterator, as
     * determined by the specified function.
     *
     * If several elements are equally maximum, the position of the
     * last of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMaxByKey({ x -> x.abs() }) == null)
     * val a1 = intArrayOf(-3, 0, 1, 5, -10)
     * check(a1.iter().positionMaxByKey({ x -> x.abs() }) == 4)
     * val a2 = intArrayOf(1, 1, -1, -1)
     * check(a2.iter().positionMaxByKey({ x -> x.abs() }) == 3)
     * ```
     */
    public fun <K> positionMaxByKey(key: (Item) -> K): Int? = this.mapIndexed { index, item -> Pair(index, item) }.maxBy({ x, y -> kmCompareValues(key(x.second), key(y.second)).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }).map({ x -> x.first })

    /**
     * Return the position of the maximum element in the iterator, as
     * determined by the specified comparison function.
     *
     * If several elements are equally maximum, the position of the
     * last of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMaxBy({ x, y -> x.cmp(y) }) == null)
     * val a1 = intArrayOf(-3, 0, 1, 5, -10)
     * check(a1.iter().positionMaxBy({ x, y -> x.cmp(y) }) == 3)
     * val a2 = intArrayOf(1, 1, -1, -1)
     * check(a2.iter().positionMaxBy({ x, y -> x.cmp(y) }) == 1)
     * ```
     */
    public fun positionMaxBy(compare: (Item, Item) -> Ordering): Int? = this.mapIndexed { index, item -> Pair(index, item) }.maxBy({ x, y -> compare(x.second, y.second) }).map({ x -> x.first })

    /**
     * Return the position of the minimum element in the iterator.
     *
     * If several elements are equally minimum, the position of the
     * first of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMin() == null)
     * val a1 = listOf(-3, 0, 1, 5, -10)
     * check(a1.iter().positionMin() == 4)
     * val a2 = listOf(1, 1, -1, -1)
     * check(a2.iter().positionMin() == 2)
     * ```
     */
    public fun positionMin(): Int? = this.mapIndexed { index, item -> Pair(index, item) }.minBy({ x, y -> kmCompareValues(x.second, y.second).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }).map({ x -> x.first })

    /**
     * Return the position of the minimum element in the iterator, as
     * determined by the specified function.
     *
     * If several elements are equally minimum, the position of the
     * first of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMinByKey({ x -> x.abs() }) == null)
     * val a1 = intArrayOf(-3, 0, 1, 5, -10)
     * check(a1.iter().positionMinByKey({ x -> x.abs() }) == 1)
     * val a2 = intArrayOf(1, 1, -1, -1)
     * check(a2.iter().positionMinByKey({ x -> x.abs() }) == 0)
     * ```
     */
    public fun <K> positionMinByKey(key: (Item) -> K): Int? = this.mapIndexed { index, item -> Pair(index, item) }.minBy({ x, y -> kmCompareValues(key(x.second), key(y.second)).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }).map({ x -> x.first })

    /**
     * Return the position of the minimum element in the iterator, as
     * determined by the specified comparison function.
     *
     * If several elements are equally minimum, the position of the
     * first of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMinBy({ x, y -> x.cmp(y) }) == null)
     * val a1 = intArrayOf(-3, 0, 1, 5, -10)
     * check(a1.iter().positionMinBy({ x, y -> x.cmp(y) }) == 4)
     * val a2 = intArrayOf(1, 1, -1, -1)
     * check(a2.iter().positionMinBy({ x, y -> x.cmp(y) }) == 2)
     * ```
     */
    public fun positionMinBy(compare: (Item, Item) -> Ordering): Int? = this.mapIndexed { index, item -> Pair(index, item) }.minBy({ x, y -> compare(x.second, y.second) }).map({ x -> x.first })

    /**
     * Return the positions of the minimum and maximum elements in
     * the iterator.
     *
     * The return type [MinMaxResult] is an enum of three variants:
     *
     * - `NoElements` if the iterator is empty.
     * - `OneElement(xpos)` if the iterator has exactly one element.
     * - `MinMax(xpos, ypos)` is returned otherwise, where the
     *    element at `xpos` ≤ the element at `ypos`. While the
     *    referenced elements themselves may be equal, `xpos` cannot
     *    be equal to `ypos`.
     *
     * On an iterator of length `n`, `positionMinmax` does `1.5 * n`
     * comparisons, and so is faster than calling `positionMin` and
     * `positionMax` separately which does `2 * n` comparisons.
     *
     * For the minimum, if several elements are equally minimum, the
     * position of the first of them is returned. For the maximum, if
     * several elements are equally maximum, the position of the last
     * of them is returned.
     *
     * The elements can be floats but no particular result is
     * guaranteed if an element is NaN.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import minmaxresult.MinMax
     * import minmaxresult.NoElements
     * import minmaxresult.OneElement
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMinmax() == NoElements)
     * val a1 = listOf(10)
     * check(a1.iter().positionMinmax() == OneElement(0))
     * val a2 = listOf(-3, 0, 1, 5, -10)
     * check(a2.iter().positionMinmax() == MinMax(4, 3))
     * val a3 = listOf(1, 1, -1, -1)
     * check(a3.iter().positionMinmax() == MinMax(2, 1))
     * ```
     */
    public fun positionMinmax(): MinMaxResult<Int> =
        when (val matchVal = minmaxImpl(this.mapIndexed { index, item -> Pair(index, item) }, { Unit }, { x, y, _, _ -> x.field1 < y.field1 })) {
            is MinMaxResult.NoElements -> NoElements()
            is MinMaxResult.OneElement -> {
                val (x) = matchVal
                OneElement(x.first)
            }
            is MinMaxResult.MinMax -> {
                val (x1, y) = matchVal
                MinMax(x1.first, y.first)
            }
        }

    /**
     * Return the postions of the minimum and maximum elements of an
     * iterator, as determined by the specified function.
     *
     * The return value is a variant of [MinMaxResult] like for
     * [positionMinmax].
     *
     * For the minimum, if several elements are equally minimum, the
     * position of the first of them is returned. For the maximum, if
     * several elements are equally maximum, the position of the last
     * of them is returned.
     *
     * The keys can be floats but no particular result is guaranteed
     * if a key is NaN.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import minmaxresult.MinMax
     * import minmaxresult.NoElements
     * import minmaxresult.OneElement
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMinmaxByKey({ x -> x.abs() }) == NoElements)
     * val a1 = intArrayOf(10)
     * check(a1.iter().positionMinmaxByKey({ x -> x.abs() }) == OneElement(0))
     * val a2 = intArrayOf(-3, 0, 1, 5, -10)
     * check(a2.iter().positionMinmaxByKey({ x -> x.abs() }) == MinMax(1, 4))
     * val a3 = intArrayOf(1, 1, -1, -1)
     * check(a3.iter().positionMinmaxByKey({ x -> x.abs() }) == MinMax(0, 3))
     * ```
     *
     * [positionMinmax]: Self.positionMinmax
     */
    public fun <K> positionMinmaxByKey(key: (Item) -> K): MinMaxResult<Int> =
        when (val matchVal = this.mapIndexed { index, item -> Pair(index, item) }.minmaxByKey({ e -> key(e.second) })) {
            is NoElements -> NoElements()
            is OneElement -> {
                val (x) = matchVal
                OneElement(x.first)
            }
            is MinMax -> {
                val (x1, y) = matchVal
                MinMax(x1.first, y.first)
            }
        }

    /**
     * Return the postions of the minimum and maximum elements of an
     * iterator, as determined by the specified comparison function.
     *
     * The return value is a variant of [MinMaxResult] like for
     * [positionMinmax].
     *
     * For the minimum, if several elements are equally minimum, the
     * position of the first of them is returned. For the maximum, if
     * several elements are equally maximum, the position of the last
     * of them is returned.
     *
     * # Examples
     *
     * ```kotlin
     * import free.*
     * import minmaxresult.MinMax
     * import minmaxresult.NoElements
     * import minmaxresult.OneElement
     * import structs.*
     *
     * val a: IntArray = intArrayOf()
     * check(a.iter().positionMinmaxBy({ x, y -> x.cmp(y) }) == NoElements)
     * val a1 = intArrayOf(10)
     * check(a1.iter().positionMinmaxBy({ x, y -> x.cmp(y) }) == OneElement(0))
     * val a2 = intArrayOf(-3, 0, 1, 5, -10)
     * check(a2.iter().positionMinmaxBy({ x, y -> x.cmp(y) }) == MinMax(4, 3))
     * val a3 = intArrayOf(1, 1, -1, -1)
     * check(a3.iter().positionMinmaxBy({ x, y -> x.cmp(y) }) == MinMax(2, 1))
     * ```
     *
     * [positionMinmax]: Self.positionMinmax
     */
    public fun positionMinmaxBy(compare: (Item, Item) -> Ordering): MinMaxResult<Int> =
        when (val matchVal = this.mapIndexed { index, item -> Pair(index, item) }.minmaxBy({ x, y -> compare(x.second, y.second) })) {
            is NoElements -> NoElements()
            is OneElement -> {
                val (x) = matchVal
                OneElement(x.first)
            }
            is MinMax -> {
                val (x1, y) = matchVal
                MinMax(x1.first, y.first)
            }
        }

    /**
     * If the iterator yields exactly one element, that element will be returned, otherwise
     * an error will be returned containing an iterator that has the same output as the input
     * iterator.
     *
     * This provides an additional layer of validation over just calling `Iterator.next()`.
     * If your assumption that there should only be one element yielded is false this provides
     * the opportunity to detect and handle that, preventing errors at a distance.
     *
     * # Examples
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * check((0 until 10).filter({ x -> x == 2 }).exactlyOne().unwrap() == 2)
     * check((0 until 10).filter({ x -> x > 1 && x < 4 }).exactlyOne().unwrapErr().eq(2 until 4))
     * check((0 until 10).filter({ x -> x > 1 && x < 5 }).exactlyOne().unwrapErr().eq(2 until 5))
     * check((0 until 10).filter({ false }).exactlyOne().unwrapErr().eq(0 until 0))
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun exactlyOne(): Result<Item, ExactlyOneError<SelfType, Item>> =
        when (val matchVal = this.next()) {
            null -> Result.Err<Item, ExactlyOneError<SelfType, Item>>(ExactlyOneError.new(null, (this as SelfType)))
            else -> {
                val first = matchVal
                when (val matchVal1 = this.next()) {
                    null -> Result.Ok<Item, ExactlyOneError<SelfType, Item>>(first)
                    else -> {
                        val second = matchVal1
                        Result.Err<Item, ExactlyOneError<SelfType, Item>>(ExactlyOneError.new(Either.Left(listOf(first, second)), (this as SelfType)))
                    }
                }
            }
        }

    /**
     * If the iterator yields no elements, `Ok(None)` will be returned. If the iterator yields
     * exactly one element, that element will be returned, otherwise an error will be returned
     * containing an iterator that has the same output as the input iterator.
     *
     * This provides an additional layer of validation over just calling `Iterator.next()`.
     * If your assumption that there should be at most one element yielded is false this provides
     * the opportunity to detect and handle that, preventing errors at a distance.
     *
     * # Examples
     * ```kotlin
     * import free.*
     * import structs.*
     *
     * check((0 until 10).filter({ x -> x == 2 }).atMostOne().unwrap() == 2)
     * check((0 until 10).filter({ x -> x > 1 && x < 4 }).atMostOne().unwrapErr().eq(2 until 4))
     * check((0 until 10).filter({ x -> x > 1 && x < 5 }).atMostOne().unwrapErr().eq(2 until 5))
     * check((0 until 10).filter({ false }).atMostOne().unwrap() == null)
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    public fun atMostOne(): Result<Item?, ExactlyOneError<SelfType, Item>> =
        when (val matchVal = this.next()) {
            null -> Result.Ok<Item?, ExactlyOneError<SelfType, Item>>(null)
            else -> {
                val first = matchVal
                when (val matchVal1 = this.next()) {
                    null -> Result.Ok<Item?, ExactlyOneError<SelfType, Item>>(first)
                    else -> {
                        val second = matchVal1
                        Result.Err<Item?, ExactlyOneError<SelfType, Item>>(ExactlyOneError.new(Either.Left(listOf(first, second)), (this as SelfType)))
                    }
                }
            }
        }

    /**
     * Returns the length of the iterator if one exists.
     * Otherwise return `self.sizeHint()`.
     *
     * Fallible [ExactSizeIterator.len].
     *
     * Inherits guarantees and restrictions from [Iterator.sizeHint].
     *
     * ```kotlin
     * import free.*
     * import io.github.kotlinmania.rustlang.core.result.Result
     * import structs.*
     *
     * check((List(10) { 0 }.iter().tryLen()).rustEquals(Result.Ok(10)))
     * check(((10 until 15).tryLen()).rustEquals(Result.Ok(5)))
     * check(((15 until 10).tryLen()).rustEquals(Result.Ok(0)))
     * check(((10 until Int.MAX_VALUE).tryLen()).rustEquals(Result.Err(Pair(Int.MAX_VALUE, null))))
     * check(((10 until 15).filter({ x -> x % 2 == 0 }).tryLen()).rustEquals(Result.Err(Pair(0, 5))))
     * ```
     */
    public fun tryLen(): Result<Int, SizeHint> {
        val sh = this.sizeHint()
        return when {
            sh.second != null && sh.first == sh.second -> {
                val lo = sh.first
                Result.Ok<Int, SizeHint>(lo)
            }
            else -> Result.Err<Int, SizeHint>(sh)
        }
    }
}

/**
 * Return an iterator adaptor that borrows from this iterator and
 * takes items while the closure `accept` returns `true`.
 *
 * This adaptor can only be used on iterators that implement `PeekingNext`
 * like `.peekable()`, `putBack` and a few other collection iterators.
 *
 * The last and rejected element (first `false`) is still available when
 * `peekingTakeWhile` is done.
 *
 * See also [`takeWhileRef`](Itertools.takeWhileRef)
 * which is a similar adaptor.
 */
public fun <SelfType : PeekingNext> SelfType.peekingTakeWhile(accept: (Item) -> Boolean): PeekingTakeWhile<SelfType, (Item) -> Boolean, Item> = peekingTakeWhile(this, accept)

/**
 * Converts an iterator of tuples into a tuple of containers.
 *
 * It consumes an entire iterator of n-ary tuples, producing `n` collections, one for each
 * column.
 *
 * This function is, in some sense, the opposite of [multizip].
 *
 * ```kotlin
 * import free.*
 * import structs.*
 * import unziptuple.multiunzip
 *
 * val inputs = Vec.from(listOf(Triple(1, 2, 3), Triple(4, 5, 6), Triple(7, 8, 9)))
 * val (a: Vec, b: Vec, c: Vec) = ArrayDeque(inputs.asSlice()).multiunzip()
 * check(a == Vec.from(listOf(1, 4, 7)))
 * check(b == Vec.from(listOf(2, 5, 8)))
 * check(c == Vec.from(listOf(3, 6, 9)))
 * ```
 */
public inline fun <SelfType, reified FromI> SelfType.multiunzip(): FromI = this.multiunzip()

/**
 * An enum used for controlling the execution of `foldWhile`.
 *
 * See [`foldWhile`](Itertools.foldWhile) for more information.
 */
public sealed class FoldWhile<T> {
    /**
     * Continue folding with this value
     */
    public data class Continue<T>(public var value: T) : FoldWhile<T>()
    /**
     * Fold is complete and will return this value
     */
    public data class Done<T>(public var value: T) : FoldWhile<T>()

    public fun rustEquals(other: FoldWhile<T>): Boolean = this == other

    /**
     * Return the value in the continue or done.
     */
    public open fun intoInner(): T =
        when (this) {
            is FoldWhile.Continue -> {
                val (x) = this
                x
            }
            is FoldWhile.Done -> {
                val (x1) = this
                x1
            }
        }

    /**
     * Return true if `self` is `Done`, false if it is `Continue`.
     */
    public open fun isDone(): Boolean =
        when (this) {
            is FoldWhile.Continue -> false
            is FoldWhile.Done -> true
        }
}
