// port-lint: source cons_tuples_impl.rs
package io.github.kotlinmania.itertools.constuplesimpl

import io.github.kotlinmania.itertools.adaptors.map.MapSpecialCase
import io.github.kotlinmania.rustlang.core.mem.component10
import io.github.kotlinmania.rustlang.core.mem.component11
import io.github.kotlinmania.rustlang.core.mem.component12
import io.github.kotlinmania.rustlang.core.mem.component6
import io.github.kotlinmania.rustlang.core.mem.component7
import io.github.kotlinmania.rustlang.core.mem.component8
import io.github.kotlinmania.rustlang.core.mem.component9

public fun <K, L, X> ConsTuplesFn.call(tupleArg0: Pair<Pair<K, L>, X>): Triple<K, L, X> {
    val (K, L, X) = tupleArg0
    return Triple(K, L, X)
}

public fun <J, K, L, X> ConsTuplesFn.callJKLX(tupleArg0: Pair<Triple<J, K, L>, X>): List<Any?> {
    val (J, K, L, X) = tupleArg0
    return listOf(J, K, L, X)
}

public fun <I, J, K, L, X> ConsTuplesFn.callIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (I, J, K, L, X) = tupleArg0
    return listOf(I, J, K, L, X)
}

public fun <H, I, J, K, L, X> ConsTuplesFn.callHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (H, I, J, K, L, X) = tupleArg0
    return listOf(H, I, J, K, L, X)
}

public fun <G, H, I, J, K, L, X> ConsTuplesFn.callGHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (G, H, I, J, K, L, X) = tupleArg0
    return listOf(G, H, I, J, K, L, X)
}

public fun <F, G, H, I, J, K, L, X> ConsTuplesFn.callFGHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (F, G, H, I, J, K, L, X) = tupleArg0
    return listOf(F, G, H, I, J, K, L, X)
}

public fun <E, F, G, H, I, J, K, L, X> ConsTuplesFn.callEFGHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (E, F, G, H, I, J, K, L, X) = tupleArg0
    return listOf(E, F, G, H, I, J, K, L, X)
}

public fun <D, E, F, G, H, I, J, K, L, X> ConsTuplesFn.callDEFGHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (D, E, F, G, H, I, J, K, L, X) = tupleArg0
    return listOf(D, E, F, G, H, I, J, K, L, X)
}

public fun <C, D, E, F, G, H, I, J, K, L, X> ConsTuplesFn.callCDEFGHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (C, D, E, F, G, H, I, J, K, L, X) = tupleArg0
    return listOf(C, D, E, F, G, H, I, J, K, L, X)
}

public fun <B, C, D, E, F, G, H, I, J, K, L, X> ConsTuplesFn.callBCDEFGHIJKLX(tupleArg0: Pair<List<Any?>, X>): List<Any?> {
    val (B, C, D, E, F, G, H, I, J, K, L, X) = tupleArg0
    return listOf(B, C, D, E, F, G, H, I, J, K, L, X)
}

public open class ConsTuplesFn {
    public open fun clone(): ConsTuplesFn = ConsTuplesFn()

    public companion object
}

/**
 * An iterator that maps an iterator of tuples like
 * `((A, B), C)` to an iterator of `(A, B, C)`.
 *
 * Used by the `iproduct()` macro.
 */
public typealias ConsTuples<I> = MapSpecialCase<I, ConsTuplesFn>

/**
 * Create an iterator that maps for example iterators of
 * `((A, B), C)` to `(A, B, C)`.
 */
public fun <I> consTuples(iterable: I): ConsTuples<IntoIter> = ConsTuples(iter = iterable.iterator(), f = ConsTuplesFn())
