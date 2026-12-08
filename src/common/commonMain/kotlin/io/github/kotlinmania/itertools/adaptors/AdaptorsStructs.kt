package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.sizehint.SizeHint
import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.itertools.sizehint.min
import io.github.kotlinmania.itertools.sizehint.mul
import io.github.kotlinmania.itertools.sizehint.mulScalar
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.adapters.enumerate.Enumerate
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.option.Option
import io.github.kotlinmania.rustlang.core.result.Result

public typealias CurrTuple<A> = Pair<A, A>

/**
 * An iterator adaptor that alternates elements from two iterators until both
 * run out.
 *
 * This iterator is *fused*.
 *
 * See [`interleave`](Itertools.interleave) for more information.
 */
public open class Interleave<I, J>(
    public var i: Fuse<I>,
    public var j: Fuse<J>,
    public var nextComingFromJ: Boolean,
) : Iterable<Item> {
    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@Interleave.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): Interleave<I, J> = Interleave(i, j, nextComingFromJ)

    public open fun next(): Item? {
        this.nextComingFromJ = !this.nextComingFromJ
        return if (this.nextComingFromJ) {
            when (val matchVal = this.i.next()) {
                null -> this.j.next()
                else -> {
                    val r = matchVal
                    r
                }
            }
        } else {
            when (val matchVal1 = this.j.next()) {
                null -> this.i.next()
                else -> {
                    val r1 = matchVal1
                    r1
                }
            }
        }
    }

    public open fun sizeHint(): Pair<Int, Int?> = add(this.i.sizeHint(), this.j.sizeHint())

    public open fun <B> fold(init: B, f: (B, Item) -> B): B {
        var init1 = init
        var i = this.i
        var j = this.j
        val nextComingFromJ = this.nextComingFromJ
        if (nextComingFromJ) {
            when (val matchVal = j.next()) {
                null -> { return i.fold(init1, f) }
                else -> {
                    val y = matchVal
                    init1 = f(init1, y)
                }
            }
        }
        val res =
            i.tryFold(init1, { accInit, x ->
                var acc = accInit
                acc = f(acc, x)
                when (val matchVal1 = j.next()) {
                    null -> Result.Err(acc)
                    else -> {
                        val y1 = matchVal1
                        Result.Ok(f(acc, y1))
                    }
                }
            })
        return when (res) { is Result.Ok -> {
            val acc = res.okValue()
            j.fold(acc, f)
        }; is Result.Err -> {
            val acc1 = res.errValue()
            i.fold(acc1, f)
        } }
    }

    public companion object
}

/**
 * An iterator adaptor that alternates elements from the two iterators until
 * one of them runs out.
 *
 * This iterator is *fused*.
 *
 * See [`interleaveShortest`](Itertools.interleaveShortest)
 * for more information.
 */
public open class InterleaveShortest<I, J, Item>(
    public var i: I,
    public var j: J,
    public var nextComingFromJ: Boolean,
) : Iterable<Item> where I : Iterator<Item>, J : Iterator<Item> {
    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@InterleaveShortest.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): InterleaveShortest<I, J, Item> = InterleaveShortest(i, j, nextComingFromJ)

    public open fun next(): Item? {
        val e =
            if (this.nextComingFromJ) {
                if (this.j.hasNext()) this.j.next() else null
            } else {
                if (this.i.hasNext()) this.i.next() else null
            }
        if (e != null) {
            this.nextComingFromJ = !this.nextComingFromJ
        }
        return e
    }

    public open fun sizeHint(): Pair<Int, Int?> {
        val (currHint, nextHint) = run {
            val iHint = Pair(0, null)
            val jHint = Pair(0, null)
            if (this.nextComingFromJ) {
                Pair(jHint, iHint)
            } else {
                Pair(iHint, jHint)
            }
        }
        val (currLower, currUpper) = currHint
        val (nextLower, nextUpper) = nextHint
        val (combinedLower, combinedUpper) = mulScalar(min(currHint, nextHint), 2)
        val lower =
            if (currLower > nextLower) {
                combinedLower + 1
            } else {
                combinedLower
            }
        val upper = run {
            val extraElem =
                run {
                    val matchVal = Pair(currUpper, nextUpper)
                    when {
                        matchVal.second == null -> false
                        matchVal.first == null && matchVal.second != null -> true
                        else -> {
                            val currMax = matchVal.first!!
                            val nextMax = matchVal.second!!
                            currMax > nextMax
                        }
                    }
                }
            if (extraElem) {
                combinedUpper.andThen({ x -> x.checkedAdd(1) })
            } else {
                combinedUpper
            }
        }
        return Pair(lower, upper)
    }

    public open fun <B> fold(init: B, f: (B, Item) -> B): B {
        var init1 = init
        var i = this.i
        var j = this.j
        val nextComingFromJ = this.nextComingFromJ
        if (nextComingFromJ) {
            when (val matchVal = if (j.hasNext()) j.next() else null) {
                null -> { return init1 }
                else -> {
                    val y = matchVal
                    init1 = f(init1, y)
                }
            }
        }
        val res =
            i.tryFold(init1, { accInit, x ->
                var acc = accInit
                acc = f(acc, x)
                when (val matchVal1 = if (j.hasNext()) j.next() else null) {
                    null -> Result.Err(acc)
                    else -> {
                        val y1 = matchVal1
                        Result.Ok(f(acc, y1))
                    }
                }
            })
        return when (res) { is Result.Ok -> {
            val value = res.okValue()
            value
        }; is Result.Err -> {
            val value1 = res.errValue()
            value1
        } }
    }

    public companion object
}

