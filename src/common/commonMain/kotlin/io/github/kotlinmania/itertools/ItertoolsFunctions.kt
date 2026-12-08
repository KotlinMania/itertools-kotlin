package io.github.kotlinmania.itertools

import io.github.kotlinmania.rustlang.core.mem.swap

/**
 * Return `true` if both iterables produce equal sequences
 * (elements pairwise equal and sequences of the same length),
 * `false` otherwise.
 *
 * [IntoIterator] enabled version of [Iterator.eq].
 *
 * ```kotlin
 * import free.*
 * import structs.*
 *
 * check(Itertools.equal(Vec.from(listOf(1, 2, 3)), 1 until 4))
 * check(!Itertools.equal(listOf(0, 0), listOf(0, 0, 0)))
 * ```
 */
public fun <I, J> equal(a: I, b: J): Boolean = a.iterator().eq(b)

/**
 * Assert that two iterables produce equal sequences, with the same
 * semantics as [`equal`](equal).
 *
 * **Panics** on assertion failure with a message that shows the
 * two different elements and the iteration index.
 *
 * ```kotlin
 * import free.*
 * import structs.*
 *
 * assertEqual("exceed".split('c'), "excess".split('c'))
 * // ^PANIC: panicked at Failed assertion Some("eed") == Some("ess") for iteration 1'.
 * ```
 */
public fun <I, J> assertEqual(a: I, b: J) {
    val ia = a.iterator()
    val ib = b.iterator()
    var i: Int = 0
    while (true) {
        run {
            val matchVal = Pair(ia.next(), ib.next())
            when {
                matchVal.first == null && matchVal.second == null -> { return }
                else -> {
                    val a1 = matchVal.first
                    val b1 = matchVal.second
                    val equal =
                        run {
                            val matchVal1 = Pair(a1, b1)
                            when {
                                matchVal1.first != null && matchVal1.second != null -> {
                                    val a2 = matchVal1.first!!
                                    val b2 = matchVal1.second!!
                                    a2 == b2
                                }
                                else -> false
                            }
                        }
                    check(equal) { "Failed assertion $a1 == $b1 for iteration $i" }
                    i += 1
                }
            }
        }
    }
}

/**
 * Partition a sequence using predicate `pred` so that elements
 * that map to `true` are placed before elements which map to `false`.
 *
 * The order within the partitions is arbitrary.
 *
 * Return the index of the split point.
 *
 * ```kotlin
 * import free.*
 * import structs.*
 *
 * val data = mutableListOf(7, 1, 1, 7, 1, 1, 7)
 * val splitIndex = partition(data, { elt -> elt >= 3 })
 * check(data == listOf(7, 7, 7, 1, 1, 1, 1))
 * check(splitIndex == 3)
 * ```
 */
public fun <Item, A, I> partition(iter: I, pred: (A) -> Boolean): Int where I : Iterable<A> {
    var splitIndex = 0
    val iter1 = iter.iterator()
    while (true) {
        val matchVal = if (iter1.hasNext()) iter1.next() else null
        if (matchVal == null) break
        val front = matchVal
        if (!pred(front)) {
            when (val matchVal1 = iter1.rfind({ back -> pred(back) })) {
                null -> { break }
                else -> {
                    val back = matchVal1
                    swap(front, back)
                }
            }
        }
        splitIndex += 1
    }
    return splitIndex
}

private const val IPRODUCT_TEMPLATE: String = "\$i"

private const val IPRODUCT_TEMPLATE_1: String = "iproduct(@flatten consTuples(iproduct(\$i, \$j)), \$(\$k,) *)"

private const val IPRODUCT_TEMPLATE_2: String = "stdIter.once(())"

private const val IPRODUCT_TEMPLATE_3: String = "stdIter.Iterator.map(stdIter.IntoIterator.intoIter(\$i), | elt |(elt,))"

private const val IPRODUCT_TEMPLATE_4: String = "Itertools.cartesianProduct(stdIter.IntoIterator.intoIter(\$i), stdIter.IntoIterator.intoIter(\$j),)"

private const val IPRODUCT_TEMPLATE_5: String = "iproduct(@flatten iproduct(\$i, \$j), \$(\$k,) +)"

private const val IZIP_TEMPLATE: String = "| \$p | \$tup"

private const val IZIP_TEMPLATE_1: String = "izip(@closure(\$p, b) -> (\$(\$tup) *, b) \$(, \$tail) *)"

private const val IZIP_TEMPLATE_2: String = "stdIter.IntoIterator.intoIter(\$first)"

private const val IZIP_TEMPLATE_3: String = "stdIter.Iterator.zip(stdIter.IntoIterator.intoIter(\$first), \$second,)"

private const val IZIP_TEMPLATE_4: String = "{ val iter = stdIter.IntoIterator.intoIter(\$first); \$(val iter = stdIter.Iterator.zip(iter, \$rest);) * stdIter.Iterator.map(iter, izip(@closure a -> (a) \$(, \$rest) *)) }"

private const val CHAIN_TEMPLATE: String = "stdIter.empty()"

private const val CHAIN_TEMPLATE_1: String = "{ val iter = stdIter.IntoIterator.intoIter(\$first); \$(val iter = stdIter.Iterator.chain(iter, stdIter.IntoIterator.intoIter(\$rest));) * iter }"

