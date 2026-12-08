// port-lint: source powerset.rs
package io.github.kotlinmania.itertools.powerset

import io.github.kotlinmania.itertools.adaptors.checkedBinomial
import io.github.kotlinmania.itertools.combinations.Combinations
import io.github.kotlinmania.itertools.combinations.combinations
import io.github.kotlinmania.itertools.combinations.next
import io.github.kotlinmania.itertools.combinations.reset
import io.github.kotlinmania.itertools.combinations.sizeHint
import io.github.kotlinmania.itertools.sizehint.SizeHint
import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.TransparentTypeLayout
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.allocateNativeCell
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * An iterator to iterate through the powerset of the elements from an iterator.
 *
 * See [`powerset`](Itertools.powerset) for more
 * information.
 */
public open class Powerset<I : Iterator<Item>, Item> internal constructor(
    public val fieldStorage: MutPtr,
    public val fieldLayout: TypeLayout<Combinations<I>> = UnresolvedTypeLayout(),
) : Iterable<Vec<Item, Global>> {
    override fun iterator(): Iterator<Vec<Item, Global>> = object : AbstractIterator<Vec<Item, Global>>() {
        override fun computeNext() {
            when (val v = this@Powerset.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public var combs: Combinations<I>
        get() = fieldLayout.readNative(fieldStorage.rawAddress)
        internal set(value) { fieldLayout.writeNative(fieldStorage.rawAddress, value) }

    internal constructor(combs: Combinations<I>, fieldLayout: TypeLayout<Combinations<I>> = UnresolvedTypeLayout()) : this(allocateNativeCell(combs, fieldLayout), fieldLayout)

    public fun pointerLayout(): TypeLayout<Powerset<I, Item>> = TransparentTypeLayout(fieldLayout, { ptr, layout -> Powerset<I, Item>(ptr, layout) }, { it.combs })

    public open fun clone(): Powerset<I, Item> = Powerset(combs = this.combs.clone(), fieldLayout = this.fieldLayout)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Powerset").field("combs", this.combs).finish(); Result.Ok<Unit, Error>(Unit) }

    /**
     * Returns true if `k` has been incremented, false otherwise.
     */
    public open fun incrementK(): Boolean =
        if (this.combs.k() < this.combs.n() || this.combs.k() == 0) {
            this.combs.reset(this.combs.k() + 1)
            true
        } else {
            false
        }

    public open fun next(): Vec<Item, Global>? =
        when (val matchVal = this.combs.next()) {
            null -> {
                if (this.incrementK()) {
                    this.combs.next()
                } else {
                    null
                }
            }
            else -> {
                val elt = matchVal
                elt
            }
        }

    public open fun nth(n: Int): Vec<Item, Global>? {
        var n1 = n
        while (true) {
            run {
                val matchVal = this.combs.tryNth(n1)
                when (matchVal) { is Result.Ok -> {
                    val item = matchVal.okValue()
                    return item
                }; is Result.Err -> {
                    val steps = matchVal.errValue()
                    if (!this.incrementK()) {
                        return null
                    }
                    n1 -= steps
                } }
            }
        }
    }

    public open fun sizeHint(): SizeHint {
        val k = this.combs.k()
        // Total bounds for source iterator.
        val (nMin, nMax) = this.combs.src().sizeHint()
        val low = (remainingFor(nMin, k) ?: Int.MAX_VALUE)
        val upp = nMax.andThen({ n -> remainingFor(n, k) })
        return add(this.combs.sizeHint(), Pair(low, upp))
    }

    public open fun count(): Int {
        val k = this.combs.k()
        val (n, combsCount) = this.combs.nAndCount()
        return combsCount + remainingFor(n, k)!!
    }

    public open fun <B> fold(init: B, f: (B, Vec<Item, Global>) -> B): B {
        var init1 = init
        val it = this.combs
        if (it.k() == 0) {
            init1 = it.byRef().fold(init1, f)
            it.reset(1)
        }
        init1 = it.byRef().fold(init1, f)
        // n is now known for sure because k >= 1 and all k-combinations have been generated.
        for (k in it.k() + 1..it.n()) {
            it.reset(k)
            init1 = it.byRef().fold(init1, f)
        }
        return init1
    }

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(combs: Combinations<I>, fieldLayout: TypeLayout<Combinations<I>> = UnresolvedTypeLayout()): Powerset<I, Item> = Powerset<I, Item>(combs, fieldLayout)

        public fun <I : Iterator<Item>, Item> fromFieldStorage(fieldStorage: MutPtr, fieldLayout: TypeLayout<Combinations<I>> = UnresolvedTypeLayout()): Powerset<I, Item> = Powerset<I, Item>(fieldStorage, fieldLayout)
    }
}

/**
 * Create a new `Powerset` from a clonable iterator.
 */
public fun <Item, I> powerset(src: I): Powerset<I, Item> where I : Iterator<Item> = Powerset(combs = combinations(src, 0), fieldLayout = UnresolvedTypeLayout<Combinations<I>>())

internal fun remainingFor(n: Int, k: Int): Int? {
    return (k + 1..n).tryFold(0, closure@{ sum, i -> sum.checkedAdd((checkedBinomial(n, i) ?: return@closure null)) })
}