/**
 * An iterator adaptor that allows putting back a single
 * item to the front of the iterator.
 *
 * Iterator element type is `I.Item`.
 */
public open class PutBack<I, Item>(
    public var top: Item?,
    public var iter: I,
) : Iterable<Item> where I : Iterator<Item> {
    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@PutBack.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): PutBack<I, Item> = PutBack(top, iter)

    /**
     * put back value `value` (builder method)
     */
    public open fun withValue(value: Item): PutBack<I, Item> {
        this.putBack(value)
        return this
    }

    /**
     * Split the `PutBack` into its parts.
     */
    public open fun intoParts(): Pair<Item?, I> {
        val top = this.top
        val iter = this.iter
        return Pair(top, iter)
    }

    /**
     * Put back a single value to the front of the iterator.
     *
     * If a value is already in the put back slot, it is returned.
     */
    public open fun putBack(x: Item): Item? = this.top.replace(x)

    public open fun next(): Item? =
        when (val matchVal = this.top) {
            null -> if (this.iter.hasNext()) this.iter.next() else null
            else -> {
                var some = matchVal
                some.take()
            }
        }

    public open fun sizeHint(): Pair<Int, Int?> {
        // Not ExactSizeIterator because size may be larger than Int
        return addScalar(Pair(0, null), (if (this.top != null) 1 else 0))
    }

    public open fun count(): Int = this.iter.count() + ((if (this.top != null) 1 else 0))

    public open fun last(): Item? = (this.iter.last() ?: this.top)

    public open fun nth(n: Int): Item? =
        when (val matchVal = this.top) {
            null -> this.iter.nth(n)
            else -> {
                var some = matchVal
                if (n == 0) {
                    some.take()
                } else {
                    some = null
                    this.iter.nth(n - 1)
                }
            }
        }

    public open fun all(f: (Item) -> Boolean): Boolean {
        when (val matchVal = this.top.also { this.top = null }) {
            null -> {}
            else -> {
                val elt = matchVal
                if (!f(elt)) {
                    return false
                }
            }
        }
        return this.iter.all(f)
    }

    public open fun <Acc> fold(init: Acc, f: (Acc, Item) -> Acc): Acc {
        var accum = init
        when (val matchVal = this.top.also { this.top = null }) {
            null -> {}
            else -> {
                val elt = matchVal
                accum = f(accum, elt)
            }
        }
        return this.iter.fold(accum, f)
    }

    public companion object
}

/**
 * An iterator adaptor that iterates over the cartesian product of
 * the element sets of two iterators `I` and `J`.
 *
 * Iterator element type is `(I.Item, J.Item)`.
 *
 * See [`cartesianProduct`](Itertools.cartesianProduct) for more information.
 */