/**
 * Create an iterator over the “cartesian product” of iterators.
 *
 * Iterator element type is like `(A, B, ..., E)` if formed
 * from iterators `(I, J, ..., M)` with element types `I.Item = A`, `J.Item = B`, etc.
 *
 * ```kotlin
 * import free.*
 * import structs.*
 *
 * // Iterate over the coordinates of a 4 x 4 x 4 grid
 * // from (0, 0, 0), (0, 0, 1), .., (0, 1, 0), (0, 1, 1), .. etc until (3, 3, 3)
 * for ((i, j, k) in iproduct(0 until 4, 0 until 4, 0 until 4)) {
 *     // ..
 * }
 * ```
 */

public fun iproduct(i: String = "", j: String = "", k: String = "", clause: String = ""): String =
    when {
        clause == "@flatten" && i.isNotEmpty() && j.isNotEmpty() && k.isNotEmpty() -> arrayOf("\$i" to i, "\$j" to j, "\$k" to k).fold(IPRODUCT_TEMPLATE_1) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        clause == "@flatten" && i.isNotEmpty() -> IPRODUCT_TEMPLATE.replace("\$i", i)
        i.isNotEmpty() && j.isNotEmpty() && k.isNotEmpty() -> arrayOf("\$i" to i, "\$j" to j, "\$k" to k).fold(IPRODUCT_TEMPLATE_5) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        i.isNotEmpty() && j.isNotEmpty() -> arrayOf("\$i" to i, "\$j" to j).fold(IPRODUCT_TEMPLATE_4) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        i.isNotEmpty() -> IPRODUCT_TEMPLATE_3.replace("\$i", i)
        else -> IPRODUCT_TEMPLATE_2
    }

/**
 * Create an iterator running multiple iterators in lockstep.
 *
 * The `izip` iterator yields elements until any subiterator
 * returns `None`.
 *
 * This is a version of the standard .zip() that's supporting more than
 * two iterators. The iterator element type is a tuple with one element
 * from each of the input iterators. Just like .zip(), the iteration stops
 * when the shortest of the inputs reaches its end.
 *
 * **Note:** The result of this macro is in the general case an iterator
 * composed of repeated `.zip()` and a `.map()`; it has an anonymous type.
 * The special cases of one and two arguments produce the equivalent of
 * `$ a.intoIter()` and `$ a.intoIter().zip($ b)` respectively.
 *
 * Prefer this macro `izip()` over [multizip] for the performance benefits
 * of using the standard library `.zip()`.
 *
 * ```kotlin
 * import free.*
 * import structs.*
 *
 * // iterate over three sequences side-by-side
 * val results = mutableListOf(0, 0, 0, 0)
 * val inputs = listOf(3, 7, 9, 6)
 * for ((r, index, input) in izip(results, 0 until 10, inputs)) {
 *     r = index * 10 + input
 * }
 * check(results == listOf(0 + 3, 10 + 7, 29, 36))
 * ```
 */

public fun izip(p: String = "", tup: String = "", iter: String = "", tail: String = "", first: String = "", second: String = "", rest: String = "", clause: String = ""): String =
    when {
        clause == "@closure = >" && p.isNotEmpty() && tup.isNotEmpty() && iter.isNotEmpty() && tail.isNotEmpty() -> arrayOf("\$p" to p, "\$tup" to tup, "\$tail" to tail).fold(IZIP_TEMPLATE_1) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        clause == "@closure = >" && p.isNotEmpty() && tup.isNotEmpty() -> arrayOf("\$p" to p, "\$tup" to tup).fold(IZIP_TEMPLATE) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        first.isNotEmpty() && second.isNotEmpty() -> arrayOf("\$first" to first, "\$second" to second).fold(IZIP_TEMPLATE_3) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        first.isNotEmpty() && rest.isNotEmpty() -> arrayOf("\$first" to first, "\$rest" to rest).fold(IZIP_TEMPLATE_4) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        first.isNotEmpty() -> IZIP_TEMPLATE_2.replace("\$first", first)
        else -> ""
    }

/**
 * [Chain][chain] zero or more iterators together into one sequence.
 *
 * The comma-separated arguments must implement [IntoIterator].
 * The final argument may be followed by a trailing comma.
 *
 * [chain]: Iterator.chain
 *
 * # Examples
 *
 * Empty invocations of `chain` expand to an invocation of [std.iter.empty]:
 * ```kotlin
 * import free.*
 * import io.github.kotlinmania.rustlang.std.iter.Empty
 * import itertools.chain
 * import structs.*
 *
 * run<Empty<Unit>> { chain() }
 * run<Empty<Byte>> { chain() }
 * ```
 *
 * Invocations of `chain` with one argument expand to [`arg.intoIter`](IntoIterator):
 * ```kotlin
 * import free.*
 * import itertools.chain
 * import structs.*
 *
 * run<IntoIter> { chain(2 until 6) }
 * // trailing comma optional!
 * run<IntoIter> { chain(listOf(2, 3, 4)) }
 * ```
 *
 * Invocations of `chain` with multiple arguments [`intoIter`](IntoIterator) each
 * argument, and then [chain] them together:
 * ```kotlin
 * import free.*
 * import io.github.kotlinmania.rustlang.std.iter.*
 * import itertools.chain
 * import structs.*
 *
 * // e.g., this:
 * val withMacro = chain(listOf(0), List(2) { 1 }, listOf(2, 3, 5))
 * // ...is equivalent to this:
 * val withMethod = listOf(0).chain(List(2) { 1 }).chain(listOf(2, 3, 5))
 * assertEqual(withMacro, withMethod)
 * ```
 */

public fun chain(first: String = "", rest: String = ""): String =
    when {
        first.isNotEmpty() && rest.isNotEmpty() -> arrayOf("\$first" to first, "\$rest" to rest).fold(CHAIN_TEMPLATE_1) { acc0, (k0, v0) -> acc0.replace(k0, v0) }
        else -> CHAIN_TEMPLATE
    }
