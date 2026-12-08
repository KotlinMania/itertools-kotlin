// port-lint: source unziptuple.rs
package io.github.kotlinmania.itertools.unziptuple

import io.github.kotlinmania.rustlang.core.iter.traits.collect.Extend

/**
 * Converts an iterator of tuples into a tuple of containers.
 *
 * `multiunzip()` consumes an entire iterator of n-ary tuples, producing `n` collections, one for each
 * column.
 *
 * This function is, in some sense, the opposite of [multizip].
 *
 * ```kotlin
 * import itertools.multiunzip
 *
 * val inputs = Vec.from(listOf(Triple(1, 2, 3), Triple(4, 5, 6), Triple(7, 8, 9)))
 * val (a: Vec, b: Vec, c: Vec) = multiunzip(inputs)
 * check(a == Vec.from(listOf(1, 4, 7)))
 * check(b == Vec.from(listOf(2, 5, 8)))
 * check(c == Vec.from(listOf(3, 6, 9)))
 * ```
 */
public fun <FromI, I> multiunzip(i: I): FromI = i.iterator().multiunzip()

/**
 * An iterator that can be unzipped into multiple collections.
 *
 * See [`multiunzip`](Itertools.multiunzip) for more information.
 */
public interface MultiUnzip<FromI> {
    /**
     * Unzip this iterator into multiple collections.
     */
    public fun multiunzip(): FromI
}

public fun <IT : Iterator<Unit>> IT.multiunzip() {
    val res = Unit
    this.fold(Unit, { _, _ ->})
    res
}

public fun <IT : Iterator<A>, A, FromA : Extend<A>> IT.multiunzip(defaultFromAFn: () -> FromA): FromA {
    val res = defaultFromAFn()
    val FromA = res
    this.fold(Unit, { _, a ->
        FromA.extend(listOf(a))
    })
    return res
}

public fun <IT : Iterator<Pair<A, B>>, A, FromA : Extend<A>, B, FromB : Extend<B>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB): Pair<FromA, FromB> {
    val res = Pair(defaultFromAFn(), defaultFromBFn())
    val (FromA, FromB) = res
    this.fold(Unit, { _, (a, b) ->
        FromA.extend(listOf(a))
        FromB.extend(listOf(b))
    })
    return res
}

