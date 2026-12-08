// port-lint: source tuple_impl.rs
package io.github.kotlinmania.itertools.tupleimpl

import io.github.kotlinmania.itertools.sizehint.subScalar
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.convert.AsMut
import io.github.kotlinmania.rustlang.core.convert.AsRef
import io.github.kotlinmania.rustlang.core.iter.adapters.cycle.Cycle
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.iter.sources.once.once
import io.github.kotlinmania.rustlang.core.mem.drop
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.mem.replace
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

// Some iterator that produces tuples

// `HomogeneousTuple` is a public facade for `TupleCollect`, allowing
// tuple-related methods to be used by clients in generic contexts, while
// hiding the implementation details of `TupleCollect`.
// See https://github.com/rust-itertools/itertools/issues/387

/**
 * Implemented for homogeneous tuples of size up to 12.
 */
public interface HomogeneousTuple<T : HomogeneousTuple<T, Item, Buffer>, Item, Buffer>

/**
 * An iterator over a incomplete tuple.
 *
 * See [`tuples`](Itertools.tuples) and
 * [Tuples.intoBuffer].
 */
public open class TupleBuffer<T, Item, Buffer>(
    public var cur: Int,
    public var buf: Buffer,
) {
    public open fun clone(): TupleBuffer<T, Item, Buffer> = TupleBuffer(cur, buf)

    public companion object {
        public fun <Item, Buffer, T> new(buf: Buffer): TupleBuffer<T, Item, Buffer> where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = TupleBuffer(cur = 0, buf = buf)
    }
}

public fun <Item, Buffer, T> TupleBuffer<T, Item, Buffer>.next(): Item? where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    val s = this.buf.asMut()
    return run {
        val mutIdx = this.cur
        if (mutIdx in s.indices) {
            var item = s[mutIdx]
            try {
                this.cur += 1
                item.take()
            } finally {
                s[mutIdx] = item
            }
        } else {
            null
        }
    }
}

public fun <Item, Buffer, T> TupleBuffer<T, Item, Buffer>.sizeHint(): Pair<Int, Int?> where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    val buffer = this.buf.asRef()[this.cur until this.buf.asRef().size]
    val len =
        if (buffer.isEmpty()) {
            0
        } else {
            run { val optRecv0 = buffer.iter().indexOfFirst({ x -> x == null }).takeIf { it >= 0 }; val optDefault0 = buffer.len(); optRecv0 ?: optDefault0 }
        }
    return Pair(len, len)
}

/**
 * An iterator that groups the items in tuples of a specific size.
 *
 * See [`tuples`](Itertools.tuples) for more information.
 */
public open class Tuples<I, T, Item, Buffer> internal constructor(
    iterCtorArg: Fuse<I>,
    public var buf: Buffer,
) where I : Iterator<Item> {
    public var iter: Fuse<I> = iterCtorArg
        internal set

    public open fun clone(): Tuples<I, T, Item, Buffer> = Tuples(iter, buf)

    /**
     * Return a buffer with the produced items that was not enough to be grouped in a tuple.
     *
     * ```kotlin
     * import itertools.Itertools
     * import itertools.assertEqual
     *
     * var iter = (0 until 5).tuples()
     * check(Triple(0, 1, 2) == iter.next())
     * check(null == iter.next())
     * assertEqual(Vec.from(listOf(3, 4)), iter.intoBuffer())
     * ```
     */
    public open fun intoBuffer(): TupleBuffer<T, Item, Buffer> = TupleBuffer.new(this.buf)

    public companion object {
        public operator fun <I, T, Item, Buffer> invoke(
            iter: Fuse<I>,
            buf: Buffer,
        ): Tuples<I, T, Item, Buffer> where I : Iterator<Item> = Tuples<I, T, Item, Buffer>(
            iterCtorArg = iter,
            buf = buf,
        )
    }
}

/**
 * Create a new tuples iterator.
 */
