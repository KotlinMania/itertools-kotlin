// port-lint: tests tests/flatten_ok.rs
package io.github.kotlinmania.itertools

import kotlin.test.Test
import kotlin.test.assertEquals

class FlattenOkTest {
    private fun mixData(): List<ItemResult<Iterable<Int>, Boolean>> =
        listOf(
            ItemResult.Ok(0 until 2),
            ItemResult.Err(false),
            ItemResult.Ok(2 until 4),
            ItemResult.Err(true),
            ItemResult.Ok(4 until 6),
        )

    private fun okData(): List<ItemResult<Iterable<Int>, Boolean>> =
        listOf(
            ItemResult.Ok(0 until 2),
            ItemResult.Ok(2 until 4),
            ItemResult.Ok(4 until 6),
        )

    @Test
    fun flattenOkMixedExpectedForward() {
        val expected =
            listOf(
                ItemResult.Ok(0),
                ItemResult.Ok(1),
                ItemResult.Err(false),
                ItemResult.Ok(2),
                ItemResult.Ok(3),
                ItemResult.Err(true),
                ItemResult.Ok(4),
                ItemResult.Ok(5),
            )
        val actual = mixData().flattenOk().asSequence().toList()
        assertEquals(expected, actual)
    }

    @Test
    fun flattenOkMixedExpectedReverse() {
        val expected =
            listOf(
                ItemResult.Ok(5),
                ItemResult.Ok(4),
                ItemResult.Err(true),
                ItemResult.Ok(3),
                ItemResult.Ok(2),
                ItemResult.Err(false),
                ItemResult.Ok(1),
                ItemResult.Ok(0),
            )
        val iter = mixData().flattenOk()
        val actualList = mutableListOf<ItemResult<Int, Boolean>>()
        while (true) {
            val item = iter.nextBack() ?: break
            actualList.add(item)
        }
        assertEquals(expected, actualList)
    }

    @Test
    fun flattenOkCollectMixedForward() {
        val result = mixData().flattenOk().collectResult()
        assertEquals(ItemResult.Err(false), result)
    }

    @Test
    fun flattenOkCollectMixedReverse() {
        val iter = mixData().flattenOk()
        val reversedIter =
            object : Iterator<ItemResult<Int, Boolean>> {
                private var buffered: ItemResult<Int, Boolean>? = null

                override fun hasNext(): Boolean {
                    if (buffered == null) buffered = iter.nextBack()
                    return buffered != null
                }

                override fun next(): ItemResult<Int, Boolean> {
                    if (!hasNext()) throw NoSuchElementException()
                    val v = checkNotNull(buffered)
                    buffered = null
                    return v
                }
            }
        val result = reversedIter.collectResult()
        assertEquals(ItemResult.Err(true), result)
    }

    @Test
    fun flattenOkCollectOkForward() {
        val result = okData().flattenOk().collectResult()
        assertEquals(ItemResult.Ok((0 until 6).toList()), result)
    }

    @Test
    fun flattenOkCollectOkReverse() {
        val iter = okData().flattenOk()
        val reversedIter =
            object : Iterator<ItemResult<Int, Boolean>> {
                private var buffered: ItemResult<Int, Boolean>? = null

                override fun hasNext(): Boolean {
                    if (buffered == null) buffered = iter.nextBack()
                    return buffered != null
                }

                override fun next(): ItemResult<Int, Boolean> {
                    if (!hasNext()) throw NoSuchElementException()
                    val v = checkNotNull(buffered)
                    buffered = null
                    return v
                }
            }
        val result = reversedIter.collectResult()
        assertEquals(ItemResult.Ok((0 until 6).toList().reversed()), result)
    }
}