public open class Product<I, J, Item> internal constructor(
    public var a: I,
    aCurCtorArg: Option<Item?>,
    public var b: J,
    public var bOrig: J,
) : Iterable<Pair<Item, Item>> where I : Iterator<Item> {
    /**
     * `aCur` is `None` while no item have been taken out of `a` (at definition).
     * Then `aCur` will be `Some(Some(item))` until `a` is exhausted,
     * in which case `aCur` will be `Some(None)`.
     */
    public var aCur: Option<Item?> = aCurCtorArg
        internal set

    override fun iterator(): Iterator<Pair<Item, Item>> = object : AbstractIterator<Pair<Item, Item>>() {
        override fun computeNext() {
            when (val v = this@Product.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): Product<I, J, Item> = Product(a, aCur, b, bOrig)

    public open fun next(): Pair<ItemI, ItemJ>? {
        val a = this.a
        val aCur = this.aCur
        val b = this.b
        val bOrig = this.bOrig
        val eltB =
            when (val matchVal = if (b.hasNext()) b.next() else null) {
                null -> {
                    b = bOrig.clone()
                    when (val matchVal1 = if (b.hasNext()) b.next() else null) {
                        null -> { return null }
                        else -> {
                            val x = matchVal1
                            aCur = Option.Some<ItemI?>(if (a.hasNext()) a.next() else null)
                            x
                        }
                    }
                }
                else -> {
                    val x1 = matchVal
                    x1
                }
            }
        return aCur.getOrInsertWith({ if (a.hasNext()) a.next() else null })?.let({ a1 -> Pair(a1.clone(), eltB) })
    }

    public open fun sizeHint(): Pair<Int, Int?> {
        // Not ExactSizeIterator because size may be larger than Int
        // Compute a * bOrig + b for both lower and upper bound
        var sh = mul(Pair(0, null), Pair(0, null))
        if (run {
            val matchVal = this.aCur
            when {
                matchVal is Option.Some && matchVal.value != null -> true
                else -> false
            }
        }) {
            sh = add(sh, Pair(0, null))
        }
        return sh
    }

    public open fun <Acc> fold(accum: Acc, f: (Acc, Pair<ItemI, ItemJ>) -> Acc): Acc {
        var accum1 = accum
        // use a split loop to handle the loose aCur as well as avoiding to
        // clone bOrig at the end.
        var a = this.a
        val aCur = this.aCur
        var b = this.b
        val bOrig = this.bOrig
        when (val matchVal = aCur.unwrapOrElse({ if (a.hasNext()) a.next() else null })) {
            null -> {}
            else -> {
                var eltA = matchVal
                while (true) {
                    accum1 = b.fold(accum1, { acc, elt -> f(acc, Pair(eltA.clone(), elt)) })
                    // we can only continue iterating a if we had a first element;
                    when (val matchVal1 = if (a.hasNext()) a.next() else null) {
                        null -> {
                            break
                        }
                        else -> {
                            val nextEltA = matchVal1
                            b = bOrig.clone()
                            eltA = nextEltA
                        }
                    }
                }
            }
        }
        return accum1
    }

    public companion object {
        public operator fun <I, J, Item> invoke(
            a: I,
            aCur: Option<Item?>,
            b: J,
            bOrig: J,
        ): Product<I, J, Item> where I : Iterator<Item> = Product<I, J, Item>(
            a = a,
            aCurCtorArg = aCur,
            b = b,
            bOrig = bOrig,
        )
    }
}

/**
 * A “meta iterator adaptor”. Its closure receives a reference to the iterator
 * and may pick off as many elements as it likes, to produce the next iterator element.
 *
 * Iterator element type is `X` if the return type of `F` is `Option<X>`.
 *
 * See [`batching`](Itertools.batching) for more information.
 */
public open class Batching<I, F>(
    public var f: F,
    public var iter: I,
) {
    public open fun clone(): Batching<I, F> = Batching(f, iter)

    // This snippet generates the twelve `implTupleCombination` invocations:
    // use core.iter;
    // use itertools.Itertools;
    //
    // for i in 2..=12 (
    // println("implTupleCombination(Tuple(arity)Combination Tuple(prev)Combination; (idents));",
    // arity = i,
    // prev = i - 1,
    // idents = (`a`..'z').take(i - 1).join(" "),
    // );
    // )
    // It could probably be replaced by a bit more macro cleverness.
    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Batching").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <Item, B, I> (Batching<I, (I) -> B?>).next(): B? where I : Iterator<Item> = (this.f)(this.iter)

/**
 * An iterator adaptor that borrows from a `Clone`-able iterator
 * to only pick off elements while the predicate returns `true`.
 *
 * See [`takeWhileRef`](Itertools.takeWhileRef) for more information.
 */
public open class TakeWhileRef<I, F>(
    public var iter: I,
    public var f: F,
) {
    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "TakeWhileRef").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <Item, I> (TakeWhileRef<I, (Item) -> Boolean>).next(): Item? where I : Iterator<Item> {
    val old = this.iter.clone()
    return when (val matchVal = if (this.iter.hasNext()) this.iter.next() else null) {
        null -> null
        else -> {
            val elt = matchVal
            if ((this.f)(elt)) {
                elt
            } else {
                this.iter = old
                null
            }
        }
    }
}

public fun <Item, I> (TakeWhileRef<I, (Item) -> Boolean>).sizeHint(): Pair<Int, Int?> where I : Iterator<Item> = Pair(0, Pair(0, null).second)

/**
 * An iterator adaptor that filters `Option<A>` iterator elements
 * and produces `A`. Stops on the first `None` encountered.
 *
 * See [`whileSome`](Itertools.whileSome) for more information.
 */
public open class WhileSome<I>(
    public var iter: I,
) {
    public open fun clone(): WhileSome<I> = WhileSome(iter)

    public companion object
}

public fun <I, A> WhileSome<I>.next(): A? where I : Iterator<A?> =
    run {
        val matchVal = if (this.iter.hasNext()) this.iter.next() else null
        when {
            matchVal == null -> null
            matchVal is Option.Some<*> && (matchVal as Option.Some<*>).value == null -> null
            else -> {
                val elt = matchVal
                elt
            }
        }
    }

public fun <I, A> WhileSome<I>.sizeHint(): Pair<Int, Int?> where I : Iterator<A?> = Pair(0, Pair(0, null).second)

public fun <I, A, B> WhileSome<I>.fold(acc: B, f: (B, A) -> B): B where I : Iterator<A?> {
    val res =
        this.iter.tryFold(acc, { acc1, item -> when (item) {
            null -> Result.Err(acc1)
            else -> {
                val item1 = item
                Result.Ok(f(acc1, item1))
            }
        } })
    return when (res) { is Result.Ok -> {
        val value = res.okValue()
        value
    }; is Result.Err -> {
        val value1 = res.errValue()
        value1
    } }
}

/**
 * An iterator to iterate through all combinations in a `Clone`-able iterator that produces tuples
 * of a specific size.
 *
 * See [`tupleCombinations`](Itertools.tupleCombinations) for more
 * information.
 */
public open class TupleCombinations<I, T, Item, Combination> internal constructor(
    public var iter: Combination,
    miCtorArg: PhantomData<I>,
) where I : Iterator<Item> {
    public var mi: PhantomData<I> = miCtorArg
        internal set

    public open fun clone(): TupleCombinations<I, T, Item, Combination> = TupleCombinations(iter, mi)

    public companion object {
        public operator fun <I, T, Item, Combination> invoke(
            iter: Combination,
            mi: PhantomData<I>,
        ): TupleCombinations<I, T, Item, Combination> where I : Iterator<Item> = TupleCombinations<I, T, Item, Combination>(
            iter = iter,
            miCtorArg = mi,
        )
    }
}

public fun <Item, Combination, I, T> TupleCombinations<I, T, Item, Combination>.next(): T? where I : Iterator<Item>, Combination : Iterable<T> = this.iter.next()

public fun <Item, Combination, I, T> TupleCombinations<I, T, Item, Combination>.sizeHint(): SizeHint where I : Iterator<Item>, Combination : Iterable<T> = this.iter.sizeHint()

public fun <Item, Combination, I, T> TupleCombinations<I, T, Item, Combination>.count(): Int where I : Iterator<Item>, Combination : Iterable<T> = this.iter.count()

public fun <Item, Combination, I, T, B> TupleCombinations<I, T, Item, Combination>.fold(init: B, f: (B, T) -> B): B where I : Iterator<Item>, Combination : Iterable<T> = this.iter.fold(init, f)

public open class Tuple1Combination<I>(
    public var iter: I,
) : Iterable<Item> {
    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@Tuple1Combination.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): Tuple1Combination<I> = Tuple1Combination(iter)

    public open fun next(): Item? = (if (this.iter.hasNext()) this.iter.next() else null)?.let({ x -> x })

    public open fun sizeHint(): SizeHint = Pair(0, null)

    public open fun count(): Int = this.iter.count()

    public open fun <B> fold(init: B, f: (B, Item) -> B): B = this.iter.map({ x -> x }).fold(init, f)

    public companion object {
        public fun <I> from(iter: I): Tuple1Combination<I> = Tuple1Combination(iter = iter)
    }
}

public open class Tuple2Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple1Combination<I>,
) {
    public var c: Tuple1Combination<I> = cCtorArg
        internal set

    public open fun clone(): Tuple2Combination<I, Item> = Tuple2Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple1Combination<I>,
        ): Tuple2Combination<I, Item> = Tuple2Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple2Combination<I, Item> = Tuple2Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple1Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple2CombinationFuseI(iter: I): Tuple2Combination<Fuse<I>, Item> = fromTuple2CombinationFuseI(iter.fuse())

public fun <I, A> Tuple2Combination<I, A>.next(): Pair<A, A>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple1Combination.from(this.iter.clone())
                this.c.next()?.let({ a -> Pair(z, a) })
            })
        }
        else -> {
            val a = matchVal.first
            val z = this.item!!
            Pair(z, a)
        }
    }