public fun <Item, Buffer, I, T> tuples(iter: I, defaultBufferFn: () -> Buffer): Tuples<I, T, Item, Item, Buffer> where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = Tuples(iter = iter.fuse(), buf = defaultBufferFn())

public fun <Item, Buffer, I, T> Tuples<I, T, Item, Item, Buffer>.next(collectFromIterTFn: (Fuse<I>, Buffer) -> T?): T? where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = collectFromIterTFn(this.iter, this.buf)

public fun <Item, Buffer, I, T> Tuples<I, T, Item, Item, Buffer>.sizeHint(bufferLenTFn: (Buffer) -> Int, numItemsTFn: () -> Int): Pair<Int, Int?> where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    // The number of elts we've drawn from the underlying iterator, but have
    // not yet produced as a tuple.
    val buffered = bufferLenTFn(this.buf)
    // To that, we must add the size estimates of the underlying iterator.
    val (unbufferedLo, unbufferedHi) = this.iter.sizeHint()
    // The total low estimate is the sum of the already-buffered elements,
    // plus the low estimate of remaining unbuffered elements, divided by
    // the tuple size.
    val totalLo = (addThenDiv(unbufferedLo, buffered, numItemsTFn()) ?: Int.MAX_VALUE)
    // And likewise for the total high estimate, but using the high estimate
    // of the remaining unbuffered elements.
    val totalHi = unbufferedHi?.let({ hi -> addThenDiv(hi, buffered, numItemsTFn()) })
    return Pair(totalLo, totalHi)
}

/**
 * `(n + a) / d` avoiding overflow when possible, returns `None` if it overflows.
 */
internal fun addThenDiv(n: Int, a: Int, d: Int): Int? {
    check(d != 0)
    return (((n / d).checkedAdd(a / d) ?: return null)).checkedAdd((n % d + a % d) / d)
}

/**
 * An iterator over all contiguous windows that produces tuples of a specific size.
 *
 * See [`tupleWindows`](Itertools.tupleWindows) for more
 * information.
 */
public open class TupleWindows<I, T, Item, Buffer>(
    public var iter: I,
    public var last: T?,
) where I : Iterator<Item> {
    public open fun clone(): TupleWindows<I, T, Item, Buffer> = TupleWindows(iter, last)

    public companion object
}

/**
 * Create a new tuple windows iterator.
 */
public fun <Item, Buffer, I, T> tupleWindows(iter: I): TupleWindows<I, T, Item, Item, Buffer> where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = TupleWindows(last = null, iter = iter)

public fun <Item, Buffer, I, T> TupleWindows<I, T, Item, Item, Buffer>.next(collectFromIterNoBufTFn: (I) -> T?, numItemsTFn: () -> Int): T? where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    if (numItemsTFn() == 1) {
        return collectFromIterNoBufTFn(this.iter)
    }
    return when (val matchVal = if (this.iter.hasNext()) this.iter.next() else null) {
        null -> {
            null
        }
        else -> {
            val new = matchVal
            when (val matchVal1 = this.last) {
                null -> {
                    val iter = listOf(new).chain(this.iter)
                    this.last = collectFromIterNoBufTFn(iter)
                    this.last
                }
                else -> {
                    val last = matchVal1
                    last.leftShiftPush(new)
                    last.clone()
                }
            }
        }
    }
}

public fun <Item, Buffer, I, T> TupleWindows<I, T, Item, Item, Buffer>.sizeHint(numItemsTFn: () -> Int): Pair<Int, Int?> where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    var sh = Pair(0, null)
    // Adjust the size hint at the beginning
    // OR when `numItems == 1` (but it does not change the size hint).
    if (this.last == null) {
        sh = subScalar(sh, numItemsTFn() - 1)
    }
    return sh
}

/**
 * An iterator over all windows, wrapping back to the first elements when the
 * window would otherwise exceed the length of the iterator, producing tuples
 * of a specific size.
 *
 * See [`circularTupleWindows`](Itertools.circularTupleWindows) for more
 * information.
 */
