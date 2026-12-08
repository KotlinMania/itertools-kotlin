// port-lint: source free.rs
package io.github.kotlinmania.itertools.free

import io.github.kotlinmania.itertools.intersperse
import io.github.kotlinmania.itertools.intersperse.Intersperse
import io.github.kotlinmania.itertools.intersperse.IntersperseWith
import io.github.kotlinmania.itertools.intersperseWith
import io.github.kotlinmania.rustlang.core.iter.adapters.chain.Chain
import io.github.kotlinmania.rustlang.core.iter.adapters.cloned.Cloned
import io.github.kotlinmania.rustlang.core.iter.adapters.enumerate.Enumerate
import io.github.kotlinmania.rustlang.core.iter.adapters.rev.Rev
import io.github.kotlinmania.rustlang.core.iter.adapters.zip.Zip

// Free functions that create iterator adaptors or call iterator methods.
//
// The benefit of free functions is that they accept any [IntoIterator] as
// argument, so the resulting code may be easier to read.

/**
 * Iterate `iterable` with a particular value inserted between each element.
 *
 * [IntoIterator] enabled version of [Iterator.intersperse].
 *
 * ```kotlin
 * import itertools.assertEqual
 * import itertools.intersperse
 *
 * assertEqual(intersperse(0 until 3, 8), Vec.from(listOf(0, 8, 1, 8, 2)))
 * ```
 */
public fun <I> intersperse(iterable: I, element: Item): Intersperse<IntoIter> = iterable.iterator().intersperse(element)

/**
 * Iterate `iterable` with a particular value created by a function inserted
 * between each element.
 *
 * [IntoIterator] enabled version of [Iterator.intersperseWith].
 *
 * ```kotlin
 * import itertools.assertEqual
 * import itertools.intersperseWith
 *
 * var i = 10
 * assertEqual(intersperseWith(0 until 3, {
 *     i -= 1
 *     i
 * }), Vec.from(listOf(0, 9, 1, 8, 2)))
 * check(i == 8)
 * ```
 */
public fun <I> intersperseWith(iterable: I, element: () -> Item): IntersperseWith<IntoIter, () -> Item, Item> = iterable.iterator().intersperseWith(element)

/**
 * Iterate `iterable` with a running index.
 *
 * [IntoIterator] enabled version of [Iterator.enumerate].
 *
 * ```kotlin
 * import itertools.enumerate
 *
 * for ((i, elt) in enumerate(listOf(1, 2, 3))) {
 *     // loop body
 * }
 * ```
 */
public fun <I> enumerate(iterable: I): Enumerate<IntoIter> = iterable.iterator().mapIndexed { index, item -> Pair(index, item) }

/**
 * Iterate `iterable` in reverse.
 *
 * [IntoIterator] enabled version of [Iterator.rev].
 *
 * ```kotlin
 * import itertools.rev
 *
 * for (elt in rev(listOf(1, 2, 3))) {
 *     // loop body
 * }
 * ```
 */
public fun <Item, I> rev(iterable: I): Rev<IntoIter> = iterable.iterator().rev()

/**
 * Converts the arguments to iterators and zips them.
 *
 * [IntoIterator] enabled version of [Iterator.zip].
 *
 * ## Example
 *
 * ```kotlin
 * import itertools.zip
 *
 * val result: Vec<Pair<Int, Char>, Global> = Vec.new()
 * for ((a, b) in zip(listOf(1, 2, 3, 4, 5), listOf('a', 'b', 'c'))) {
 *     result.push(Pair(a, b))
 * }
 * check(result == Vec.from(listOf(Pair(1, 'a'), Pair(2, 'b'), Pair(3, 'c'))))
 * ```
 */
public fun <I, J> zip(i: I, j: J): Zip<IntoIter, IntoIter> = (i.iterator().zip(j))

/**
 * Takes two iterables and creates a new iterator over both in sequence.
 *
 * [IntoIterator] enabled version of [Iterator.chain].
 *
 * ## Example
 * ```kotlin
 * import itertools.chain
 *
 * val result: Vec<Int, Global> = Vec.new()
 * for (element in chain(listOf(1, 2, 3), listOf(4))) {
 *     result.push(element)
 * }
 * check(result == Vec.from(listOf(1, 2, 3, 4)))
 * ```
 */
public fun <I, J> chain(i: I, j: J): Chain<IntoIter, IntoIter> where J : Iterable<Item> = i.iterator().chain(j)

/**
 * Create an iterator that clones each element from `T` to `T`.
 *
 * [IntoIterator] enabled version of [Iterator.cloned].
 *
 * ```kotlin
 * import itertools.cloned
 *
 * check(cloned("abc".encodeToByteArray()).next() == 97u.toUByte())
 * ```
 */
public fun <I, T> cloned(iterable: I): Cloned<Iterator<T>> where I : Iterable<T> = iterable

/**
 * Perform a fold operation over the iterable.
 *
 * [IntoIterator] enabled version of [Iterator.fold].
 *
 * ```kotlin
 * import itertools.fold
 *
 * check(fold(listOf(1.0, 2.0, 3.0), 0.0, { a, b -> kmMaxnumf32(a, b.toFloat()) }) == 3.0)
 * ```
 */
public fun <I, B> fold(iterable: I, init: B, f: (B, Item) -> B): B = iterable.iterator().fold(init, f)

/**
 * Test whether the predicate holds for all elements in the iterable.
 *
 * [IntoIterator] enabled version of [Iterator.all].
 *
 * ```kotlin
 * import itertools.all
 *
 * check(all(listOf(1, 2, 3), { elt -> elt > 0 }))
 * ```
 */
public fun <I> all(iterable: I, f: (Item) -> Boolean): Boolean = iterable.iterator().all(f)

/**
 * Test whether the predicate holds for any elements in the iterable.
 *
 * [IntoIterator] enabled version of [Iterator.any].
 *
 * ```kotlin
 * import itertools.any
 *
 * check(any(listOf(0, -1, 2), { elt -> elt > 0 }))
 * ```
 */
public fun <I> any(iterable: I, f: (Item) -> Boolean): Boolean = iterable.iterator().any(f)

/**
 * Return the maximum value of the iterable.
 *
 * [IntoIterator] enabled version of [Iterator.max].
 *
 * ```kotlin
 * import itertools.max
 *
 * check(max(0 until 10) == 9)
 * ```
 */
public fun <I> max(iterable: I): Item? = iterable.iterator().max()

/**
 * Return the minimum value of the iterable.
 *
 * [IntoIterator] enabled version of [Iterator.min].
 *
 * ```kotlin
 * import itertools.min
 *
 * check(min(0 until 10) == 0)
 * ```
 */
public fun <I> min(iterable: I): Item? = iterable.iterator().min()
