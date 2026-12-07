package io.github.kotlinmania.itertools

import io.github.kotlinmania.itertools.adaptors.CoalesceResult
import io.github.kotlinmania.itertools.adaptors.Tuple12Combination
import io.github.kotlinmania.itertools.adaptors.Tuple2Combination
import io.github.kotlinmania.itertools.adaptors.Tuple3Combination
import io.github.kotlinmania.itertools.adaptors.Tuple4Combination
import io.github.kotlinmania.itertools.adaptors.cartesianProduct
import io.github.kotlinmania.itertools.adaptors.checkedBinomial
import io.github.kotlinmania.itertools.adaptors.coalesce
import io.github.kotlinmania.itertools.adaptors.filterMapOk
import io.github.kotlinmania.itertools.adaptors.filterOk
import io.github.kotlinmania.itertools.adaptors.mapOk
import io.github.kotlinmania.itertools.adaptors.multiCartesianProduct
import io.github.kotlinmania.itertools.adaptors.positions
import io.github.kotlinmania.itertools.adaptors.putBack
import io.github.kotlinmania.itertools.adaptors.takeWhileRef
import io.github.kotlinmania.itertools.adaptors.update
import io.github.kotlinmania.itertools.adaptors.whileSome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhaseBRegressionTest {
    @Test
    fun duplicatesAndUniqueDoubleEndedAndSizeHint() {
        val dup = duplicates(listOf(1, 2, 1, 3, 2, 4, 1))
        assertEquals(1, dup.nextBack())
        assertEquals(2, dup.next())
        assertFalse(dup.hasNext())
        assertNull(dup.nextBack())

        val uniq = unique(listOf(1, 2, 1, 3, 2, 4))
        assertEquals(SizeHint(1, 6), uniq.sizeHint())
        assertEquals(4, uniq.nextBack())
        assertEquals(1, uniq.next())
        assertEquals(2, uniq.nextBack())
        assertEquals(3, uniq.next())
        assertFalse(uniq.hasNext())
        assertNull(uniq.nextBack())

        val uniqForCount = unique(listOf(10, 20, 10, 30))
        assertTrue(uniqForCount.hasNext())
        assertEquals(3, uniqForCount.count())
        assertFalse(uniqForCount.hasNext())
        assertEquals(0, uniqForCount.count())
    }

    @Test
    fun processResultsNullableOkAndDoubleEnded() {
        val nullableOks: List<ItemResult<Int?, String>> =
            listOf(
                ItemResult.Ok(1),
                ItemResult.Ok(null),
                ItemResult.Ok(2),
            )
        val res = processResults(nullableOks) { iter -> iter.asSequence().toList() }
        assertEquals(ItemResult.Ok(listOf(1, null, 2)), res)

        val errHolder = ErrorHolder<String>()
        val pr =
            ProcessResults(
                listOf<ItemResult<Int, String>>(
                    ItemResult.Ok(1),
                    ItemResult.Ok(2),
                    ItemResult.Ok(3),
                ).iterator(),
                errHolder,
            )
        assertEquals(3, pr.nextBack())
        assertEquals(1, pr.next())
        assertEquals(2, pr.nextBack())
        assertNull(pr.nextBack())
        assertFalse(errHolder.hasError)
    }

    @Test
    fun adaptorsDoubleEndedInterleaved() {
        val mapped = mapOk(listOf<ItemResult<Int, String>>(ItemResult.Ok(1), ItemResult.Err("e"), ItemResult.Ok(3))) { it * 10 }
        assertEquals(ItemResult.Ok(30), mapped.nextBack())
        assertEquals(ItemResult.Ok(10), mapped.next())
        assertEquals(ItemResult.Err("e"), mapped.nextBack())
        assertNull(mapped.nextBack())

        val fok = filterOk(listOf<ItemResult<Int, String>>(ItemResult.Ok(1), ItemResult.Ok(2), ItemResult.Err("x"), ItemResult.Ok(3))) { it % 2 == 1 }
        assertEquals(ItemResult.Ok(3), fok.nextBack())
        assertEquals(ItemResult.Ok(1), fok.next())
        assertEquals(ItemResult.Err("x"), fok.nextBack())
        assertNull(fok.nextBack())

        val fmok = filterMapOk(listOf<ItemResult<Int, String>>(ItemResult.Ok(1), ItemResult.Ok(2), ItemResult.Ok(4))) { if (it % 2 == 0) it * 2 else null }
        assertEquals(ItemResult.Ok(8), fmok.nextBack())
        assertEquals(ItemResult.Ok(4), fmok.next())
        assertNull(fmok.nextBack())

        val pos = positions(listOf(10, 21, 30, 41, 50)) { it % 2 == 1 }
        assertEquals(3, pos.nextBack())
        assertEquals(1, pos.next())
        assertNull(pos.nextBack())

        val seen = mutableListOf<Int>()
        val upd = update(listOf(1, 2, 3)) { seen.add(it) }
        assertEquals(3, upd.nextBack())
        assertEquals(1, upd.next())
        assertEquals(2, upd.nextBack())
        assertNull(upd.nextBack())
        assertEquals(listOf(3, 1, 2), seen)
    }

    @Test
    fun flattenOkAndPadTailAndZip2DoubleEnded() {
        val fl =
            listOf<ItemResult<Iterable<Int>, String>>(
                ItemResult.Ok(listOf(1, 2)),
                ItemResult.Err("mid"),
                ItemResult.Ok(listOf(3, 4)),
            ).flattenOk()
        assertEquals(ItemResult.Ok(1), fl.next())
        assertEquals(ItemResult.Ok(4), fl.nextBack())
        assertEquals(ItemResult.Ok(2), fl.next())
        assertEquals(ItemResult.Ok(3), fl.nextBack())
        assertEquals(ItemResult.Err("mid"), fl.nextBack())
        assertNull(fl.nextBack())

        val flFold = listOf<ItemResult<Iterable<Int>, String>>(ItemResult.Ok(listOf(1, 2, 3))).flattenOk()
        assertTrue(flFold.hasNext())
        val sum = flFold.fold(0) { acc, item -> acc + (item as ItemResult.Ok).value }
        assertEquals(6, sum)

        val padded = padUsing(listOf(10, 20), 4) { idx -> idx * 100 }
        assertEquals(300, padded.nextBack())
        assertEquals(10, padded.next())
        assertEquals(200, padded.nextBack())
        assertEquals(20, padded.next())
        assertFalse(padded.hasNext())
        assertNull(padded.nextBack())

        val z = Zip2(listOf(1, 2), listOf("a", "b"))
        assertTrue(z.hasNext())
        assertEquals(Pair(2, "b"), z.nextBack())
        assertEquals(Pair(1, "a"), z.nextBack())
        assertNull(z.nextBack())
    }

    @Test
    fun iterIndexLazyOnInfiniteSequence() {
        val infinite = generateSequence(0) { it + 1 }.iterator()
        val sliced = Range(3, 6).index(infinite)
        assertEquals(listOf(3, 4, 5), sliced.asSequence().toList())
    }

    @Test
    fun multiProductEmptyNullableAndLast() {
        val emptyOuter = multiCartesianProduct(emptyList<List<Int>>())
        assertEquals(SizeHint(1, 1), emptyOuter.sizeHint())
        assertEquals(listOf(emptyList()), emptyOuter.asSequence().toList())
        assertEquals(SizeHint(0, 0), emptyOuter.sizeHint())

        val emptyOuterCount = multiCartesianProduct(emptyList<List<Int>>())
        assertEquals(1, emptyOuterCount.count())
        assertFalse(emptyOuterCount.hasNext())

        val nullableProd = multiCartesianProduct(listOf(listOf(1, null), listOf(null, 2)))
        assertEquals(
            listOf(listOf(1, null), listOf(1, 2), listOf(null, null), listOf(null, 2)),
            nullableProd.asSequence().toList(),
        )

        val mp = multiCartesianProduct(listOf(listOf(1, 2), listOf(3, 4)))
        assertEquals(listOf(1, 3), mp.next())
        assertEquals(listOf(1, 4), mp.next())
        assertEquals(listOf(2, 4), mp.last())
        assertFalse(mp.hasNext())
        assertNull(mp.last())
    }

    @Test
    fun sizeHintsShrinkAccuratelyAcrossAdaptors() {
        val mp = multipeek(listOf(1, 2, 3, 4))
        assertEquals(SizeHint(4, 4), mp.sizeHint())
        assertEquals(1, mp.peek())
        assertEquals(SizeHint(4, 4), mp.sizeHint())
        assertEquals(1, mp.next())
        assertEquals(SizeHint(3, 3), mp.sizeHint())

        val pn = peekNth(listOf(1, 2, 3, 4))
        assertEquals(3, pn.peekNth(2))
        assertEquals(SizeHint(4, 4), pn.sizeHint())
        assertEquals(1, pn.next())
        assertEquals(SizeHint(3, 3), pn.sizeHint())

        val km = kmerge(listOf(listOf(1, 4), listOf(2, 3)))
        assertEquals(SizeHint(4, 4), km.sizeHint())
        assertEquals(1, km.next())
        assertEquals(SizeHint(3, 3), km.sizeHint())
        assertEquals(2, km.next())
        assertEquals(SizeHint(2, 2), km.sizeHint())

        val mj = mergeJoinBy(listOf(1, 3, 5), listOf(2, 3)) { a, b -> a.compareTo(b) }
        assertEquals(SizeHint(3, 5), mj.sizeHint())
        mj.next()
        assertEquals(SizeHint(2, 4), mj.sizeHint())
        mj.next()
        assertEquals(SizeHint(2, 3), mj.sizeHint())
        mj.next()
        assertEquals(SizeHint(1, 1), mj.sizeHint())

        val prod = cartesianProduct(listOf(1, 2), listOf("a", "b", "c"))
        assertEquals(SizeHint(6, 6), prod.sizeHint())
        assertEquals(Pair(1, "a"), prod.next())
        assertEquals(SizeHint(5, 5), prod.sizeHint())

        val ws = whileSome(listOf(1, 2, null, 3))
        assertTrue(ws.hasNext())
        assertEquals(1, ws.sizeHint().lower)
    }

    @Test
    fun tupleCombinationsOOfKSizeHintAndConsumingCount() {
        assertEquals(0, checkedBinomial(5, -1))
        assertEquals(0, checkedBinomial(-5, 2))
        assertNull(checkedBinomial(100, 12))

        val huge = Tuple12Combination((0 until 100).toList())
        assertEquals(SizeHint(Int.MAX_VALUE, null), huge.sizeHint())

        val t2 = Tuple2Combination(listOf(1, 2, 3, 4))
        assertEquals(SizeHint(6, 6), t2.sizeHint())
        assertEquals(Pair(1, 2), t2.next())
        assertEquals(SizeHint(5, 5), t2.sizeHint())
        assertEquals(5, t2.count())
        assertFalse(t2.hasNext())

        val t3 = Tuple3Combination(listOf(1, 2, 3, 4, 5))
        assertEquals(SizeHint(10, 10), t3.sizeHint())
        t3.next()
        assertEquals(SizeHint(9, 9), t3.sizeHint())
        assertEquals(9, t3.count())
        assertFalse(t3.hasNext())

        val t4 = Tuple4Combination(listOf(1, 2, 3, 4, 5, 6))
        assertEquals(SizeHint(15, 15), t4.sizeHint())
        t4.next()
        t4.next()
        assertEquals(SizeHint(13, 13), t4.sizeHint())
        assertEquals(13, t4.count())
        assertFalse(t4.hasNext())
    }

    @Test
    fun takeWhileRefPeekingPutBackRepeatNCoalesceAndItertoolsFixes() {
        val pbSrc = putBack(listOf(1, 2, 3, 4, 5))
        val tw = takeWhileRef(pbSrc) { it < 4 }
        assertEquals(listOf(1, 2, 3), tw.asSequence().toList())
        assertEquals(listOf(4, 5), pbSrc.asSequence().toList())

        val ptw = listOf(1, 2, 3, 4).peekable().peekingTakeWhile { it < 4 }
        assertTrue(ptw.hasNext())
        assertEquals(1, ptw.peekingNext { it == 1 })
        assertEquals(2, ptw.next())

        val pb = putBack(listOf(2, 3))
        pb.putBack(1)
        assertNull(pb.nth(-1))
        assertEquals(1, pb.next())
        pb.putBack(99)
        assertEquals(3, pb.last())
        assertFalse(pb.hasNext())

        val repNull = repeatN<Int?>(null, 3)
        assertEquals(listOf(null, null, null), repNull.asSequence().toList())
        val repNeg = repeatN("x", -4)
        assertEquals(0, repNeg.size)
        assertEquals(SizeHint(0, 0), repNeg.sizeHint())
        assertFalse(repNeg.hasNext())

        val coalNull =
            coalesce(listOf<Int?>(1, null, 2)) { a, b ->
                CoalesceResult.Separate(a, b)
            }
        assertEquals(listOf<Int?>(1, null, 2), coalNull.asSequence().toList())

        assertEquals(ItemResult.Ok(3), repeatN("a", 3).tryLen())
        assertEquals(
            listOf(3, 2),
            listOf(1, 2, 3).kLargestBy(2) { a, b -> if (a < b) Int.MIN_VALUE else a.compareTo(b) },
        )
        assertEquals(
            listOf(3, 2),
            listOf(1, 2, 3).kLargestRelaxedBy(2) { a, b -> if (a < b) Int.MIN_VALUE else a.compareTo(b) },
        )
        assertNull(listOf(1, 2).iterator().nextArray(-1))

        val nullTree = listOf<Int?>(null, 1, null).iterator().treeReduce { a, b -> (a ?: 0) + (b ?: 0) }
        assertEquals(1, nullTree)

        val nullMaxPos =
            listOf<Int?>(null, 1, null).iterator().positionMaxBy { a, b ->
                (a ?: Int.MIN_VALUE).compareTo(b ?: Int.MIN_VALUE)
            }
        assertEquals(1, nullMaxPos)

        val nullMinPos =
            listOf<Int?>(1, null, 2).iterator().positionMinBy { a, b ->
                (a ?: Int.MIN_VALUE).compareTo(b ?: Int.MIN_VALUE)
            }
        assertEquals(1, nullMinPos)

        val lazyProd =
            generateSequence(0) { it + 1 }
                .iterator()
                .cartesianProduct(listOf("a", "b").iterator())
                .asSequence()
                .take(4)
                .toList()
        assertEquals(listOf(Pair(0, "a"), Pair(0, "b"), Pair(1, "a"), Pair(1, "b")), lazyProd)
    }
}