public fun <IT : Iterator<Triple<A, B, C>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC): Triple<FromA, FromB, FromC> {
    val res = Triple(defaultFromAFn(), defaultFromBFn(), defaultFromCFn())
    val (FromA, FromB, FromC) = res
    this.fold(Unit, { _, (a, b, c) ->
        FromA.extend(listOf(a))
        FromB.extend(listOf(b))
        FromC.extend(listOf(c))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    this.fold(Unit, { _, (a, b, c, d) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    this.fold(Unit, { _, (a, b, c, d, e) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    this.fold(Unit, { _, (a, b, c, d, e, f) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>, G, FromG : Extend<G>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF, defaultFromGFn: () -> FromG): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn(), defaultFromGFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    val fromG = res[6]
    this.fold(Unit, { _, (a, b, c, d, e, f, g) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
        fromG.extend(listOf(g))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>, G, FromG : Extend<G>, H, FromH : Extend<H>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF, defaultFromGFn: () -> FromG, defaultFromHFn: () -> FromH): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn(), defaultFromGFn(), defaultFromHFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    val fromG = res[6]
    val fromH = res[7]
    this.fold(Unit, { _, (a, b, c, d, e, f, g, h) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
        fromG.extend(listOf(g))
        fromH.extend(listOf(h))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>, G, FromG : Extend<G>, H, FromH : Extend<H>, I, FromI : Extend<I>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF, defaultFromGFn: () -> FromG, defaultFromHFn: () -> FromH, defaultFromIFn: () -> FromI): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn(), defaultFromGFn(), defaultFromHFn(), defaultFromIFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    val fromG = res[6]
    val fromH = res[7]
    val fromI = res[8]
    this.fold(Unit, { _, (a, b, c, d, e, f, g, h, i) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
        fromG.extend(listOf(g))
        fromH.extend(listOf(h))
        fromI.extend(listOf(i))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>, G, FromG : Extend<G>, H, FromH : Extend<H>, I, FromI : Extend<I>, J, FromJ : Extend<J>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF, defaultFromGFn: () -> FromG, defaultFromHFn: () -> FromH, defaultFromIFn: () -> FromI, defaultFromJFn: () -> FromJ): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn(), defaultFromGFn(), defaultFromHFn(), defaultFromIFn(), defaultFromJFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    val fromG = res[6]
    val fromH = res[7]
    val fromI = res[8]
    val fromJ = res[9]
    this.fold(Unit, { _, (a, b, c, d, e, f, g, h, i, j) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
        fromG.extend(listOf(g))
        fromH.extend(listOf(h))
        fromI.extend(listOf(i))
        fromJ.extend(listOf(j))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>, G, FromG : Extend<G>, H, FromH : Extend<H>, I, FromI : Extend<I>, J, FromJ : Extend<J>, K, FromK : Extend<K>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF, defaultFromGFn: () -> FromG, defaultFromHFn: () -> FromH, defaultFromIFn: () -> FromI, defaultFromJFn: () -> FromJ, defaultFromKFn: () -> FromK): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn(), defaultFromGFn(), defaultFromHFn(), defaultFromIFn(), defaultFromJFn(), defaultFromKFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    val fromG = res[6]
    val fromH = res[7]
    val fromI = res[8]
    val fromJ = res[9]
    val fromK = res[10]
    this.fold(Unit, { _, (a, b, c, d, e, f, g, h, i, j, k) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
        fromG.extend(listOf(g))
        fromH.extend(listOf(h))
        fromI.extend(listOf(i))
        fromJ.extend(listOf(j))
        fromK.extend(listOf(k))
    })
    return res
}

public fun <IT : Iterator<List<Any?>>, A, FromA : Extend<A>, B, FromB : Extend<B>, C, FromC : Extend<C>, D, FromD : Extend<D>, E, FromE : Extend<E>, F, FromF : Extend<F>, G, FromG : Extend<G>, H, FromH : Extend<H>, I, FromI : Extend<I>, J, FromJ : Extend<J>, K, FromK : Extend<K>, L, FromL : Extend<L>> IT.multiunzip(defaultFromAFn: () -> FromA, defaultFromBFn: () -> FromB, defaultFromCFn: () -> FromC, defaultFromDFn: () -> FromD, defaultFromEFn: () -> FromE, defaultFromFFn: () -> FromF, defaultFromGFn: () -> FromG, defaultFromHFn: () -> FromH, defaultFromIFn: () -> FromI, defaultFromJFn: () -> FromJ, defaultFromKFn: () -> FromK, defaultFromLFn: () -> FromL): List<Any?> {
    val res = listOf(defaultFromAFn(), defaultFromBFn(), defaultFromCFn(), defaultFromDFn(), defaultFromEFn(), defaultFromFFn(), defaultFromGFn(), defaultFromHFn(), defaultFromIFn(), defaultFromJFn(), defaultFromKFn(), defaultFromLFn())
    val fromA = res[0]
    val fromB = res[1]
    val fromC = res[2]
    val fromD = res[3]
    val fromE = res[4]
    val fromF = res[5]
    val fromG = res[6]
    val fromH = res[7]
    val fromI = res[8]
    val fromJ = res[9]
    val fromK = res[10]
    val fromL = res[11]
    this.fold(Unit, { _, (a, b, c, d, e, f, g, h, i, j, k, l) ->
        fromA.extend(listOf(a))
        fromB.extend(listOf(b))
        fromC.extend(listOf(c))
        fromD.extend(listOf(d))
        fromE.extend(listOf(e))
        fromF.extend(listOf(f))
        fromG.extend(listOf(g))
        fromH.extend(listOf(h))
        fromI.extend(listOf(i))
        fromJ.extend(listOf(j))
        fromK.extend(listOf(k))
        fromL.extend(listOf(l))
    })
    return res
}
