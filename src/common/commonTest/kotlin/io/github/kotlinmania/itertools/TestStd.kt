// port-lint: tests tests/test_std.rs
package io.github.kotlinmania.itertools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TestStd {
    @Test
    fun product3() {
        val prod =
            (0 until 3)
                .toList()
                .cartesianProduct((0 until 2).toList())
                .asSequence()
                .toList()
                .cartesianProduct((0 until 2).toList())
        var count = 0
        while (prod.hasNext()) {
            prod.next()
            count++
        }
        assertEquals(12, count)
    }

    @Test
    fun interleaveShortest() {
        val v0 = listOf(0, 2, 4)
        val v1 = listOf(1, 3, 5, 7)
        val it1 = interleaveShortest(v0, v1).asSequence().toList()
        assertEquals(listOf(0, 1, 2, 3, 4, 5), it1)

        val v2 = listOf(0, 2, 4, 6, 8)
        val v3 = listOf(1, 3, 5)
        val it2 = interleaveShortest(v2, v3).asSequence().toList()
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), it2)
    }

    @Test
    fun duplicatesBy() {
        val xs = listOf("aaa", "bbbbb", "aa", "ccc", "bbbb", "aaaaa", "cccc")
        val ys = listOf("aa", "bbbb", "cccc")
        assertEqual(ys, xs.duplicatesBy { it.substring(0, 2) })
    }

    @Test
    fun duplicates() {
        val xs = listOf(0, 1, 2, 3, 2, 1, 3)
        val ys = listOf(2, 1, 3)
        assertEqual(ys, xs.duplicates())

        val xs2 = listOf(0, 1, 0, 1)
        val ys2 = listOf(0, 1)
        assertEqual(ys2, xs2.duplicates())
    }

    @Test
    fun uniqueBy() {
        val xs = listOf("aaa", "bbbbb", "aa", "ccc", "bbbb", "aaaaa", "cccc")
        val ys = listOf("aaa", "bbbbb", "ccc")
        assertEqual(ys, xs.uniqueBy { it.substring(0, 2) })
    }

    @Test
    fun unique() {
        val xs = listOf(0, 1, 2, 3, 2, 1, 3)
        val ys = listOf(0, 1, 2, 3)
        assertEqual(ys, xs.unique())

        val xs2 = listOf(0, 1)
        val ys2 = listOf(0, 1)
        assertEqual(ys2, xs2.unique())
    }

    @Test
    fun intersperse() {
        val xs = listOf("a", "", "b", "c")
        val v = xs.intersperse(", ").asSequence().toList()
        val text = v.joinToString("")
        assertEquals("a, , b, c", text)
    }

    @Test
    fun dedup() {
        val xs = listOf(0, 1, 1, 1, 2, 1, 3, 3)
        val ys = listOf(0, 1, 2, 1, 3)
        assertEqual(ys, xs.dedup())

        val xs2 = listOf(0, 0, 0, 0, 0)
        val ys2 = listOf(0)
        assertEqual(ys2, xs2.dedup())
    }

    @Test
    fun coalesce() {
        val data = listOf(-1.0, -2.0, -3.0, 3.0, 1.0, 0.0, -1.0)
        val it =
            data.coalesce { x, y ->
                if ((x >= 0.0) == (y >= 0.0)) {
                    io.github.kotlinmania.itertools.adaptors.CoalesceResult
                        .Merged(x + y)
                } else {
                    io.github.kotlinmania.itertools.adaptors.CoalesceResult
                        .Separate(x, y)
                }
            }
        assertEqual(listOf(-6.0, 4.0, -1.0), it)
    }

    @Test
    fun dedupBy() {
        val xs =
            listOf(
                Pair(0, 0),
                Pair(0, 1),
                Pair(1, 1),
                Pair(2, 1),
                Pair(0, 2),
                Pair(3, 1),
                Pair(0, 3),
                Pair(1, 3),
            )
        val ys =
            listOf(
                Pair(0, 0),
                Pair(0, 1),
                Pair(0, 2),
                Pair(3, 1),
                Pair(0, 3),
            )
        assertEqual(ys, xs.dedupBy { x, y -> x.second == y.second })
    }

    @Test
    fun dedupWithCount() {
        val xs = listOf(0, 1, 1, 1, 2, 1, 3, 3)
        val ys =
            listOf(
                Pair(1, 0),
                Pair(3, 1),
                Pair(1, 2),
                Pair(1, 1),
                Pair(2, 3),
            )
        assertEqual(ys, xs.dedupWithCount())
    }

    @Test
    fun allEqual() {
        assertTrue("".toList().allEqual())
        assertTrue("A".toList().allEqual())
        assertFalse("AABBCCC".toList().allEqual())
        assertTrue("AAAAAAA".toList().allEqual())
    }

    @Test
    fun allUnique() {
        assertTrue("ABCDEFGH".toList().allUnique())
        assertFalse("ABCDEFGA".toList().allUnique())
        assertTrue(emptyList<Int>().allUnique())
    }

    @Test
    fun testPutBackN() {
        val xs = listOf(0, 1, 1, 1, 2, 1, 3, 3)
        val pb = putBackN(xs.iterator())
        pb.next()
        pb.next()
        pb.putBack(1)
        pb.putBack(0)
        assertEqual(pb, xs)
    }

    @Test
    fun tee() {
        val xs = listOf(0, 1, 2, 3)
        val (t1, t2) = xs.tee()
        assertEquals(0, t1.next())
        assertEquals(0, t2.next())
        assertEquals(1, t1.next())
        assertEquals(2, t1.next())
        assertEquals(3, t1.next())
        assertFalse(t1.hasNext())
        assertEquals(1, t2.next())
        assertEquals(2, t2.next())
        assertEquals(3, t2.next())
        assertFalse(t2.hasNext())
    }

    @Test
    fun testRciter() {
        val xs = listOf(0, 1, 1, 1, 2, 1, 3, 5, 6)
        val r1 = rciter(xs.iterator())
        val r2 = r1.clone()
        assertEquals(0, r1.next())
        assertEquals(1, r2.next())
        val z = multizip(r1.iterator(), r2.iterator())
        assertEquals(Pair(1, 1), z.next())
        assertEquals(Pair(2, 1), z.next())
        assertEquals(Pair(3, 5), z.next())
        assertFalse(z.hasNext())
    }

    @Test
    fun mergeBy() {
        val odd = listOf(Pair(1, "hello"), Pair(3, "world"), Pair(5, "!"))
        val even = listOf(Pair(2, "foo"), Pair(4, "bar"), Pair(6, "baz"))
        val expected =
            listOf(
                Pair(1, "hello"),
                Pair(2, "foo"),
                Pair(3, "world"),
                Pair(4, "bar"),
                Pair(5, "!"),
                Pair(6, "baz"),
            )
        val results = odd.mergeBy(even) { a, b -> a.first <= b.first }
        assertEqual(results, expected)
    }

    @Test
    fun kmerge() {
        val it1 = listOf(0, 4, 8)
        val it2 = listOf(1, 5, 9)
        val it3 = listOf(2, 6)
        val it4 = listOf(3, 7)
        val res = listOf(it1, it2, it3, it4).kmerge()
        assertEqual(res, (0 until 10).toList())
    }

    @Test
    fun join() {
        val many = listOf(1, 2, 3)
        val one = listOf(1)
        val none = emptyList<Int>()

        assertEquals("1, 2, 3", join(many, ", "))
        assertEquals("1", join(one, ", "))
        assertEquals("", join(none, ", "))
    }

    @Test
    fun sortedBy() {
        val sc = listOf(3, 4, 1, 2).iterator().sortedBy(Comparator { a, b -> a.compareTo(b) })
        assertEquals(listOf(1, 2, 3, 4), sc)

        val v = (0 until 5).iterator().sortedBy(Comparator { a, b -> b.compareTo(a) })
        assertEquals(listOf(4, 3, 2, 1, 0), v)
    }

    @Test
    fun sortedByKey() {
        val sc = listOf(3, 4, 1, 2).iterator().sortedByKey { it }
        assertEquals(listOf(1, 2, 3, 4), sc)

        val v = (0 until 5).iterator().sortedByKey { -it }
        assertEquals(listOf(4, 3, 2, 1, 0), v)
    }

    @Test
    fun testMultipeek() {
        val nums = listOf(1, 2, 3, 4, 5)
        val mp = multipeek(nums.iterator())
        assertEquals(1, mp.peek())
        assertEquals(1, mp.next())
        assertEquals(2, mp.peek())
        assertEquals(3, mp.peek())
        assertEquals(2, mp.next())
        assertEquals(3, mp.peek())
        assertEquals(4, mp.peek())
        assertEquals(5, mp.peek())
        assertNull(mp.peek())
        assertEquals(3, mp.next())
        assertEquals(4, mp.next())
        assertEquals(5, mp.peek())
        assertNull(mp.peek())
        assertEquals(5, mp.next())
        assertFalse(mp.hasNext())
    }

    @Test
    fun testPeekNth() {
        val nums = listOf(1, 2, 3, 4, 5)
        val iter = peekNth(nums.iterator())
        assertEquals(1, iter.peekNth(0))
        assertEquals(1, iter.peekNth(0))
        assertEquals(1, iter.next())

        assertEquals(2, iter.peekNth(0))
        assertEquals(3, iter.peekNth(1))
        assertEquals(2, iter.next())

        assertEquals(3, iter.peekNth(0))
        assertEquals(4, iter.peekNth(1))
        assertEquals(5, iter.peekNth(2))
        assertNull(iter.peekNth(3))

        assertEquals(3, iter.next())
        assertEquals(4, iter.next())

        assertEquals(5, iter.peekNth(0))
        assertNull(iter.peekNth(1))
        assertEquals(5, iter.next())
        assertFalse(iter.hasNext())
    }

    @Test
    fun padUsing() {
        val v = listOf(0, 1, 2)
        val r = v.padUsing(5) { it }.asSequence().toList()
        assertEquals(listOf(0, 1, 2, 3, 4), r)
    }

    @Test
    fun concatNonEmpty() {
        val data = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9), data.concat().asSequence().toList())
    }

    @Test
    fun combinations() {
        val it1 = (1..2).combinations(2)
        assertEquals(listOf(listOf(1, 2)), it1.asSequence().toList())

        val it2 = (1..4).combinations(2).asSequence().toList()
        assertEquals(
            listOf(
                listOf(1, 2),
                listOf(1, 3),
                listOf(1, 4),
                listOf(2, 3),
                listOf(2, 4),
                listOf(3, 4),
            ),
            it2,
        )
    }

    @Test
    fun combinationsZero() {
        val it = (1..2).combinations(0).asSequence().toList()
        assertEquals(listOf(emptyList<Int>()), it)
    }

    @Test
    fun permutationsZero() {
        val it = (1..2).permutations(0).asSequence().toList()
        assertEquals(listOf(emptyList<Int>()), it)
    }

    @Test
    fun combinationsWithReplacement() {
        val it = (0..2).combinationsWithReplacement(2).asSequence().toList()
        assertEquals(
            listOf(
                listOf(0, 0),
                listOf(0, 1),
                listOf(0, 2),
                listOf(1, 1),
                listOf(1, 2),
                listOf(2, 2),
            ),
            it,
        )
    }

    @Test
    fun powerset() {
        val it0 =
            IntRange.EMPTY
                .powerset()
                .asSequence()
                .toList()
        assertEquals(listOf(emptyList<Int>()), it0)

        val it1 = (0 until 1).powerset().asSequence().toList()
        assertEquals(listOf(emptyList<Int>(), listOf(0)), it1)

        val it2 = (0 until 2).powerset().asSequence().toList()
        assertEquals(
            listOf(emptyList<Int>(), listOf(0), listOf(1), listOf(0, 1)),
            it2,
        )
    }

    @Test
    fun whileSome() {
        val ns =
            (1 until 10)
                .map { if (it % 5 != 0) it else null }
                .whileSome()
                .asSequence()
                .toList()
        assertEquals(listOf(1, 2, 3, 4), ns)
    }

    @Test
    fun foldWhile() {
        var iterations = 0
        val vec = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        val sum =
            when (
                val res =
                    vec.foldWhile(0) { acc, item ->
                        iterations++
                        val newSum = acc + item
                        if (newSum <= 20) {
                            FoldWhile.Continue(newSum)
                        } else {
                            FoldWhile.Done(acc)
                        }
                    }
            ) {
                is FoldWhile.Continue -> res.value
                is FoldWhile.Done -> res.value
            }
        assertEquals(6, iterations)
        assertEquals(15, sum)
    }

    private fun binomial(n: Int, k: Int): Int {
        if (k > n) return 0
        if (k == 0 || k == n) return 1
        var num = 1
        var den = 1
        for (i in 1..k) {
            num *= (n - k + i)
            den *= i
        }
        return num / den
    }

    private fun exactlyOneQuestionMarkReturn(): ItemResult<Unit, ExactlyOneError<Unit>> {
        val res = emptyList<Unit>().iterator().exactlyOne()
        return when (res) {
            is ItemResult.Ok -> ItemResult.Ok(Unit)
            is ItemResult.Err -> ItemResult.Err(res.error)
        }
    }

    @Test
    fun dedupByWithCount() {
        val xs = listOf(Pair(0, 0), Pair(0, 1), Pair(1, 1), Pair(2, 1), Pair(0, 2), Pair(3, 1), Pair(0, 3), Pair(1, 3))
        val ys =
            listOf(
                Pair(1, Pair(0, 0)),
                Pair(3, Pair(0, 1)),
                Pair(1, Pair(0, 2)),
                Pair(1, Pair(3, 1)),
                Pair(2, Pair(0, 3)),
            )
        assertEqual(ys, xs.dedupByWithCount { x, y -> x.second == y.second })

        val xs1 = listOf(Pair(0, 1), Pair(0, 2), Pair(0, 3), Pair(0, 4), Pair(0, 5))
        val ys1 = listOf(Pair(5, Pair(0, 1)))
        assertEqual(ys1, xs1.dedupByWithCount { x, y -> x.first == y.first })
    }

    @Test
    fun allEqualValue() {
        assertEquals(AllEqualValueResult.Empty, "".toList().allEqualValue())
        assertEquals(AllEqualValueResult.AllEqual('A'), "A".toList().allEqualValue())
        assertEquals(AllEqualValueResult.NotEqual('A', 'B'), "AABBCCC".toList().allEqualValue())
        assertEquals(AllEqualValueResult.AllEqual('A'), "AAAAAAA".toList().allEqualValue())

        val it = listOf(1, 2, 3).iterator()
        val result = it.allEqualValue()
        assertEquals(AllEqualValueResult.NotEqual(1, 2), result)
        assertEquals(3, it.next())
        assertFalse(it.hasNext())
    }

    @Test
    fun traitPointers() {
        val it: Iterator<Int> = (0 until 10).iterator()
        assertEquals(0, it.next())
        assertEquals(1, it.next())
        assertEquals(2, it.next())
        assertEquals(Pair(1, 4), it.findPosition { x -> x == 4 })
        while (it.hasNext()) {
            it.next()
        }
        assertFalse(it.hasNext())
    }

    @Test
    fun mergeByBtree() {
        val bt1 = listOf(Pair("hello", 1), Pair("world", 3))
        val bt2 = listOf(Pair("bar", 4), Pair("foo", 2))
        val results = bt1.mergeBy(bt2) { a, b -> a.first <= b.first }
        val expected = listOf(Pair("bar", 4), Pair("foo", 2), Pair("hello", 1), Pair("world", 3))
        assertEqual(results, expected)
    }

    @Test
    fun kmerge2() {
        val its = listOf(3, 2, 1, 0).map { s -> (s until 10 step 4).toList() }
        assertEqual(its.kmerge(), (0 until 10).toList())
    }

    @Test
    fun kmergeEmpty() {
        val its = (0 until 4).map { emptyList<Int>() }
        assertFalse(its.kmerge().hasNext())
    }

    @Test
    fun kmergeSizeHint() {
        val its = (0 until 5).map { (0 until 10).toList() }
        assertEquals(SizeHint(50, 50), kmerge(its).sizeHint())
    }

    @Test
    fun kmergeEmptySizeHint() {
        val its = (0 until 5).map { emptyList<Int>() }
        assertEquals(SizeHint(0, 0), kmerge(its).sizeHint())
    }

    @Test
    fun sortedUnstableBy() {
        val sc = listOf(3, 4, 1, 2).sortedUnstableBy { a, b -> a.compareTo(b) }
        assertEquals(listOf(1, 2, 3, 4), sc)
        val v = (0 until 5).sortedUnstableBy { a, b -> b.compareTo(a) }
        assertEquals(listOf(4, 3, 2, 1, 0), v)
    }

    @Test
    fun sortedUnstableByKey() {
        val sc = listOf(3, 4, 1, 2).sortedUnstableByKey { it }
        assertEquals(listOf(1, 2, 3, 4), sc)
        val v = (0 until 5).sortedUnstableByKey { -it }
        assertEquals(listOf(4, 3, 2, 1, 0), v)
    }

    @Test
    fun sortedByCachedKey() {
        var ncalls = 0
        val sorted =
            listOf(3, 4, 1, 2).sortedByCachedKey { x ->
                ncalls += 1
                x.toString()
            }
        assertEquals(listOf(1, 2, 3, 4), sorted)
        assertEquals(4, ncalls)

        var ncalls1 = 0
        val sorted1 =
            (0 until 5).sortedByCachedKey { x ->
                ncalls1 += 1
                -x
            }
        assertEquals(listOf(4, 3, 2, 1, 0), sorted1)
        assertEquals(5, ncalls1)
    }

    @Test
    fun testMultipeekReset() {
        val data = listOf(1, 2, 3, 4)
        val mp = multipeek(data.iterator())
        assertEquals(1, mp.peek())
        assertEquals(1, mp.next())
        assertEquals(2, mp.peek())
        assertEquals(3, mp.peek())
        mp.resetPeek()
        assertEquals(2, mp.peek())
        assertEquals(2, mp.next())
    }

    @Test
    fun testMultipeekPeekingNext() {
        val nums = listOf(1, 2, 3, 4, 5, 6, 7)
        val mp = multipeek(nums.iterator())
        assertEquals(1, mp.peekingNext { x -> x != 0 })
        assertEquals(2, mp.next())
        assertEquals(3, mp.peek())
        assertEquals(4, mp.peek())
        assertEquals(3, mp.peekingNext { x -> x == 3 })
        assertEquals(4, mp.peek())
        assertNull(mp.peekingNext { x -> x != 4 })
        assertEquals(4, mp.peekingNext { x -> x == 4 })
        assertEquals(5, mp.peek())
        assertEquals(6, mp.peek())
        assertNull(mp.peekingNext { x -> x != 5 })
        assertEquals(7, mp.peek())
        assertEquals(5, mp.peekingNext { x -> x == 5 })
        assertEquals(6, mp.peekingNext { x -> x == 6 })
        assertEquals(7, mp.peek())
        assertNull(mp.peek())
        assertEquals(7, mp.next())
        assertNull(mp.peek())
    }

    @Test
    fun testRepeatNPeekingNext() {
        val rn = repeatN(0, 3)
        assertNull(rn.peekingNext { x -> x != 0 })
        assertEquals(0, rn.peekingNext { x -> x <= 0 })
        assertEquals(0, rn.next())
        assertEquals(0, rn.peekingNext { x -> x >= 0 })
        assertNull(rn.peekingNext { x -> x <= 0 })
        assertFalse(rn.hasNext())
    }

    @Test
    fun testPeekNthPeekingNext() {
        val nums = listOf(1, 2, 3, 4, 5, 6, 7)
        val iter = peekNth(nums.iterator())
        assertEquals(1, iter.peekingNext { x -> x != 0 })
        assertEquals(2, iter.next())
        assertEquals(3, iter.peekNth(0))
        assertEquals(4, iter.peekNth(1))
        assertEquals(3, iter.peekingNext { x -> x == 3 })
        assertEquals(4, iter.peek())
        assertNull(iter.peekingNext { x -> x != 4 })
        assertEquals(4, iter.peekingNext { x -> x == 4 })
        assertEquals(5, iter.peekNth(0))
        assertEquals(6, iter.peekNth(1))
        assertNull(iter.peekingNext { x -> x != 5 })
        assertEquals(5, iter.peek())
        assertEquals(5, iter.peekingNext { x -> x == 5 })
        assertEquals(6, iter.peekingNext { x -> x == 6 })
        assertEquals(7, iter.peekNth(0))
        assertNull(iter.peekNth(1))
        assertEquals(7, iter.next())
        assertNull(iter.peek())
    }

    @Test
    fun testPeekNthNextIf() {
        val nums = listOf(1, 2, 3, 4, 5, 6, 7)
        val iter = peekNth(nums.iterator())
        assertEquals(1, iter.nextIf { x -> x != 0 })
        assertEquals(2, iter.next())
        assertEquals(3, iter.peekNth(0))
        assertEquals(4, iter.peekNth(1))
        assertEquals(3, iter.nextIfEq(3))
        assertEquals(4, iter.peek())
        assertNull(iter.nextIf { x -> x != 4 })
        assertEquals(4, iter.nextIfEq(4))
        assertEquals(5, iter.peekNth(0))
        assertEquals(6, iter.peekNth(1))
        assertNull(iter.nextIf { x -> x != 5 })
        assertEquals(5, iter.peek())
        assertEquals(5, iter.nextIf { x -> x % 2 == 1 })
        assertEquals(6, iter.nextIfEq(6))
        assertEquals(7, iter.peekNth(0))
        assertNull(iter.peekNth(1))
        assertEquals(7, iter.next())
        assertNull(iter.peek())
    }

    @Test
    fun chunkBy() {
        for ((ch1, sub) in "AABBCCC".toList().chunkBy { it }) {
            for (ch2 in sub) {
                assertEquals(ch1, ch2)
            }
        }
        var ntimes = 0
        val text = "AABCCC"
        for ((_, sub) in text.toList().chunkBy { x ->
            ntimes += 1
            x
        }) {
            assertTrue(sub.isNotEmpty())
        }
        assertEquals(text.length, ntimes)
    }

    @Test
    fun chunkByLazy2() {
        val data = listOf(0, 1, 1, 0, 0)
        val gs = data.chunkBy { it }.asSequence().toList()
        assertEquals(listOf(Pair(0, listOf(0)), Pair(1, listOf(1, 1)), Pair(0, listOf(0, 0))), gs)

        val data3 = listOf(0, 0, 0, 1, 1, 0, 0, 2, 2, 3, 3)
        var idx = 0
        val grouper =
            data3.chunkBy {
                val k = idx / 3
                idx += 1
                k
            }
        val expected = listOf(listOf(0, 0, 0), listOf(1, 1, 0), listOf(0, 2, 2), listOf(3, 3))
        for ((groupKey, chunk) in grouper) {
            assertEquals(expected[groupKey], chunk)
        }
    }

    @Test
    fun chunkByLazy3() {
        val data = listOf(0, 0, 0, 1, 1, 0, 0, 1, 1, 2, 2)
        var last: List<Int>? = null
        for ((key, chunk) in data.chunkBy { it }) {
            val prev = last
            if (prev != null) {
                for (elt in prev) {
                    assertTrue(elt != key && kotlin.math.abs(elt - key) == 1)
                }
            }
            last = chunk
        }
    }

    @Test
    fun chunks() {
        val data = listOf(0, 0, 0, 1, 1, 0, 0, 2, 2, 3, 3)
        val expected = listOf(listOf(0, 0, 0), listOf(1, 1, 0), listOf(0, 2, 2), listOf(3, 3))
        val chunkIter = data.chunks(3).chunksIter()
        var idx = 0
        while (chunkIter.hasNext()) {
            assertEquals(expected[idx], chunkIter.next().asSequence().toList())
            idx += 1
        }
        assertEquals(4, idx)
    }

    @Test
    fun concatEmpty() {
        val data: List<List<Unit>> = emptyList()
        assertEquals(emptyList(), data.concat())
    }

    @Test
    fun combinationsOfTooShort() {
        for (i in 1 until 10) {
            assertFalse(IntRange.EMPTY.combinations(i).hasNext())
            assertFalse((0 until i - 1).combinations(i).hasNext())
        }
    }

    @Test
    fun combinationsRangeCount() {
        for (n in 0..7) {
            for (k in 0..7) {
                val len = binomial(n, k)
                val it = combinations((0 until n).toList(), k)
                assertEquals(SizeHint(len, len), it.sizeHint())
                for (remaining in (len - 1) downTo 0) {
                    assertTrue(it.hasNext())
                    it.next()
                    assertEquals(SizeHint(remaining, remaining), it.sizeHint())
                }
                assertFalse(it.hasNext())
            }
        }
    }

    @Test
    fun combinationsInexactSizeHints() {
        for (k in 0..7) {
            val numbers = (0 until 18).filter { i -> i % 2 == 0 }
            val realN = numbers.size
            val len = binomial(realN, k)
            val it = combinations(numbers.iterator(), k)
            assertEquals(len, it.asSequence().count())
        }
    }

    @Test
    fun permutationsRangeCount() {
        for (n in 0..4) {
            for (k in 0..4) {
                val len =
                    if (k <= n) {
                        var prod = 1
                        for (f in (n - k + 1)..n) prod *= f
                        prod
                    } else {
                        0
                    }
                val it = permutations((0 until n).toList(), k)
                assertEquals(SizeHint(len, len), it.sizeHint())
                for (remaining in (len - 1) downTo 0) {
                    assertTrue(it.hasNext())
                    it.next()
                    assertEquals(SizeHint(remaining, remaining), it.sizeHint())
                }
                assertFalse(it.hasNext())
            }
        }
    }

    @Test
    fun permutationsOverflowedSizeHints() {
        val infinite =
            object : Iterator<Unit> {
                override fun hasNext(): Boolean = true

                override fun next() {
                    if (!hasNext()) throw NoSuchElementException()
                }
            }
        val it = permutations(infinite, 2)
        assertEquals(SizeHint(0, null), it.sizeHint())
        repeat(20) { _ ->
            assertTrue(it.hasNext())
            it.next()
        }
    }

    @Test
    fun combinationsWithReplacementRangeCount() {
        for (n in 0..4) {
            for (k in 0..4) {
                val top = if (n + k - 1 < 0) 0 else n + k - 1
                val len = if (n == 0 && k > 0) 0 else binomial(top, k)
                val it = combinationsWithReplacement((0 until n).toList(), k)
                assertEquals(SizeHint(len, len), it.sizeHint())
                for (remaining in (len - 1) downTo 0) {
                    assertTrue(it.hasNext())
                    it.next()
                    assertEquals(SizeHint(remaining, remaining), it.sizeHint())
                }
                assertFalse(it.hasNext())
            }
        }
    }

    @Test
    fun diffMismatch() {
        val a = listOf(1, 2, 3, 4)
        val b = listOf(1.0, 5.0, 3.0, 4.0).map { it.toInt() }
        val diff = diffWith(a, b) { x, y -> x == y }
        val mismatch = assertIs<Diff.FirstMismatch<Int, Int>>(diff)
        assertEquals(1, mismatch.index)
        assertEquals(listOf(5, 3, 4), mismatch.secondRemaining.asSequence().toList())
    }

    @Test
    fun diffLonger() {
        val a = listOf(1, 2, 3, 4)
        val b = listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0).map { it.toInt() }
        val diff = diffWith(a, b) { x, y -> x == y }
        val longer = assertIs<Diff.Longer<Int, Int>>(diff)
        assertEquals(listOf(5, 6), longer.remaining.asSequence().toList())
    }

    @Test
    fun diffShorter() {
        val a = listOf(1, 2, 3, 4)
        val b = listOf(1.0, 2.0).map { it.toInt() }
        val diff = diffWith(a, b) { x, y -> x == y }
        val shorter = assertIs<Diff.Shorter<Int, Int>>(diff)
        assertEquals(2, shorter.length)
    }

    @Test
    fun extremaSet() {
        data class Val(
            val first: Int,
            val second: Int,
        ) : Comparable<Val> {
            override fun compareTo(other: Val): Int = first.compareTo(other.first)
        }

        assertEquals(emptyList(), emptyList<Int>().minSet())
        assertEquals(emptyList(), emptyList<Int>().maxSet())
        assertEquals(listOf(1), listOf(1).minSet())
        assertEquals(listOf(1), listOf(1).maxSet())

        val data = listOf(Val(0, 1), Val(2, 0), Val(0, 2), Val(1, 0), Val(2, 1))
        assertEquals(listOf(Val(0, 1), Val(0, 2)), data.minSet())
        assertEquals(listOf(Val(2, 0), Val(1, 0)), data.minSetByKey { it.second })
        assertEquals(listOf(Val(2, 0), Val(1, 0)), data.minSetBy { x, y -> x.second.compareTo(y.second) })
        assertEquals(listOf(Val(2, 0), Val(2, 1)), data.maxSet())
        assertEquals(listOf(Val(0, 2)), data.maxSetByKey { it.second })
        assertEquals(listOf(Val(0, 2)), data.maxSetBy { x, y -> x.second.compareTo(y.second) })
    }

    @Test
    fun minmax() {
        data class Val(
            val first: Int,
            val second: Int,
        ) : Comparable<Val> {
            override fun compareTo(other: Val): Int = first.compareTo(other.first)
        }

        assertEquals(MinMaxResult.NoElements, emptyList<Int>().minmax())
        assertEquals(MinMaxResult.OneElement(1), listOf(1).minmax())

        val data = listOf(Val(0, 1), Val(2, 0), Val(0, 2), Val(1, 0), Val(2, 1))
        assertEquals(MinMaxResult.MinMax(Val(0, 1), Val(2, 1)), data.minmax())
        assertEquals(Pair(Val(2, 0), Val(0, 2)), data.minmaxByKey { it.second }.intoOption())
        assertEquals(Pair(Val(2, 0), Val(0, 2)), data.minmaxBy { x, y -> x.second.compareTo(y.second) }.intoOption())
    }

    @Test
    fun format() {
        val data = listOf(0, 1, 2, 3)
        assertEquals("0, 1, 2, 3", data.format(", ").toString())
        assertEquals("0--1--2--3", data.format("--").toString())
    }

    @Test
    fun treeReduce() {
        val expectedList =
            listOf(
                "",
                "0",
                "0 1 x",
                "0 1 x 2 x",
                "0 1 x 2 3 x x",
                "0 1 x 2 3 x x 4 x",
                "0 1 x 2 3 x x 4 5 x x",
                "0 1 x 2 3 x x 4 5 x 6 x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x 10 x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x 10 11 x x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x 10 11 x x 12 x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x 10 11 x x 12 13 x x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x 10 11 x x 12 13 x 14 x x x",
                "0 1 x 2 3 x x 4 5 x 6 7 x x x 8 9 x 10 11 x x 12 13 x 14 15 x x x x",
            )
        for ((i, s) in expectedList.withIndex()) {
            val expected = s.ifEmpty { null }
            val numStrings = (0 until i).map { it.toString() }
            val actual = treeReduce(numStrings) { a, b -> "$a $b x" }
            assertEquals(expected, actual)
        }
    }

    @Test
    fun exactlyOneQuestionMarkSyntaxWorks() {
        assertTrue(exactlyOneQuestionMarkReturn().isErr())
    }

    @Test
    fun multiunzip() {
        val (a, b, c) = listOf(Triple(0, 1, 2), Triple(3, 4, 5), Triple(6, 7, 8)).multiunzip()
        assertEquals(Triple(listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8)), Triple(a, b, c))
    }
}