public fun <I, A> Tuple2Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple2Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple2Combination<I, A>.fold(init: B, f: (B, Pair<A, A>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { a -> Pair(cloneAFn(z), a) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple1Combination<I> = Tuple1Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple3Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple2Combination<I, Item>,
) {
    public var c: Tuple2Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple3Combination<I, Item> = Tuple3Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple2Combination<I, Item>,
        ): Tuple3Combination<I, Item> = Tuple3Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple3Combination<I, Item> = Tuple3Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple2Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple3CombinationFuseI(iter: I): Tuple3Combination<Fuse<I>, Item> = fromTuple3CombinationFuseI(iter.fuse())

public fun <I, A> Tuple3Combination<I, A>.next(): Triple<A, A, A>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple2Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b) -> Triple(z, a, b) })
            })
        }
        else -> {
            val a = matchVal.first
            val b = matchVal.second
            val z = this.item!!
            Triple(z, a, b)
        }
    }

public fun <I, A> Tuple3Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple3Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple3Combination<I, A>.fold(init: B, f: (B, Triple<A, A, A>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b) -> Triple(cloneAFn(z), a, b) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple2Combination<I, A> = Tuple2Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple4Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple3Combination<I, Item>,
) {
    public var c: Tuple3Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple4Combination<I, Item> = Tuple4Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple3Combination<I, Item>,
        ): Tuple4Combination<I, Item> = Tuple4Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple4Combination<I, Item> = Tuple4Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple3Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple4CombinationFuseI(iter: I): Tuple4Combination<Fuse<I>, Item> = fromTuple4CombinationFuseI(iter.fuse())

