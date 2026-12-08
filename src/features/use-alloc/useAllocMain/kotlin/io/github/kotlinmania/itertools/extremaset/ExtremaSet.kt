// port-lint: source extrema_set.rs
package io.github.kotlinmania.itertools.extremaset

import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less

/**
 * Implementation guts for `minSet`, `minSetBy`, and `minSetByKey`.
 */
public fun <Item, I, K> minSetImpl(it: I, keyFor: (Item) -> K, compare: (Item, Item, K, K) -> Ordering): Vec<Item, Global> where I : Iterator<Item> =
    when (val matchVal = if (it.hasNext()) it.next() else null) {
        null -> Vec.new()
        else -> {
            val element = matchVal
            var currentKey = keyFor(element)
            val result = Vec.from(listOf(element))
            it.forEach({ element1 ->
                val key = keyFor(element1)
                when (compare(element1, result.get(0), key, currentKey)) {
                    Ordering.Less -> {
                        result.clear()
                        result.push(element1)
                        currentKey = key
                    }
                    Ordering.Equal -> {
                        result.push(element1)
                    }
                    Ordering.Greater -> {}
                }
            })
            result
        }
    }

/**
 * Implementation guts for `axSet`, `maxSetBy`, and `maxSetByKey`.
 */
public fun <Item, I, K> maxSetImpl(it: I, keyFor: (Item) -> K, compare: (Item, Item, K, K) -> Ordering): Vec<Item, Global> where I : Iterator<Item> =
    minSetImpl(it, keyFor, { it1: Item, it2: Item, key1: K, key2: K ->
        compare(it2, it1, key2, key1)
    })
