// port-lint: source lazy_buffer.rs
package io.github.kotlinmania.itertools.lazybuffer

import io.github.kotlinmania.itertools.combinations.len
import io.github.kotlinmania.itertools.sizehint.SizeHint
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

public open class LazyBuffer<I : Iterator<Item>, Item> internal constructor(
    itCtorArg: Fuse<I>,
    bufferCtorArg: Vec<Item, Global>,
) {
    public var it: Fuse<I> = itCtorArg
        internal set

    public var buffer: Vec<Item, Global> = bufferCtorArg
        internal set

    public open fun clone(): LazyBuffer<I, Item> = LazyBuffer(it, buffer)

    public open fun len(): Int = this.buffer.len()

    public open fun sizeHint(): SizeHint = addScalar(this.it.sizeHint(), this.len())

    public open fun count(): Int = this.len() + this.it.count()

    public open fun getNext(): Boolean =
        when (val matchVal = this.it.next()) {
            null -> {
                false
            }
            else -> {
                val x = matchVal
                this.buffer.push(x)
                true
            }
        }

    public open fun prefill(len: Int) {
        val bufferLen = this.buffer.len()
        if (len > bufferLen) {
            val delta = len - bufferLen
            this.buffer.extend(this.it.byRef().take(delta))
        }
    }

    public open fun getAt(indices: List<Int>): Vec<Item, Global> = Vec.from(indices.map({ i -> this.buffer.get(i).clone() }).toList())

    public open fun getArray(indices: IntArray, k: Int = indices.size): List<Item> = indices.map({ i -> this.buffer.get(i).clone() })

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            it: Fuse<I>,
            buffer: Vec<Item, Global>,
        ): LazyBuffer<I, Item> = LazyBuffer<I, Item>(
            itCtorArg = it,
            bufferCtorArg = buffer,
        )

        public fun <Item, I> new(it: I): LazyBuffer<I, Item> where I : Iterator<Item> = LazyBuffer(it = it.fuse(), buffer = Vec.new())
    }
}

public fun <Item, I, J> LazyBuffer<I, Item>.index(index: J): Output where I : Iterator<Item> = this.buffer.index(index)