public fun <I, A> Tuple4Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple3Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c) -> listOf(z, a, b, c) })
            })
        }
        else -> {
            val a = matchVal.first
            val b = matchVal.second
            val c = matchVal.third
            val z = this.item!!
            listOf(z, a, b, c)
        }
    }

public fun <I, A> Tuple4Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple4Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple4Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c) -> listOf(cloneAFn(z), a, b, c) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple3Combination<I, A> = Tuple3Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple5Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple4Combination<I, Item>,
) {
    public var c: Tuple4Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple5Combination<I, Item> = Tuple5Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple4Combination<I, Item>,
        ): Tuple5Combination<I, Item> = Tuple5Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple5Combination<I, Item> = Tuple5Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple4Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple5CombinationFuseI(iter: I): Tuple5Combination<Fuse<I>, Item> = fromTuple5CombinationFuseI(iter.fuse())

public fun <I, A> Tuple5Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple4Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d) -> listOf(z, a, b, c, d) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val z = this.item!!
            listOf(z, a, b, c, d)
        }
    }

public fun <I, A> Tuple5Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple5Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple5Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d) -> listOf(cloneAFn(z), a, b, c, d) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple4Combination<I, A> = Tuple4Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple6Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple5Combination<I, Item>,
) {
    public var c: Tuple5Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple6Combination<I, Item> = Tuple6Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple5Combination<I, Item>,
        ): Tuple6Combination<I, Item> = Tuple6Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple6Combination<I, Item> = Tuple6Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple5Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple6CombinationFuseI(iter: I): Tuple6Combination<Fuse<I>, Item> = fromTuple6CombinationFuseI(iter.fuse())

public fun <I, A> Tuple6Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple5Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e) -> listOf(z, a, b, c, d, e) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val z = this.item!!
            listOf(z, a, b, c, d, e)
        }
    }

public fun <I, A> Tuple6Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple6Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple6Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e) -> listOf(cloneAFn(z), a, b, c, d, e) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple5Combination<I, A> = Tuple5Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple7Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple6Combination<I, Item>,
) {
    public var c: Tuple6Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple7Combination<I, Item> = Tuple7Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple6Combination<I, Item>,
        ): Tuple7Combination<I, Item> = Tuple7Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple7Combination<I, Item> = Tuple7Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple6Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple7CombinationFuseI(iter: I): Tuple7Combination<Fuse<I>, Item> = fromTuple7CombinationFuseI(iter.fuse())

public fun <I, A> Tuple7Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple6Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e, f) -> listOf(z, a, b, c, d, e, f) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val f = matchVal[5]
            val z = this.item!!
            listOf(z, a, b, c, d, e, f)
        }
    }

public fun <I, A> Tuple7Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple7Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple7Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e, f1) -> listOf(cloneAFn(z), a, b, c, d, e, f1) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple6Combination<I, A> = Tuple6Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple8Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple7Combination<I, Item>,
) {
    public var c: Tuple7Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple8Combination<I, Item> = Tuple8Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple7Combination<I, Item>,
        ): Tuple8Combination<I, Item> = Tuple8Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple8Combination<I, Item> = Tuple8Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple7Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple8CombinationFuseI(iter: I): Tuple8Combination<Fuse<I>, Item> = fromTuple8CombinationFuseI(iter.fuse())

public fun <I, A> Tuple8Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple7Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e, f, g) -> listOf(z, a, b, c, d, e, f, g) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val f = matchVal[5]
            val g = matchVal[6]
            val z = this.item!!
            listOf(z, a, b, c, d, e, f, g)
        }
    }