public open class CircularTupleWindows<I, T, Item, Buffer> internal constructor(
    iterCtorArg: TupleWindows<Cycle<I>, T, Item, Item, Buffer>,
    public var len: Int,
) where I : Iterator<Item> {
    public var iter: TupleWindows<Cycle<I>, T, Item, Item, Buffer> = iterCtorArg
        internal set

    public open fun clone(): CircularTupleWindows<I, T, Item, Buffer> = CircularTupleWindows(iter, len)

    public companion object {
        public operator fun <I, T, Item, Buffer> invoke(
            iter: TupleWindows<Cycle<I>, T, Item, Item, Buffer>,
            len: Int,
        ): CircularTupleWindows<I, T, Item, Buffer> where I : Iterator<Item> = CircularTupleWindows<I, T, Item, Buffer>(
            iterCtorArg = iter,
            len = len,
        )
    }
}

public fun <Item, Buffer, I, T> circularTupleWindows(iter: I): CircularTupleWindows<I, T, Item, Item, Buffer> where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    val len = iter.len()
    val iter1 = tupleWindows(iter.cycle())
    return CircularTupleWindows(iter = iter1, len = len)
}

public fun <Item, Buffer, I, T> CircularTupleWindows<I, T, Item, Item, Buffer>.next(collectFromIterNoBufTFn: (Any?) -> T?, numItemsTFn: () -> Int): T? where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> =
    if (this.len != 0) {
        this.len -= 1
        this.iter.next(collectFromIterNoBufTFn, numItemsTFn)
    } else {
        null
    }

public fun <Item, Buffer, I, T> CircularTupleWindows<I, T, Item, Item, Buffer>.sizeHint(): Pair<Int, Int?> where I : Iterator<Item>, Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> = Pair(this.len, this.len)

public interface TupleCollect<T, Item, Buffer> where Buffer : AsRef<List<Item?>>, Buffer : AsMut<List<Item?>> {
    public fun bufferLen(buf: Buffer): Int {
        val s = buf.asRef()
        return run { val optRecv1 = s.iter().indexOfFirst(Option::isNone).takeIf { it >= 0 }; val optDefault1 = s.len(); optRecv1 ?: optDefault1 }
    }

    public fun <I> collectFromIter(iter: I, buf: Buffer): T? where I : Iterable<Item>

    public fun <I> collectFromIterNoBuf(iter: I): T? where I : Iterable<Item>

    public fun numItems(): Int

    public fun leftShiftPush(item: Item)

    public companion object {
        public fun <T, Item, Buffer> bufferLen(buf: Buffer): Int {
            val s1 = buf.asRef()
            return run { val optRecv2 = s1.iter().indexOfFirst(Option::isNone).takeIf { it >= 0 }; val optDefault2 = s1.len(); optRecv2 ?: optDefault2 }
        }
    }
}

public fun <A, I> tupleCollectCollectFromIterA(iter: I, buf: List<A>): A? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var l = null
    while (true) {
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return l!!
    }
    var i = 0
    val s = buf.asMut()
    if (i < s.len()) {
        s[i] = l
        i += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufA(iter: I): A? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return (if (iter1.hasNext()) iter1.next() else null ?: return null)
}

public fun <A> tupleCollectNumItemsA(): Int = 1 + 0

