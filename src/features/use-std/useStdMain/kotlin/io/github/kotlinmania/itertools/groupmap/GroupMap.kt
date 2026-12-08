// port-lint: source group_map.rs
package io.github.kotlinmania.itertools.groupmap

import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec

/**
 * Return a `HashMap` of keys mapped to a list of their corresponding values.
 *
 * See [`intoGroupMap`](Itertools.intoGroupMap)
 * for more information.
 */
public fun <I, K, V> intoGroupMap(iter: I): MutableMap<K, Vec<V, Global>> where I : Iterator<Pair<K, V>> {
    val lookup = mutableMapOf()
    iter.forEach({ (key, value) ->
        lookup.entry(key).orInsertWith(Vec::new).push(value)
    })
    return lookup
}

public fun <I, K, V> intoGroupMapBy(iter: I, f: (V) -> K): MutableMap<K, Vec<V, Global>> where I : Iterator<V> = intoGroupMap(iter.map({ v -> Pair(f(v), v) }))