public fun <I, A> Tuple8Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple8Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple8Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e, f1, g) -> listOf(cloneAFn(z), a, b, c, d, e, f1, g) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple7Combination<I, A> = Tuple7Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple9Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple8Combination<I, Item>,
) {
    public var c: Tuple8Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple9Combination<I, Item> = Tuple9Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple8Combination<I, Item>,
        ): Tuple9Combination<I, Item> = Tuple9Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple9Combination<I, Item> = Tuple9Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple8Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple9CombinationFuseI(iter: I): Tuple9Combination<Fuse<I>, Item> = fromTuple9CombinationFuseI(iter.fuse())

public fun <I, A> Tuple9Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple8Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e, f, g, h) -> listOf(z, a, b, c, d, e, f, g, h) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val f = matchVal[5]
            val g = matchVal[6]
            val h = matchVal[7]
            val z = this.item!!
            listOf(z, a, b, c, d, e, f, g, h)
        }
    }

public fun <I, A> Tuple9Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple9Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple9Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e, f1, g, h) -> listOf(cloneAFn(z), a, b, c, d, e, f1, g, h) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple8Combination<I, A> = Tuple8Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple10Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple9Combination<I, Item>,
) {
    public var c: Tuple9Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple10Combination<I, Item> = Tuple10Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple9Combination<I, Item>,
        ): Tuple10Combination<I, Item> = Tuple10Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple10Combination<I, Item> = Tuple10Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple9Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple10CombinationFuseI(iter: I): Tuple10Combination<Fuse<I>, Item> = fromTuple10CombinationFuseI(iter.fuse())

public fun <I, A> Tuple10Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple9Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e, f, g, h, i) -> listOf(z, a, b, c, d, e, f, g, h, i) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val f = matchVal[5]
            val g = matchVal[6]
            val h = matchVal[7]
            val i = matchVal[8]
            val z = this.item!!
            listOf(z, a, b, c, d, e, f, g, h, i)
        }
    }

public fun <I, A> Tuple10Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple10Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple10Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e, f1, g, h, i) -> listOf(cloneAFn(z), a, b, c, d, e, f1, g, h, i) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple9Combination<I, A> = Tuple9Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple11Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple10Combination<I, Item>,
) {
    public var c: Tuple10Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple11Combination<I, Item> = Tuple11Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple10Combination<I, Item>,
        ): Tuple11Combination<I, Item> = Tuple11Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple11Combination<I, Item> = Tuple11Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple10Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple11CombinationFuseI(iter: I): Tuple11Combination<Fuse<I>, Item> = fromTuple11CombinationFuseI(iter.fuse())

public fun <I, A> Tuple11Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple10Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e, f, g, h, i, j) -> listOf(z, a, b, c, d, e, f, g, h, i, j) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val f = matchVal[5]
            val g = matchVal[6]
            val h = matchVal[7]
            val i = matchVal[8]
            val j = matchVal[9]
            val z = this.item!!
            listOf(z, a, b, c, d, e, f, g, h, i, j)
        }
    }

public fun <I, A> Tuple11Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple11Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple11Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e, f1, g, h, i, j) -> listOf(cloneAFn(z), a, b, c, d, e, f1, g, h, i, j) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple10Combination<I, A> = Tuple10Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

public open class Tuple12Combination<I : Iterator<Item>, Item> internal constructor(
    public var item: Item?,
    public var iter: I,
    cCtorArg: Tuple11Combination<I, Item>,
) {
    public var c: Tuple11Combination<I, Item> = cCtorArg
        internal set

    public open fun clone(): Tuple12Combination<I, Item> = Tuple12Combination(item, iter, c)

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            item: Item?,
            iter: I,
            c: Tuple11Combination<I, Item>,
        ): Tuple12Combination<I, Item> = Tuple12Combination<I, Item>(
            item = item,
            iter = iter,
            cCtorArg = c,
        )

        public fun <Item, I : Iterator<Item>> from(iter: I, cloneIFn: (I) -> I = { it }): Tuple12Combination<I, Item> = Tuple12Combination(item = if (iter.hasNext()) iter.next() else null, iter = cloneIFn(iter), c = Tuple11Combination.from(iter))
    }
}

public fun <Item, I : Iterator<Item>> fromTuple12CombinationFuseI(iter: I): Tuple12Combination<Fuse<I>, Item> = fromTuple12CombinationFuseI(iter.fuse())

