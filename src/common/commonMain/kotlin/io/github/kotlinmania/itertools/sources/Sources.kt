// port-lint: source sources.rs
package io.github.kotlinmania.itertools.sources

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.result.Result

// Iterators that are sources (produce elements from parameters,
// not from another iterator).

/**
 * Creates a new unfold source with the specified closure as the "iterator
 * function" and an initial state to eventually pass to the closure
 *
 * `unfold` is a general iterator builder: it has a mutable state value,
 * and a closure with access to the state that produces the next value.
 *
 * This more or less equivalent to a regular struct with an [Iterator]
 * implementation, and is useful for one-off iterators.
 *
 * ```kotlin
 * import itertools.assertEqual
 * import itertools.unfold
 *
 * var fibonacci = unfold(Pair(1u, 1u), { (x1, x2) ->
 *     // Attempt to get the next Fibonacci number
 *     val next = x1.saturatingAdd(x2)
 *     // Shift left: ret <- x1 <- x2 <- next
 *     val ret = x1
 *     x1 = x2
 *     x2 = next
 *     // If addition has saturated at the maximum, we are finished
 *     if (ret == x1 && ret > 1) {
 *         null
 *     } else {
 *         ret
 *     }
 * })
 * assertEqual(fibonacci.byRef().take(8), Vec.from(listOf(1, 1, 2, 3, 5, 8, 13, 21)))
 * check(fibonacci.last() == 2971215073)
 * ```
 */
public fun <A, St> unfold(initialState: St, f: (St) -> A?): Unfold<St, (St) -> A?> = Unfold(f = f, state = initialState)

/**
 * See [`unfold`](unfold) for more information.
 */
public open class Unfold<St, F>(
    public var f: F,
    /**
     * Internal state that will be passed to the closure on the next iteration
     */
    public var state: St,
) {
    public open fun clone(): Unfold<St, F> = Unfold(f, state)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Unfold").field("state", this.state).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <A, St> (Unfold<St, (St) -> A?>).next(): A? = (this.f)(this.state)

/**
 * An iterator that infinitely applies function to value and yields results.
 *
 * This `class` is created by the [`iterate`](iterate) function.
 * See its documentation for more.
 */
public open class Iterate<St, F>(
    public var state: St,
    public var f: F,
) {
    public open fun clone(): Iterate<St, F> = Iterate(state, f)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Iterate").field("state", this.state).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <St> (Iterate<St, (St) -> St>).next(): St? {
    val nextState = (this.f)(this.state)
    return (this.state).also { this.state = nextState }
}

public fun <St> (Iterate<St, (St) -> St>).sizeHint(): Pair<Int, Int?> = Pair(Int.MAX_VALUE, null)

/**
 * Creates a new iterator that infinitely applies function to value and yields results.
 *
 * ```kotlin
 * import itertools.assertEqual
 * import itertools.iterate
 *
 * assertEqual(iterate(1, { i -> i % 3 + 1 }).take(5), Vec.from(listOf(1, 2, 3, 1, 2)))
 * ```
 *
 * **Panics** if compute the next value does.
 *
 * ```kotlin
 * var it = iterate(25u, { x -> x - 10 }).takeWhile({ x -> x > 10 })
 * check(it.next() == 25)
 * // `Iterate` holds 15.
 * check(it.next() == 15)
 * // `Iterate` holds 5.
 * it.next()
 * // `5 - 10` overflows.
 * ```
 *
 * You can alternatively use [core.iter.successors] as it better describes a finite iterator.
 */
public fun <St> iterate(initialValue: St, f: (St) -> St): Iterate<St, (St) -> St> = Iterate(state = initialValue, f = f)
