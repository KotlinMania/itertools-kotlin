// port-lint: source ziptuple.rs
package io.github.kotlinmania.itertools.ziptuple

import io.github.kotlinmania.itertools.sizehint.min
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * See [multizip] for more information.
 */
public open class Zip<T>(
    public var t: T,
) {
    public open fun clone(): Zip<T> = Zip(t)

    public companion object
}

/**
 * An iterator that generalizes `.zip()` and allows running multiple iterators in lockstep.
 *
 * The iterator `Zip<(I, J, ..., M)>` is formed from a tuple of iterators (or values that
 * implement [IntoIterator]) and yields elements
 * until any of the subiterators yields `None`.
 *
 * The iterator element type is a tuple like like `(A, B, ..., E)` where `A` to `E` are the
 * element types of the subiterator.
 *
 * **Note:** The result of this function is a value of a named type (`Zip<(I, J,
 * ..)>`of each component iterator`I, J, ...`) if each component iterator is
 * nameable.
 *
 * Prefer [`izip`](izip) over `multizip` for the performance benefits of using the
 * standard library `.zip()`. Prefer `multizip` if a nameable type is needed.
 *
 * ```kotlin
 * import itertools.multizip
 *
 * // iterate over three sequences side-by-side
 * val results = mutableListOf(0, 0, 0, 0)
 * val inputs = listOf(3, 7, 9, 6)
 * for ((r, index, input) in multizip(Triple(results, 0 until 10, inputs))) {
 *     r = index * 10 + input
 * }
 * check(results == listOf(0 + 3, 10 + 7, 29, 36))
 * ```
 */
public fun <Item, T, U> multizip(t: U): Zip<T> = Zip.from(t)

public fun <A> fromZipIntoIter(t: A): Zip<IntoIter> {
    val A = t
    return Zip(t = A.intoIter())
}

public fun <Item, A> Zip<A>.next(): Item? where A : Iterator<Item> {
    val A = this.t
    val a =
        when (val matchVal = A.next()) {
            null -> { return null }
            else -> {
                val elt = matchVal
                elt
            }
        }
    return a
}

public fun <Item, A> Zip<A>.sizeHint(): Pair<Int, Int?> where A : Iterator<Item> {
    val sh = Pair(Int.MAX_VALUE, null)
    val A = this.t
    val sh1 = min(A.sizeHint(), sh)
    return sh1
}

public fun <Item, A> Zip<A>.nextBack(): Item? where A : Iterator<Item> {
    val A = this.t
    val size = (intArrayOf(A.len()).iter()).minOrNull()!!
    if (A.len() != size) {
        for (unused in 0 until A.len() - size) {
            A.nextBack()
        }
    }
    return run {
        val matchVal = A.nextBack()
        when {
            matchVal.first != null && matchVal.first == A -> A
            else -> null
        }
    }
}

public fun <A, B> fromZipIntoIterIntoIter(t: Pair<A, B>): Zip<Pair<IntoIter, IntoIter>> {
    val (A, B) = t
    return Zip(t = Pair(A.intoIter(), B.intoIter()))
}

@kotlin.jvm.JvmName("ZipNextOverload2") public fun <ItemA, ItemB, A, B> Zip<Pair<A, B>>.next(): Pair<ItemA, ItemB>? {
    var (A, B) = this.t
    val a =
        when (val matchVal = if (A.hasNext()) A.next() else null) {
            null -> { return null }
            else -> {
                val elt = matchVal
                elt
            }
        }
    val b =
        when (val matchVal1 = if (B.hasNext()) B.next() else null) {
            null -> { return null }
            else -> {
                val elt1 = matchVal1
                elt1
            }
        }
    return Pair(a, b)
}

@kotlin.jvm.JvmName("ZipSizeHintOverload2") public fun <ItemA, ItemB, A, B> Zip<Pair<A, B>>.sizeHint(): Pair<Int, Int?> {
    val sh = Pair(Int.MAX_VALUE, null)
    val (A, B) = this.t
    val sh1 = min(Pair(0, null), sh)
    val sh2 = min(Pair(0, null), sh1)
    return sh2
}

@kotlin.jvm.JvmName("ZipNextBackOverload2") public fun <ItemA, ItemB, A, B> Zip<Pair<A, B>>.nextBack(): ItemA? {
    var (A, B) = this.t
    val size = (intArrayOf(A.len(), B.len()).iter()).minOrNull()!!
    if (A.len() != size) {
        for (unused in 0 until A.len() - size) {
            A.nextBack()
        }
    }
    if (B.len() != size) {
        for (unused1 in 0 until B.len() - size) {
            B.nextBack()
        }
    }
    return run {
        val matchVal = Pair(A.nextBack(), B.nextBack())
        when {
            matchVal.first != null && matchVal.first == A && matchVal.second != null && matchVal.second == B -> Pair(A, B)
            else -> null
        }
    }
}