public fun <I, A> Tuple12Combination<I, A>.next(): List<Any?>? where I : Iterator<A> =
    when (val matchVal = this.c.next()) {
        null -> {
            this.item = if (this.iter.hasNext()) this.iter.next() else null
            this.item?.let({ z ->
                this.c = Tuple11Combination.from(this.iter.clone())
                this.c.next()?.let({ (a, b, c, d, e, f, g, h, i, j, k) -> listOf(z, a, b, c, d, e, f, g, h, i, j, k) })
            })
        }
        else -> {
            val a = matchVal[0]
            val b = matchVal[1]
            val c = matchVal[2]
            val d = matchVal[3]
            val e = matchVal[4]
            val f = matchVal[5]
            val g = matchVal[6]
            val h = matchVal[7]
            val i = matchVal[8]
            val j = matchVal[9]
            val k = matchVal[10]
            val z = this.item!!
            listOf(z, a, b, c, d, e, f, g, h, i, j, k)
        }
    }

public fun <I, A> Tuple12Combination<I, A>.sizeHint(): SizeHint where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    var (nMin, nMax) = Pair(0, null)
    nMin = (checkedBinomial(nMin, K) ?: Int.MAX_VALUE)
    nMax = nMax.andThen({ n -> checkedBinomial(n, K) })
    return add(this.c.sizeHint(), Pair(nMin, nMax))
}

public fun <I, A> Tuple12Combination<I, A>.count(): Int where I : Iterator<A> {
    val K: Int = 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 1 + 0
    val n = this.iter.count()
    return checkedBinomial(n, K)!! + this.c.count()
}

public fun <I, A, B> Tuple12Combination<I, A>.fold(init: B, f: (B, List<Any?>) -> B): B where I : Iterator<A> {
    var init1 = init
    fun <A> mapFn(z: A, cloneAFn: (A) -> A = { it }): (PrevTuple<A>) -> CurrTuple<A> = { (a, b, c, d, e, f1, g, h, i, j, k) -> listOf(cloneAFn(z), a, b, c, d, e, f1, g, h, i, j, k) }
    val c = this.c
    val item = this.item
    var iter = this.iter
    when (val matchVal = item) {
        null -> {}
        else -> {
            val z = matchVal
            init1 = c.map(mapFn<A>(z)).fold(init1, f)
        }
    }
    while (true) {
        val matchVal1 = if (iter.hasNext()) iter.next() else null
        if (matchVal1 == null) break
        val z1 = matchVal1
        val c1: Tuple11Combination<I, A> = Tuple11Combination.from(iter.clone())
        init1 = c1.map(mapFn<A>(z1)).fold(init1, f)
    }
    return init1
}

/**
 * An iterator adapter to filter values within a nested `Result.Ok`.
 *
 * See [`filterOk`](Itertools.filterOk) for more information.
 */
public open class FilterOk<I, F>(
    public var iter: I,
    public var f: F,
) {
    public open fun clone(): FilterOk<I, F> = FilterOk(iter, f)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "FilterOk").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <I, T, E> (FilterOk<I, (T) -> Boolean>).next(): Result<T, E>? where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.find({ res -> when (res) { is Result.Ok -> {
        val t = res.okValue()
        f(t)
    }; is Result.Err -> {
        true
    } } })
}

public fun <I, T, E> (FilterOk<I, (T) -> Boolean>).sizeHint(): Pair<Int, Int?> where I : Iterator<Result<T, E>> = Pair(0, Pair(0, null).second)

public fun <I, T, E, Acc> (FilterOk<I, (T) -> Boolean>).fold(init: Acc, foldF: (Acc, Result<T, E>) -> Acc): Acc where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.filter({ v -> v.asRef().map(f).unwrapOr(true) }).fold(init, foldF)
}

public fun <I, T, E, C> (FilterOk<I, (T) -> Boolean>).collect(): C where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.filter({ v -> v.asRef().map(f).unwrapOr(true) }).collect()
}

public fun <I, T, E> (FilterOk<I, (T) -> Boolean>).nextBack(): Result<T, E>? where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.rfind({ res -> when (res) { is Result.Ok -> {
        val t = res.okValue()
        f(t)
    }; is Result.Err -> {
        true
    } } })
}

public fun <I, T, E, Acc> (FilterOk<I, (T) -> Boolean>).rfold(init: Acc, foldF: (Acc, Result<T, E>) -> Acc): Acc where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.filter({ v -> v.asRef().map(f).unwrapOr(true) }).rfold(init, foldF)
}

/**
 * An iterator adapter to filter and apply a transformation on values within a nested `Result.Ok`.
 *
 * See [`filterMapOk`](Itertools.filterMapOk) for more information.
 */
public open class FilterMapOk<I, F>(
    public var iter: I,
    public var f: F,
) {
    public open fun clone(): FilterMapOk<I, F> = FilterMapOk(iter, f)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "FilterMapOk").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <I, T, U, E> (FilterMapOk<I, (T) -> U?>).next(): Result<U, E>? where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.findMap({ res -> when (res) { is Result.Ok -> {
        val t = res.okValue()
        f(t)?.let({ Result.Ok(it) })
    }; is Result.Err -> {
        val e = res.errValue()
        Result.Err(e)
    } } })
}

