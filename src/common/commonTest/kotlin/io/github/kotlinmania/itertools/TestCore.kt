// port-lint: tests tests/test_core.rs
package io.github.kotlinmania.itertools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TestCore {
    @Test
    fun get1Max() {
        val it = (0 until 5).iterator().get(1)
        assertEquals(1, it)
    }

    @Test
    fun getOutOfBounds() {
        val it = (0 until 5).iterator().get(10)
        assertNull(it)
    }

    @Test
    fun product0() {
        val prod = emptyList<List<Int>>().multiCartesianProduct()
        assertEquals(listOf(emptyList()), prod.asSequence().toList())
    }

    @Test
    fun iproduct1() {
        val s = listOf('α', 'β')
        val prod = listOf(s).multiCartesianProduct()
        assertEquals(listOf('α'), prod.next())
        assertEquals(listOf('β'), prod.next())
        assertFalse(prod.hasNext())
    }

    @Test
    fun product2() {
        val s = listOf('α', 'β')
        val prod = iproduct(s, listOf(0, 1))
        assertEquals(Pair('α', 0), prod.next())
        assertEquals(Pair('α', 1), prod.next())
        assertEquals(Pair('β', 0), prod.next())
        assertEquals(Pair('β', 1), prod.next())
        assertFalse(prod.hasNext())
    }

    @Test
    fun productTemporary() {
        val prod = listOf(0, 1, 2).cartesianProduct(listOf(0, 1, 2))
        var count = 0
        while (prod.hasNext()) {
            prod.next()
            count++
        }
        assertEquals(9, count)
    }

    @Test
    fun izipMacro() {
        val zip = izip(2 until 3, 2 until 3)
        assertEquals(Pair(2, 2), zip.next())
        assertFalse(zip.hasNext())

        val zip3 = izip(0 until 3, 0 until 2, 0 until 2)
        for (i in 0 until 2) {
            assertEquals(Triple(i, i, i), zip3.next())
        }
        assertFalse(zip3.hasNext())
    }

    @Test
    fun multizip3() {
        val zip = multizip(0 until 3, 0 until 2, 0 until 2)
        for (i in 0 until 2) {
            assertEquals(Triple(i, i, i), zip.next())
        }
        assertFalse(zip.hasNext())
    }

    @Test
    fun chainMacro() {
        val chain1 = chain(2 until 3, emptyList())
        assertEquals(2, chain1.next())
        assertFalse(chain1.hasNext())

        val chain2 = chain(0 until 2, 2 until 3, 3 until 5)
        for (i in 0 until 5) {
            assertEquals(i, chain2.next())
        }
        assertFalse(chain2.hasNext())
    }

    @Test
    fun testInterleave() {
        val xs = emptyList<UByte>()
        val ys = listOf(7u.toUByte(), 9u.toUByte(), 8u.toUByte(), 10u.toUByte())
        val zs = listOf(2u.toUByte(), 77u.toUByte())
        val it1 = interleave(xs, ys)
        assertEqual(it1, ys)

        val rs = listOf(7u.toUByte(), 2u.toUByte(), 9u.toUByte(), 77u.toUByte(), 8u.toUByte(), 10u.toUByte())
        val it2 = interleave(ys, zs)
        assertEqual(it2, rs)
    }

    @Test
    fun testIntersperse() {
        val xs = listOf(1u.toUByte(), 2u.toUByte(), 3u.toUByte())
        val ys = listOf(1u.toUByte(), 0u.toUByte(), 2u.toUByte(), 0u.toUByte(), 3u.toUByte())
        val it = intersperse(xs, 0u.toUByte())
        assertEqual(it, ys)
    }

    @Test
    fun testIntersperseWith() {
        val xs = listOf(1u.toUByte(), 2u.toUByte(), 3u.toUByte())
        val ys = listOf(1u.toUByte(), 10u.toUByte(), 2u.toUByte(), 10u.toUByte(), 3u.toUByte())
        val it = intersperseWith(xs) { 10u.toUByte() }
        assertEqual(it, ys)
    }

    @Test
    fun dropping() {
        val xs = listOf(1, 2, 3)
        val it1 = xs.iterator().dropping(2)
        assertEquals(3, it1.next())
        assertFalse(it1.hasNext())

        val it2 = xs.iterator().dropping(5)
        assertFalse(it2.hasNext())
    }

    @Test
    fun batching() {
        val xs = listOf(0, 1, 2, 1, 3)
        val ys = listOf(Pair(0, 1), Pair(2, 1))

        val pit =
            xs.iterator().batching {
                if (it.hasNext()) {
                    val x = it.next()
                    if (it.hasNext()) {
                        Pair(x, it.next())
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        assertEqual(pit, ys)
    }

    @Test
    fun testPutBack() {
        val xs = listOf(0, 1, 1, 1, 2, 1, 3, 3)
        val pb = putBack(xs.iterator())
        pb.next()
        pb.putBack(1)
        pb.putBack(0)
        assertEqual(pb, xs)
    }

    @Test
    fun merge() {
        val evens = (0 until 10 step 2).toList()
        val odds = (1 until 10 step 2).toList()
        assertEqual(evens.merge(odds), (0 until 10).toList())
    }

    @Test
    fun repeatn() {
        val s = "α"
        val it = repeatN(s, 3)
        assertEquals(s, it.next())
        assertEquals(s, it.next())
        assertEquals(s, it.next())
        assertFalse(it.hasNext())
    }

    @Test
    fun part() {
        val data1 = intArrayOf(7, 1, 1, 9, 1, 1, 3)
        val i1 = partition(data1) { it >= 3 }
        assertEquals(3, i1)
        assertEquals(listOf(7, 3, 9, 1, 1, 1, 1), data1.toList())

        val data2 = intArrayOf(7, 1, 1, 9, 1, 1, 3)
        val i2 = partition(data2) { it == 1 }
        assertEquals(4, i2)
        assertEquals(listOf(1, 1, 1, 1, 9, 7, 3), data2.toList())

        val data3 = intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
        val i3 = partition(data3) { it % 3 == 0 }
        assertEquals(3, i3)
        assertEquals(listOf(9, 6, 3, 4, 5, 2, 7, 8, 1), data3.toList())
    }

    @Test
    fun treeReduceTest() {
        for (i in 1..20) {
            val list = (0 until i).toList()
            val expected = list.reduce { x, y -> x + y }
            val actual = treeReduce(list) { x, y -> x + y }
            assertEquals(expected, actual)
        }
    }

    @Test
    fun exactlyOne() {
        assertEquals(2, (0 until 10).filter { it == 2 }.exactlyOne().getOrNull())
        assertTrue((0 until 10).filter { it in 2..3 }.exactlyOne().isErr())
        assertTrue((0 until 10).filter { it in 2..4 }.exactlyOne().isErr())
        assertTrue((0 until 10).filter { false }.exactlyOne().isErr())
    }

    @Test
    fun atMostOne() {
        assertEquals(2, (0 until 10).filter { it == 2 }.atMostOne().getOrNull())
        assertTrue((0 until 10).filter { it in 2..3 }.atMostOne().isErr())
        assertTrue((0 until 10).filter { it in 2..4 }.atMostOne().isErr())
        assertEquals(null, (0 until 10).filter { false }.atMostOne().getOrNull())
    }

    @Test
    fun sum1() {
        val v = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        assertNull(sum1Int(v.subList(0, 0)))
        assertEquals(1, sum1Int(v.subList(1, 2)))
        assertEquals(3, sum1Int(v.subList(1, 3)))
        assertEquals(55, sum1Int(v))
    }

    @Test
    fun product1() {
        val v = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        assertNull(product1Int(v.subList(0, 0)))
        assertEquals(0, product1Int(v.subList(0, 1)))
        assertEquals(2, product1Int(v.subList(1, 3)))
        assertEquals(24, product1Int(v.subList(1, 5)))
    }

    @Test
    fun getFullRangeInclusive() {
        assertFails {
            get(0 until 5, RangeInclusive(0, Int.MAX_VALUE))
        }
    }

    @Test
    fun izip2() {
        val zip1 = izip(0 until 3, 0 until 2)
        assertEquals(Pair(0, 0), zip1.next())
        assertEquals(Pair(1, 1), zip1.next())
        assertFalse(zip1.hasNext())
    }

    @Test
    fun izip3() {
        val zip = izip(0 until 3, 0 until 2, (0 until 2).map { it.toByte() })
        for (i in 0 until 2) {
            assertEquals(Triple(i, i, i.toByte()), zip.next())
        }
        assertFalse(zip.hasNext())
    }

    @Test
    fun chain2() {
        val c1 = chain(1 until 3, 3 until 5)
        assertEquals(listOf(1, 2, 3, 4), c1.asSequence().toList())
    }

    @Test
    fun writeTo() {
        val xs = listOf(7, 9, 8)
        val ys = MutableList(5) { 0 }
        val cnt = ys.setFrom(xs)
        assertEquals(xs.size, cnt)
        assertEquals(listOf(7, 9, 8, 0, 0), ys)

        val cnt1 = ys.setFrom(0 until 10)
        assertEquals(ys.size, cnt1)
        assertEquals(listOf(0, 1, 2, 3, 4), ys)
    }

    @Test
    fun treeReduce() {
        for (i in 0 until 100) {
            assertEquals(
                (0 until i).fold1 { x, y -> x + y },
                treeReduce(0 until i) { x, y -> x + y },
            )
        }
    }

    @Test
    fun nextArray() {
        val v = listOf(1, 2, 3, 4, 5)
        val iter = v.iterator()
        assertEquals(emptyList(), iter.nextArray(0))
        assertEquals(listOf(1, 2), iter.nextArray(2))
        assertEquals(listOf(3, 4), iter.nextArray(2))
        assertNull(iter.nextArray(2))
    }

    @Test
    fun collectArray() {
        assertEquals(listOf(1, 2), listOf(1, 2).iterator().collectArray(2))
        assertNull(listOf(1).iterator().collectArray(2))
        assertNull(listOf(1, 2, 3).iterator().collectArray(2))
    }
}