public fun <A, B, C> fromZipIntoIterIntoIterIntoIter(t: Triple<A, B, C>): Zip<Triple<IntoIter, IntoIter, IntoIter>> {
    val (A, B, C) = t
    return Zip(t = Triple(A.intoIter(), B.intoIter(), C.intoIter()))
}

@kotlin.jvm.JvmName("ZipNextOverload3") public fun <ItemA, ItemB, ItemC, A, B, C> Zip<Triple<A, B, C>>.next(): Triple<ItemA, ItemB, ItemC>? {
    var (A, B, C) = this.t
    val a =
        when (val matchVal = if (A.hasNext()) A.next() else null) {
            null -> { return null }
            else -> {
                val elt = matchVal
                elt
            }
        }
    val b =
        when (val matchVal1 = if (B.hasNext()) B.next() else null) {
            null -> { return null }
            else -> {
                val elt1 = matchVal1
                elt1
            }
        }
    val c =
        when (val matchVal2 = if (C.hasNext()) C.next() else null) {
            null -> { return null }
            else -> {
                val elt2 = matchVal2
                elt2
            }
        }
    return Triple(a, b, c)
}

@kotlin.jvm.JvmName("ZipSizeHintOverload3") public fun <ItemA, ItemB, ItemC, A, B, C> Zip<Triple<A, B, C>>.sizeHint(): Pair<Int, Int?> {
    val sh = Pair(Int.MAX_VALUE, null)
    val (A, B, C) = this.t
    val sh1 = min(Pair(0, null), sh)
    val sh2 = min(Pair(0, null), sh1)
    val sh3 = min(Pair(0, null), sh2)
    return sh3
}

@kotlin.jvm.JvmName("ZipNextBackOverload3") public fun <ItemA, ItemB, ItemC, A, B, C> Zip<Triple<A, B, C>>.nextBack(): ItemA? {
    var (A, B, C) = this.t
    val size = (intArrayOf(A.len(), B.len(), C.len()).iter()).minOrNull()!!
    if (A.len() != size) {
        for (unused in 0 until A.len() - size) {
            A.nextBack()
        }
    }
    if (B.len() != size) {
        for (unused1 in 0 until B.len() - size) {
            B.nextBack()
        }
    }
    if (C.len() != size) {
        for (unused2 in 0 until C.len() - size) {
            C.nextBack()
        }
    }
    return run {
        val matchVal = Triple(A.nextBack(), B.nextBack(), C.nextBack())
        when {
            matchVal.first != null && matchVal.first == A && matchVal.second != null && matchVal.second == B && matchVal.third != null && matchVal.third == C -> Triple(A, B, C)
            else -> null
        }
    }
}

public fun <A, B, C, D> fromZipIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter()))
}

@kotlin.jvm.JvmName("ZipNextOverload4") public fun <ItemA, ItemB, ItemC, ItemD, A, B, C, D> Zip<List<Any?>>.next(): List<Any?>? {
    val tupleVal = this.t
    var a = tupleVal[0]
    var b = tupleVal[1]
    var c = tupleVal[2]
    var d = tupleVal[3]
    val a1 =
        when (val matchVal = a.next()) {
            null -> { return null }
            else -> {
                val elt = matchVal
                elt
            }
        }
    val b1 =
        when (val matchVal1 = b.next()) {
            null -> { return null }
            else -> {
                val elt1 = matchVal1
                elt1
            }
        }
    val c1 =
        when (val matchVal2 = c.next()) {
            null -> { return null }
            else -> {
                val elt2 = matchVal2
                elt2
            }
        }
    val d1 =
        when (val matchVal3 = d.next()) {
            null -> { return null }
            else -> {
                val elt3 = matchVal3
                elt3
            }
        }
    return listOf(a1, b1, c1, d1)
}

@kotlin.jvm.JvmName("ZipSizeHintOverload4") public fun <ItemA, ItemB, ItemC, ItemD, A, B, C, D> Zip<List<Any?>>.sizeHint(): Pair<Int, Int?> {
    val sh = Pair(Int.MAX_VALUE, null)
    val tupleVal = this.t
    val a = tupleVal[0]
    val b = tupleVal[1]
    val c = tupleVal[2]
    val d = tupleVal[3]
    val sh1 = min(a.sizeHint(), sh)
    val sh2 = min(b.sizeHint(), sh1)
    val sh3 = min(c.sizeHint(), sh2)
    val sh4 = min(d.sizeHint(), sh3)
    return sh4
}

