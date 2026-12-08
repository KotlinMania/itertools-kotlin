// port-lint: source tee.rs
package io.github.kotlinmania.itertools.tee

import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.core.cell.RefCell
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * Common buffer object for the two tee halves
 */
public open class TeeBuffer<A, I> internal constructor(
    backlogCtorArg: VecDeque<A, Global>,
    public var iter: I,
    /**
     * The owner field indicates which id should read from the backlog
     */
    public var owner: Boolean,
) {
    public var backlog: VecDeque<A, Global> = backlogCtorArg
        internal set

    public companion object {
        public operator fun <A, I> invoke(
            backlog: VecDeque<A, Global>,
            iter: I,
            owner: Boolean,
        ): TeeBuffer<A, I> = TeeBuffer<A, I>(
            backlogCtorArg = backlog,
            iter = iter,
            owner = owner,
        )
    }
}

/**
 * One half of an iterator pair where both return the same elements.
 *
 * See [`tee`](Itertools.tee) for more information.
 */
public open class Tee<I, Item> internal constructor(
    rcbufferCtorArg: RefCell<TeeBuffer<Item, I>>,
    public var id: Boolean,
) : Iterable<Item> where I : Iterator<Item> {
    public var rcbuffer: RefCell<TeeBuffer<Item, I>> = rcbufferCtorArg
        internal set

    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@Tee.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun next(): Item? {
        // .borrowMut may fail here -- but only if the user has tied some kind of weird
        // knot where the iterator refers back to itself.
        return this.rcbuffer.borrowMut().use { buffer ->
            if (buffer.owner == this.id) {
                when (val matchVal = buffer.backlog.popFront()) {
                    null -> {}
                    else -> {
                        val someElt = matchVal
                        return someElt
                    }
                }
            }
            when (val matchVal1 = if (buffer.iter.hasNext()) buffer.iter.next() else null) {
                null -> null
                else -> {
                    val elt = matchVal1
                    buffer.backlog.pushBack(elt.clone())
                    buffer.owner = !this.id
                    elt
                }
            }
        }
    }

    public open fun sizeHint(): Pair<Int, Int?> =
        this.rcbuffer.borrow().use { buffer ->
            val sh = Pair(0, null)
            if (buffer.owner == this.id) {
                val logLen = buffer.backlog.len()
                addScalar(sh, logLen)
            } else {
                sh
            }
        }

    public companion object {
        public operator fun <I, Item> invoke(
            rcbuffer: RefCell<TeeBuffer<Item, I>>,
            id: Boolean,
        ): Tee<I, Item> where I : Iterator<Item> = Tee<I, Item>(
            rcbufferCtorArg = rcbuffer,
            id = id,
        )
    }
}

public fun <Item, I> new(iter: I): Pair<Tee<I, Item>, Tee<I, Item>> where I : Iterator<Item> {
    val buffer = TeeBuffer(backlog = VecDeque.new(), iter = iter, owner = false)
    val t1 = Tee(rcbuffer = RefCell.new(buffer), id = true)
    val t2 = Tee(rcbuffer = t1.rcbuffer.clone(), id = false)
    return Pair(t1, t2)
}
