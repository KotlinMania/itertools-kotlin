package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.option.Option
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Create an iterator that interleaves elements in `i` and `j`.
 *
 * [IntoIterator] enabled version of [`Itertools.interleave`](Itertools.interleave).
 */
public fun <I, J> interleave(i: I, j: J): Interleave<IntoIter, IntoIter> where J : Iterable<Item> = Interleave(i = i.iterator().fuse(), j = j.iterator().fuse(), nextComingFromJ = false)

/**
 * Create a new `InterleaveShortest` iterator.
 */
public fun <Item, I, J> interleaveShortest(i: I, j: J): InterleaveShortest<I, J, Item, Item> where I : Iterator<Item>, J : Iterator<Item> = InterleaveShortest(i = i, j = j, nextComingFromJ = false)

/**
 * Create an iterator where you can put back a single item
 */
public fun <I> putBack(iterable: I): PutBack<IntoIter, Item> = PutBack(top = null, iter = iterable.iterator())

/**
 * Create a new cartesian product iterator
 *
 * Iterator element type is `(I.Item, J.Item)`.
 */
public fun <ItemI, ItemJ, I, J> cartesianProduct(i: I, j: J, cloneJFn: (J) -> J = { it }): Product<I, J, ItemI> = Product(aCur = Option.None<ItemI?>(), a = i, b = cloneJFn(j), bOrig = j)

/**
 * Create a new Batching iterator.
 */
public fun <I, F> batching(iter: I, f: F): Batching<I, F> = Batching(f = f, iter = iter)

/**
 * Create a new `TakeWhileRef` from a reference to clonable iterator.
 */
public fun <Item, I, F> takeWhileRef(iter: I, f: F): TakeWhileRef<I, F> where I : Iterator<Item> = TakeWhileRef(iter = iter, f = f)

/**
 * Create a new `WhileSome<I>`.
 */
public fun <I> whileSome(iter: I): WhileSome<I> = WhileSome(iter = iter)

/**
 * Create a new `TupleCombinations` from a clonable iterator.
 */
public fun <Item, Combination, T, I> tupleCombinations(iter: I, fromCombinationFn: (I) -> Combination): TupleCombinations<I, T, Item, Combination> where I : Iterator<Item>, Combination : Iterable<T> = TupleCombinations<I, T>(iter = T.Combination.from(iter), mi = PhantomData())

// https://en.wikipedia.org/wiki/BinomialCoefficient#InProgrammingLanguages
public fun checkedBinomial(n: Int, k: Int): Int? {
    var n1 = n
    var k1 = k
    if (n1 < k1) {
        return 0
    }
    // `factorial(n) / factorial(n - k) / factorial(k)` but trying to avoid it overflows:
    k1 = (n1 - k1).min(k1)
    // symmetry
    var c = 1
    for (i in 1..k1) {
        c = ((((c / i).checkedMul(n1) ?: return null)).checkedAdd(((c % i).checkedMul(n1) ?: return null) / i) ?: return null)
        n1 -= 1
    }
    return c
}

/**
 * Create a new `FilterOk` iterator.
 */
public fun <I, T, E> filterOk(iter: I, f: (T) -> Boolean): FilterOk<I, (T) -> Boolean> where I : Iterator<Result<T, E>> = FilterOk(iter = iter, f = f)

internal fun <T, E> transposeResult(result: Result<T?, E>): Result<T, E>? =
    when {
        result is Result.Ok && result.okValue() != null -> {
            val okValueVal = result.okValue()!!
            val v = okValueVal
            Result.Ok(v)
        }
        result is Result.Ok && result.okValue() == null -> null
        result is Result.Err -> {
            val e = result.errValue()
            Result.Err(e)
        }
        else -> error("unreachable")
    }

/**
 * Create a new `FilterOk` iterator.
 */
public fun <I, T, U, E> filterMapOk(iter: I, f: (T) -> U?): FilterMapOk<I, (T) -> U?> where I : Iterator<Result<T, E>> = FilterMapOk(iter = iter, f = f)

/**
 * Create a new `Positions` iterator.
 */
public fun <Item, I> positions(iter: I, f: (Item) -> Boolean): Positions<I, (Item) -> Boolean> where I : Iterator<Item> {
    val iter1 = iter.mapIndexed { index, item -> Pair(index, item) }
    return Positions(iter = iter1, f = f)
}

/**
 * Create a new `Update` iterator.
 */
public fun <Item, I> update(iter: I, f: (Item) -> Unit): Update<I, (Item) -> Unit> where I : Iterator<Item> = Update(iter = iter, f = f)

// This snippet generates the twelve `implTupleCombination` invocations:
// use core.iter;
// use itertools.Itertools;
//
// for i in 2..=12 (
// println("implTupleCombination(Tuple(arity)Combination Tuple(prev)Combination; (idents));",
// arity = i,
// prev = i - 1,
// idents = (`a`..'z').take(i - 1).join(" "),
// );
// )
// It could probably be replaced by a bit more macro cleverness.