@kotlin.jvm.JvmName("ZipNextBackOverload4") public fun <ItemA, ItemB, ItemC, ItemD, A, B, C, D> Zip<List<Any?>>.nextBack(): ItemA? {
    val tupleVal = this.t
    var a = tupleVal[0]
    var b = tupleVal[1]
    var c = tupleVal[2]
    var d = tupleVal[3]
    val size = (intArrayOf(a.len(), b.len(), c.len(), d.len()).iter()).minOrNull()!!
    if (a.len() != size) {
        for (unused in 0 until a.len() - size) {
            a.nextBack()
        }
    }
    if (b.len() != size) {
        for (unused1 in 0 until b.len() - size) {
            b.nextBack()
        }
    }
    if (c.len() != size) {
        for (unused2 in 0 until c.len() - size) {
            c.nextBack()
        }
    }
    if (d.len() != size) {
        for (unused3 in 0 until d.len() - size) {
            d.nextBack()
        }
    }
    return run {
        val matchVal = listOf(a.nextBack(), b.nextBack(), c.nextBack(), d.nextBack())
        when {
            matchVal[0] != null && matchVal[0] == A && matchVal[1] != null && matchVal[1] == B && matchVal[2] != null && matchVal[2] == C && matchVal[3] != null && matchVal[3] == D -> listOf(a, b, c, d)
            else -> null
        }
    }
}

public fun <A, B, C, D, E> fromZipIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter()))
}

public fun <A, B, C, D, E, F> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter()))
}

public fun <A, B, C, D, E, F, G> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    @Suppress("UNCHECKED_CAST")
    val g = t[6] as G
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter(), g.intoIter()))
}

public fun <A, B, C, D, E, F, G, H> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    @Suppress("UNCHECKED_CAST")
    val g = t[6] as G
    @Suppress("UNCHECKED_CAST")
    val h = t[7] as H
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter(), g.intoIter(), h.intoIter()))
}

public fun <A, B, C, D, E, F, G, H, I> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    @Suppress("UNCHECKED_CAST")
    val g = t[6] as G
    @Suppress("UNCHECKED_CAST")
    val h = t[7] as H
    @Suppress("UNCHECKED_CAST")
    val i = t[8] as I
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter(), g.intoIter(), h.intoIter(), i.intoIter()))
}

public fun <A, B, C, D, E, F, G, H, I, J> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    @Suppress("UNCHECKED_CAST")
    val g = t[6] as G
    @Suppress("UNCHECKED_CAST")
    val h = t[7] as H
    @Suppress("UNCHECKED_CAST")
    val i = t[8] as I
    @Suppress("UNCHECKED_CAST")
    val j = t[9] as J
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter(), g.intoIter(), h.intoIter(), i.intoIter(), j.intoIter()))
}

public fun <A, B, C, D, E, F, G, H, I, J, K> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    @Suppress("UNCHECKED_CAST")
    val g = t[6] as G
    @Suppress("UNCHECKED_CAST")
    val h = t[7] as H
    @Suppress("UNCHECKED_CAST")
    val i = t[8] as I
    @Suppress("UNCHECKED_CAST")
    val j = t[9] as J
    @Suppress("UNCHECKED_CAST")
    val k = t[10] as K
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter(), g.intoIter(), h.intoIter(), i.intoIter(), j.intoIter(), k.intoIter()))
}

public fun <A, B, C, D, E, F, G, H, I, J, K, L> fromZipIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIterIntoIter(t: List<Any?>): Zip<List<Any?>> {
    @Suppress("UNCHECKED_CAST")
    val a = t[0] as A
    @Suppress("UNCHECKED_CAST")
    val b = t[1] as B
    @Suppress("UNCHECKED_CAST")
    val c = t[2] as C
    @Suppress("UNCHECKED_CAST")
    val d = t[3] as D
    @Suppress("UNCHECKED_CAST")
    val e = t[4] as E
    @Suppress("UNCHECKED_CAST")
    val f = t[5] as F
    @Suppress("UNCHECKED_CAST")
    val g = t[6] as G
    @Suppress("UNCHECKED_CAST")
    val h = t[7] as H
    @Suppress("UNCHECKED_CAST")
    val i = t[8] as I
    @Suppress("UNCHECKED_CAST")
    val j = t[9] as J
    @Suppress("UNCHECKED_CAST")
    val k = t[10] as K
    @Suppress("UNCHECKED_CAST")
    val l = t[11] as L
    return Zip(t = listOf(a.intoIter(), b.intoIter(), c.intoIter(), d.intoIter(), e.intoIter(), f.intoIter(), g.intoIter(), h.intoIter(), i.intoIter(), j.intoIter(), k.intoIter(), l.intoIter()))
}
