// port-lint: source duplicates_impl.rs
package io.github.kotlinmania.itertools.duplicatesimpl

import io.github.kotlinmania.itertools.duplicatesimpl.priv.ByFn
import io.github.kotlinmania.itertools.duplicatesimpl.priv.ById

/**
 * An iterator adapter to filter for duplicate elements.
 *
 * See [`duplicatesBy`](Itertools.duplicatesBy) for more information.
 */
public typealias DuplicatesBy<I, V, F> = io.github.kotlinmania.itertools.duplicatesimpl.priv.DuplicatesBy<I, V, ByFn<F>, Item>

/**
 * Create a new `DuplicatesBy` iterator.
 */
public fun <Item, I, Key> duplicatesBy(iter: I, f: (Item) -> Key): DuplicatesBy<I, Key, (Item) -> Key, Item> where I : Iterator<Item> = DuplicatesBy.new(iter, ByFn(f))

/**
 * An iterator adapter to filter out duplicate elements.
 *
 * See [`duplicates`](Itertools.duplicates) for more information.
 */
public typealias Duplicates<I> = io.github.kotlinmania.itertools.duplicatesimpl.priv.DuplicatesBy<I, Item, ById, Item>

/**
 * Create a new `Duplicates` iterator.
 */
public fun <Item, I> duplicates(iter: I): Duplicates<I> where I : Iterator<Item> = DuplicatesBy.new(iter, ById())