public fun <A> A.leftShiftPush(item: A) {
    var item1 = item
    val l = this
    item1 = replace(l, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAA(iter: I, buf: List<A>): Pair<A, A>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var k = null
    var l = null
    while (true) {
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return Pair(k!!, l!!)
    }
    var i = 0
    val s = buf.asMut()
    if (i < s.len()) {
        s[i] = k
        i += 1
    }
    if (i < s.len()) {
        s[i] = l
        i += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAA(iter: I): Pair<A, A>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return Pair((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun <A> tupleCollectNumItemsAA(): Int = 1 + 1 + 0

public fun <A> Pair<A, A>.leftShiftPush(item: A) {
    var item1 = item
    var (k, l) = this
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAA(iter: I, buf: List<A>): Triple<A, A, A>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var j = null
    var k = null
    var l = null
    while (true) {
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return Triple(j!!, k!!, l!!)
    }
    var i = 0
    val s = buf.asMut()
    if (i < s.len()) {
        s[i] = j
        i += 1
    }
    if (i < s.len()) {
        s[i] = k
        i += 1
    }
    if (i < s.len()) {
        s[i] = l
        i += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAA(iter: I): Triple<A, A, A>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return Triple((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun <A> tupleCollectNumItemsAAA(): Int = 1 + 1 + 1 + 0

public fun <A> Triple<A, A, A>.leftShiftPush(item: A) {
    var item1 = item
    var (j, k, l) = this
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAA(): Int = 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPush(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var i = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[3] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var h = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[4] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var g = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[5] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var f = null
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        f = if (iter1.hasNext()) iter1.next() else null
        if (f == null) {
            break
        }
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(f!!, g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = f
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var f = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var g = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[5] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[6] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    item1 = replace(f, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var e = null
    var f = null
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        e = if (iter1.hasNext()) iter1.next() else null
        if (e == null) {
            break
        }
        f = if (iter1.hasNext()) iter1.next() else null
        if (f == null) {
            break
        }
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(e!!, f!!, g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = e
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = f
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var e = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var f = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var g = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[5] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[6] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[7] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    item1 = replace(f, item1)
    item1 = replace(e, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var d = null
    var e = null
    var f = null
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        d = if (iter1.hasNext()) iter1.next() else null
        if (d == null) {
            break
        }
        e = if (iter1.hasNext()) iter1.next() else null
        if (e == null) {
            break
        }
        f = if (iter1.hasNext()) iter1.next() else null
        if (f == null) {
            break
        }
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(d!!, e!!, f!!, g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = d
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = e
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = f
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var d = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var e = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var f = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var g = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[5] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[6] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[7] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[8] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    item1 = replace(f, item1)
    item1 = replace(e, item1)
    item1 = replace(d, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var c = null
    var d = null
    var e = null
    var f = null
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        c = if (iter1.hasNext()) iter1.next() else null
        if (c == null) {
            break
        }
        d = if (iter1.hasNext()) iter1.next() else null
        if (d == null) {
            break
        }
        e = if (iter1.hasNext()) iter1.next() else null
        if (e == null) {
            break
        }
        f = if (iter1.hasNext()) iter1.next() else null
        if (f == null) {
            break
        }
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(c!!, d!!, e!!, f!!, g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = c
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = d
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = e
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = f
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var c = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var d = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var e = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var f = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var g = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[5] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[6] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[7] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[8] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[9] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    item1 = replace(f, item1)
    item1 = replace(e, item1)
    item1 = replace(d, item1)
    item1 = replace(c, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var b = null
    var c = null
    var d = null
    var e = null
    var f = null
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        b = if (iter1.hasNext()) iter1.next() else null
        if (b == null) {
            break
        }
        c = if (iter1.hasNext()) iter1.next() else null
        if (c == null) {
            break
        }
        d = if (iter1.hasNext()) iter1.next() else null
        if (d == null) {
            break
        }
        e = if (iter1.hasNext()) iter1.next() else null
        if (e == null) {
            break
        }
        f = if (iter1.hasNext()) iter1.next() else null
        if (f == null) {
            break
        }
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(b!!, c!!, d!!, e!!, f!!, g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = b
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = c
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = d
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = e
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = f
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var b = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var c = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var d = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var e = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var f = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var g = this[5] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[6] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[7] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[8] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[9] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[10] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    item1 = replace(f, item1)
    item1 = replace(e, item1)
    item1 = replace(d, item1)
    item1 = replace(c, item1)
    item1 = replace(b, item1)
    drop(item1)
}

public fun <A, I> tupleCollectCollectFromIterAAAAAAAAAAAA(iter: I, buf: List<A>): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    var a = null
    var b = null
    var c = null
    var d = null
    var e = null
    var f = null
    var g = null
    var h = null
    var i = null
    var j = null
    var k = null
    var l = null
    while (true) {
        a = if (iter1.hasNext()) iter1.next() else null
        if (a == null) {
            break
        }
        b = if (iter1.hasNext()) iter1.next() else null
        if (b == null) {
            break
        }
        c = if (iter1.hasNext()) iter1.next() else null
        if (c == null) {
            break
        }
        d = if (iter1.hasNext()) iter1.next() else null
        if (d == null) {
            break
        }
        e = if (iter1.hasNext()) iter1.next() else null
        if (e == null) {
            break
        }
        f = if (iter1.hasNext()) iter1.next() else null
        if (f == null) {
            break
        }
        g = if (iter1.hasNext()) iter1.next() else null
        if (g == null) {
            break
        }
        h = if (iter1.hasNext()) iter1.next() else null
        if (h == null) {
            break
        }
        i = if (iter1.hasNext()) iter1.next() else null
        if (i == null) {
            break
        }
        j = if (iter1.hasNext()) iter1.next() else null
        if (j == null) {
            break
        }
        k = if (iter1.hasNext()) iter1.next() else null
        if (k == null) {
            break
        }
        l = if (iter1.hasNext()) iter1.next() else null
        if (l == null) {
            break
        }
        return listOf(a!!, b!!, c!!, d!!, e!!, f!!, g!!, h!!, i!!, j!!, k!!, l!!)
    }
    var i1 = 0
    val s = buf.asMut()
    if (i1 < s.len()) {
        s[i1] = a
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = b
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = c
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = d
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = e
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = f
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = g
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = h
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = i1
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = j
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = k
        i1 += 1
    }
    if (i1 < s.len()) {
        s[i1] = l
        i1 += 1
    }
    return null
}

public fun <A, I> tupleCollectCollectFromIterNoBufAAAAAAAAAAAA(iter: I): List<Any?>? where I : Iterable<A> {
    val iter1 = iter.iterator()
    return listOf((if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null), (if (iter1.hasNext()) iter1.next() else null ?: return null))
}

public fun tupleCollectNumItemsAAAAAAAAAAAA(): Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0

public fun <A> List<Any?>.leftShiftPushFromAAAAAAAAAAAA(item: A) {
    var item1 = item
    @Suppress("UNCHECKED_CAST")
    var a = this[0] as A
    @Suppress("UNCHECKED_CAST")
    var b = this[1] as A
    @Suppress("UNCHECKED_CAST")
    var c = this[2] as A
    @Suppress("UNCHECKED_CAST")
    var d = this[3] as A
    @Suppress("UNCHECKED_CAST")
    var e = this[4] as A
    @Suppress("UNCHECKED_CAST")
    var f = this[5] as A
    @Suppress("UNCHECKED_CAST")
    var g = this[6] as A
    @Suppress("UNCHECKED_CAST")
    var h = this[7] as A
    @Suppress("UNCHECKED_CAST")
    var i = this[8] as A
    @Suppress("UNCHECKED_CAST")
    var j = this[9] as A
    @Suppress("UNCHECKED_CAST")
    var k = this[10] as A
    @Suppress("UNCHECKED_CAST")
    var l = this[11] as A
    item1 = replace(l, item1)
    item1 = replace(k, item1)
    item1 = replace(j, item1)
    item1 = replace(i, item1)
    item1 = replace(h, item1)
    item1 = replace(g, item1)
    item1 = replace(f, item1)
    item1 = replace(e, item1)
    item1 = replace(d, item1)
    item1 = replace(c, item1)
    item1 = replace(b, item1)
    item1 = replace(a, item1)
    drop(item1)
}
