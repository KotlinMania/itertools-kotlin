// port-lint: source concat_impl.rs
package io.github.kotlinmania.itertools.concatimpl

/**
 * Combine all an iterator's elements into one element by using [Extend].
 *
 * [IntoIterator]-enabled version of [`Itertools.concat`](Itertools.concat).
 *
 * This combinator will extend the first item with each of the rest of the
 * items of the iterator. If the iterator is empty, the default value of
 * `I.Item` is returned.
 *
 * ```kotlin
 * import itertools.concat
 *
 * val input = Vec.from(listOf(Vec.from(listOf(1)), Vec.from(listOf(2, 3)), Vec.from(listOf(4, 5, 6))))
 * check(concat(input) == Vec.from(listOf(1, 2, 3, 4, 5, 6)))
 * ```
 */
public fun <I> concat(iterable: I, defaultItemFn: () -> Item): Item =
    iterable.iterator().reduce({ a, b ->
        a.extend(b, defaultItemFn)
        a
    }).unwrapOrDefault()