public fun <I, T, U, E> (FilterMapOk<I, (T) -> U?>).sizeHint(): Pair<Int, Int?> where I : Iterator<Result<T, E>> = Pair(0, Pair(0, null).second)

public fun <I, T, U, E, Acc> (FilterMapOk<I, (T) -> U?>).fold(init: Acc, foldF: (Acc, Result<U, E>) -> Acc): Acc where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.mapNotNull({ v -> transposeResult(v.map(f)) }).fold(init, foldF)
}

public fun <I, T, U, E, C> (FilterMapOk<I, (T) -> U?>).collect(): C where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.mapNotNull({ v -> transposeResult(v.map(f)) }).collect()
}

public fun <I, T, U, E> (FilterMapOk<I, (T) -> U?>).nextBack(): Result<U, E>? where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.rev().findMap({ res -> when (res) { is Result.Ok -> {
        val t = res.okValue()
        f(t)?.let({ Result.Ok(it) })
    }; is Result.Err -> {
        val e = res.errValue()
        Result.Err(e)
    } } })
}

public fun <I, T, U, E, Acc> (FilterMapOk<I, (T) -> U?>).rfold(init: Acc, foldF: (Acc, Result<U, E>) -> Acc): Acc where I : Iterator<Result<T, E>> {
    val f = this.f
    return this.iter.mapNotNull({ v -> transposeResult(v.map(f)) }).rfold(init, foldF)
}

/**
 * An iterator adapter to get the positions of each element that matches a predicate.
 *
 * See [`positions`](Itertools.positions) for more information.
 */
public open class Positions<I, F>(
    public var iter: Enumerate<I>,
    public var f: F,
) {
    public open fun clone(): Positions<I, F> = Positions(iter, f)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Positions").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <Item, I> (Positions<I, (Item) -> Boolean>).next(): Int? where I : Iterator<Item> {
    val f = this.f
    return this.iter.findMap({ (count, value) -> if (f(value)) (count) else null })
}

public fun <Item, I> (Positions<I, (Item) -> Boolean>).sizeHint(): Pair<Int, Int?> where I : Iterator<Item> = Pair(0, this.iter.sizeHint().second)

public fun <Item, I, B> (Positions<I, (Item) -> Boolean>).fold(init: B, func: (B, Int) -> B): B where I : Iterator<Item> {
    val f = this.f
    return this.iter.fold(init, { accInit, (count, value) ->
        var acc = accInit
        if (f(value)) {
            acc = func(acc, count)
        }
        acc
    })
}

public fun <Item, I> (Positions<I, (Item) -> Boolean>).nextBack(): Int? where I : Iterator<Item> {
    val f = this.f
    return this.iter.byRef().rev().findMap({ (count, value) -> if (f(value)) (count) else null })
}

public fun <Item, I, B> (Positions<I, (Item) -> Boolean>).rfold(init: B, func: (B, Int) -> B): B where I : Iterator<Item> {
    val f = this.f
    return this.iter.rfold(init, { accInit, (count, value) ->
        var acc = accInit
        if (f(value)) {
            acc = func(acc, count)
        }
        acc
    })
}

/**
 * An iterator adapter to apply a mutating function to each element before yielding it.
 *
 * See [`update`](Itertools.update) for more information.
 */
public open class Update<I, F>(
    public var iter: I,
    public var f: F,
) {
    public open fun clone(): Update<I, F> = Update(iter, f)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Update").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <Item, I> (Update<I, (Item) -> Unit>).next(): Item? where I : Iterator<Item> =
    when (val matchVal = if (this.iter.hasNext()) this.iter.next() else null) {
        null -> {
            null
        }
        else -> {
            val v = matchVal
            (this.f)(v)
            v
        }
    }

public fun <Item, I> (Update<I, (Item) -> Unit>).sizeHint(): Pair<Int, Int?> where I : Iterator<Item> = Pair(0, null)

public fun <Item, I, Acc> (Update<I, (Item) -> Unit>).fold(init: Acc, g: (Acc, Item) -> Acc): Acc where I : Iterator<Item> {
    val f = this.f
    return this.iter.fold(init, { acc, v ->
        f(v)
        g(acc, v)
    })
}

// if possible, re-use inner iterator specializations in collect
public fun <Item, I, C> (Update<I, (Item) -> Unit>).collect(): C where I : Iterator<Item> {
    val f = this.f
    return this.iter.map({ v ->
        f(v)
        v
    }).collect()
}

public fun <Item, I> (Update<I, (Item) -> Unit>).nextBack(): Item? where I : Iterator<Item> =
    when (val matchVal = this.iter.nextBack()) {
        null -> {
            null
        }
        else -> {
            val v = matchVal
            (this.f)(v)
            v
        }
    }
