// port-lint: source adaptors/multi_product.rs
package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.combinations.len
import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.itertools.sizehint.mul
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.TransparentTypeLayout
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.allocateNativeCell
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.mutptr.asMut
import io.github.kotlinmania.rustlang.core.ptr.mutptr.len
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.Option.None as NotYetPopulated
import io.github.kotlinmania.Option.None as ProductEnded
import io.github.kotlinmania.Option.Some as Populated
import io.github.kotlinmania.Option.Some as ProductInProgress

/**
 * An iterator adaptor that iterates over the cartesian product of
 * multiple iterators of type `I`.
 *
 * An iterator element type is `Vec<I.Item>`.
 *
 * See [`multiCartesianProduct`](Itertools.multiCartesianProduct)
 * for more information.
 */
public open class MultiProduct<I, Item> internal constructor(
    public val fieldStorage: MutPtr,
    public val fieldLayout: TypeLayout<State<MultiProductInner<I, Item>>> = UnresolvedTypeLayout(),
) : Iterable<Vec<Item, Global>> where I : Iterator<Item> {
    public var field0: State<MultiProductInner<I, Item>>
        get() = value
        set(v) {
            value = v
        }

    override fun iterator(): Iterator<Vec<Item, Global>> = object : AbstractIterator<Vec<Item, Global>>() {
        override fun computeNext() {
            when (val v = this@MultiProduct.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public var value: State<MultiProductInner<I, Item>>
        get() = fieldLayout.readNative(fieldStorage.rawAddress)
        internal set(value) { fieldLayout.writeNative(fieldStorage.rawAddress, value) }

    internal constructor(value: State<MultiProductInner<I, Item>>, fieldLayout: TypeLayout<State<MultiProductInner<I, Item>>> = UnresolvedTypeLayout()) : this(allocateNativeCell(value, fieldLayout), fieldLayout)

    public fun pointerLayout(): TypeLayout<MultiProduct<I, Item>> = TransparentTypeLayout(fieldLayout, { ptr, layout -> MultiProduct<I, Item>(ptr, layout) }, { it.value })

    public open fun clone(): MultiProduct<I, Item> = MultiProduct<I, Item>(value, fieldLayout)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "MultiProduct").field("0", this.value).finish(); Result.Ok<Unit, Error>(Unit) }

    public open fun next(): Vec<Item, Global>? {
        // This fuses the iterator.
        val inner = (this.value.asMut() ?: return null)
        return when (val matchVal = inner.cur) {
            is Populated -> {
                val (values) = matchVal
                check(!inner.iters.isEmpty())
                // Find (from the right) a non-finished iterator and
                // reset the finished ones encountered.
                for ((iter, item) in (inner.iters.iterMut().zip(values.iterMut())).rev()) {
                    when (val matchVal1 = iter.iter.next()) {
                        null -> {
                            iter.iter = iter.iterOrig.clone()
                            // `cur` is populated so the untouched `iterOrig` can not be empty.
                            item = iter.iter.next()!!
                        }
                        else -> {
                            val new = matchVal1
                            item = new
                            return values.clone()
                        }
                    }
                }
                this.value = ProductEnded
                null
            }
            // Only the first time.
            NotYetPopulated -> {
                val next = inner.iters.iterMut().map({ i -> i.iter.next() }).collect()
                if (next == null || inner.iters.isEmpty()) {
                    // This cartesian product had at most one item to generate and now ends.
                    this.value = ProductEnded
                } else {
                    inner.cur = next
                }
                next
            }
        }
    }

    public open fun count(): Int =
        run {
            val matchVal = this.value
            when {
                matchVal == ProductEnded -> 0
                // The iterator is fresh so the count is the product of the length of each iterator:
                // - If one of them is empty, stop counting.
                // - Less `count()` calls than the general case.
                matchVal is ProductInProgress && matchVal.value.cur == NotYetPopulated -> {
                    val iters = matchVal.value.iters
                    iters.intoIter().map({ iter -> iter.iterOrig.count() }).tryFold(1, { product, count ->
                        if (count == 0) {
                            null
                        } else {
                            product * count
                        }
                    }, { wArg0: Int -> Result.fromOutput<Int, Any?>(wArg0) }, { wArg0: Result<Nothing, Any?> -> Result.fromResidual<Int, Any?>(wArg0) }).unwrapOrDefault()
                }
                // The general case.
                matchVal is ProductInProgress && matchVal.value.cur is Populated -> {
                    val iters1 = matchVal.value.iters
                    iters1.intoIter().fold(0, { accInit, iter ->
                        var acc = accInit
                        if (acc != 0) {
                            acc *= iter.iterOrig.count()
                        }
                        acc + iter.iter.count()
                    })
                }
                else -> error("unreachable")
            }
        }

    public open fun sizeHint(): Pair<Int, Int?> =
        run {
            val matchVal = this.value
            when {
                matchVal == ProductEnded -> Pair(0, 0)
                matchVal is ProductInProgress && matchVal.value.cur == NotYetPopulated -> {
                    val iters = matchVal.value.iters
                    iters.iter().map({ iter -> iter.iterOrig.sizeHint() }).fold(Pair(1, 1), ::mul)
                }
                matchVal is ProductInProgress && matchVal.value.cur is Populated -> {
                    val iters1 = matchVal.value.iters
                    run {
                        val matchVal1 = iters1
                        if (matchVal1.size >= 1) {
                            val first = matchVal1[0]
                            val tail = matchVal1.subList(1, matchVal1.size)
                            tail.iter().fold(first.iter.sizeHint(), { shInit, iter ->
                                var sh = shInit
                                sh = mul(sh, iter.iterOrig.sizeHint())
                                add(sh, iter.iter.sizeHint())
                            })
                        } else {
                            // Since it is populated, this cartesian product has started so `iters` is not empty.
                            error("unreachable")
                        }
                    }
                }
                else -> error("unreachable")
            }
        }

    public open fun last(): Vec<Item, Global>? {
        val structVal = (this.value ?: return null)
        val iters = structVal.iters
        val cur = structVal.cur
        // Collect the last item of each iterator of the product.
        return if (cur is Populated) {
            val (values) = cur
            var count = iters.len()
            val last =
                Vec.from((iters.zip(values)).map({ (i, value) ->
                    (i.iter.last() ?: run {
                        // The iterator is empty, use its current `value`.
                        count -= 1
                        value
                    })
                }).toList())
            if (count == 0) {
                // `values` was the last item.
                null
            } else {
                last
            }
        } else {
            Vec.from(iters.map({ i -> i.iter.last() }).toList())
        }
    }

    public companion object {
        public operator fun <I, Item> invoke(value: State<MultiProductInner<I, Item>>, fieldLayout: TypeLayout<State<MultiProductInner<I, Item>>> = UnresolvedTypeLayout()): MultiProduct<I, Item> where I : Iterator<Item> = MultiProduct<I, Item>(value, fieldLayout)

        public fun <I, Item> fromFieldStorage(fieldStorage: MutPtr, fieldLayout: TypeLayout<State<MultiProductInner<I, Item>>> = UnresolvedTypeLayout()): MultiProduct<I, Item> where I : Iterator<Item> = MultiProduct<I, Item>(fieldStorage, fieldLayout)
    }
}

/**
 * Internals for `MultiProduct`.
 */
public open class MultiProductInner<I, Item> internal constructor(
    itersCtorArg: Vec<MultiProductIter<I, Item>, Global>,
    curCtorArg: CurrentItems<Vec<Item, Global>>,
) where I : Iterator<Item> {
    /**
     * Holds the iterators.
     */
    public var iters: Vec<MultiProductIter<I, Item>, Global> = itersCtorArg
        internal set

    /**
     * Not populated at the beginning then it holds the current item of each iterator.
     */
    public var cur: CurrentItems<Vec<Item, Global>> = curCtorArg
        internal set

    public open fun clone(): MultiProductInner<I, Item> = MultiProductInner(iters, cur)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "MultiProductInner").field("iters", this.iters).field("cur", this.cur).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun <I, Item> invoke(
            iters: Vec<MultiProductIter<I, Item>, Global>,
            cur: CurrentItems<Vec<Item, Global>>,
        ): MultiProductInner<I, Item> where I : Iterator<Item> = MultiProductInner<I, Item>(
            itersCtorArg = iters,
            curCtorArg = cur,
        )
    }
}

/**
 * Create a new cartesian product iterator over an arbitrary number
 * of iterators of the same type.
 *
 * Iterator element is of type `Vec<H.Item.Item>`.
 */
public fun <Item, H> multiCartesianProduct(iters: H): MultiProduct<IntoIter, Item> where H : Iterator<Item> {
    val inner = MultiProductInner(iters = Vec.from(iters.map({ i -> MultiProductIter.new(i.intoIter()) }).toList()), cur = NotYetPopulated)
    return MultiProduct(ProductInProgress(inner))
}

/**
 * Holds the state of a single iterator within a `MultiProduct`.
 */
public open class MultiProductIter<I, Item>(
    public var iter: I,
    public var iterOrig: I,
) where I : Iterator<Item> {
    public open fun clone(): MultiProductIter<I, Item> = MultiProductIter(iter, iterOrig)

    public companion object {
        public fun <Item, I> new(iter: I, cloneIFn: (I) -> I = { it }): MultiProductIter<I, Item> where I : Iterator<Item> = MultiProductIter(iter = cloneIFn(iter), iterOrig = iter)
    }
}
