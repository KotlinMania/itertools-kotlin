// port-lint: source groupbylazy.rs
package io.github.kotlinmania.itertools.groupbylazy

import io.github.kotlinmania.itertools.combinations.len
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.collections.vecdeque.intoiter.IntoIter
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.cell.Cell
import io.github.kotlinmania.rustlang.core.cell.RefCell
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * A trait to unify `FnMut` for `ChunkBy` with the chunk key in `IntoChunks`
 */
public interface KeyFunction<A, out Key> {
    public fun callMut(arg: A): Key
}

public fun <A, K> ((A) -> K).callMut(arg: A): K = this(arg)

/**
 * `ChunkIndex` acts like the grouping key function for `IntoChunks`
 */
public open class ChunkIndex(
    public var size: Int,
    public var index: Int,
    public var key: Int,
) {
    public open fun clone(): ChunkIndex = ChunkIndex(size, index, key)

    public companion object {
        public fun new(size: Int): ChunkIndex = ChunkIndex(size = size, index = 0, key = 0)
    }
}

public fun <A> ChunkIndex.callMut(arg: A): Int {
    if (this.index == this.size) {
        this.key += 1
        this.index = 0
    }
    this.index += 1
    return this.key
}

public open class GroupInner<K, I, F, Item> internal constructor(
    public var key: F,
    public var iter: I,
    public var currentKey: K?,
    public var currentElt: Item?,
    /**
     * flag set if iterator is exhausted
     */
    public var done: Boolean,
    /**
     * Index of group we are currently buffering or visiting
     */
    public var topGroup: Int,
    /**
     * Least index for which we still have elements buffered
     */
    public var oldestBufferedGroup: Int,
    /**
     * Group index for `buffer[0]` -- the slots
     * `bottomGroup .. oldestBufferedGroup` are unused and will be erased when
     * that range is large enough.
     */
    public var bottomGroup: Int,
    bufferCtorArg: Vec<ArrayDeque<Item>, Global>,
    /**
     * index of last group iter that was dropped,
     * `Int.MAX` initially when no group was dropped
     */
    public var droppedGroup: Int,
) where I : Iterator<Item> {
    /**
     * Buffered groups, from `bottomGroup` (index 0) to `topGroup`.
     */
    public var buffer: Vec<ArrayDeque<Item>, Global> = bufferCtorArg
        internal set

    public open fun clone(): GroupInner<K, I, F, Item> = GroupInner(key, iter, currentKey, currentElt, done, topGroup, oldestBufferedGroup, bottomGroup, buffer, droppedGroup)

    /**
     * Called when a group is dropped
     */
    public open fun dropGroup(client: Int) {
        // It's only useful to track the maximal index
        if (this.droppedGroup == 0.inv() || client > this.droppedGroup) {
            this.droppedGroup = client
        }
    }

    public companion object {
        public operator fun <K, I, F, Item> invoke(
            key: F,
            iter: I,
            currentKey: K?,
            currentElt: Item?,
            done: Boolean,
            topGroup: Int,
            oldestBufferedGroup: Int,
            bottomGroup: Int,
            buffer: Vec<ArrayDeque<Item>, Global>,
            droppedGroup: Int,
        ): GroupInner<K, I, F, Item> where I : Iterator<Item> = GroupInner<K, I, F, Item>(
            key = key,
            iter = iter,
            currentKey = currentKey,
            currentElt = currentElt,
            done = done,
            topGroup = topGroup,
            oldestBufferedGroup = oldestBufferedGroup,
            bottomGroup = bottomGroup,
            bufferCtorArg = buffer,
            droppedGroup = droppedGroup,
        )
    }
}

/**
 * `client`: Index of group that requests next element
 */
public fun <Item, K, I, F> GroupInner<K, I, F, Item>.step(client: Int): Item? where I : Iterator<Item>, F : KeyFunction<Item, K> {
    //
    // println("client=(), bottomGroup=(), oldestBufferedGroup=(), topGroup=(), buffers=[()]",
    // client, self.bottomGroup, self.oldestBufferedGroup,
    // self.topGroup,
    // self.buffer.iter().map(|elt| elt.len()).format(", "));
    //
    return if (client < this.oldestBufferedGroup) {
        null
    } else if (client < this.topGroup || (client == this.topGroup && this.buffer.len() > this.topGroup - this.bottomGroup)) {
        this.lookupBuffer(client)
    } else if (this.done) {
        null
    } else if (this.topGroup == client) {
        this.stepCurrent()
    } else {
        this.stepBuffering(client)
    }
}

public fun <Item, K, I, F> GroupInner<K, I, F, Item>.lookupBuffer(client: Int): Item? where I : Iterator<Item>, F : KeyFunction<Item, K> {
    // if `bufidx` doesn't exist in self.buffer, it might be empty
    val bufidx = client - this.bottomGroup
    if (client < this.oldestBufferedGroup) {
        return null
    }
    val elt = this.buffer.getChecked(bufidx)?.let({ queue -> queue.next() })
    if (elt == null && client == this.oldestBufferedGroup) {
        // Note: VecDeque is unfortunately not zero allocation when empty,
        // so we do this job manually.
        // `bottomGroup .. oldestBufferedGroup` is unused, and if it's large enough, erase it.
        this.oldestBufferedGroup += 1
        // skip forward further empty queues too
        while ((this.buffer.getChecked(this.oldestBufferedGroup - this.bottomGroup)?.let({ buf -> buf.size == 0 }) ?: false)) {
            this.oldestBufferedGroup += 1
        }
        val nclear = this.oldestBufferedGroup - this.bottomGroup
        if (nclear > 0 && nclear >= this.buffer.len() / 2) {
            var i = 0
            this.buffer.retain({ buf ->
                i += 1
                check(buf.len() == 0 || i > nclear)
                i > nclear
            })
            this.bottomGroup = this.oldestBufferedGroup
        }
    }
    return elt
}

/**
 * Take the next element from the iterator, and set the done
 * flag if exhausted. Must not be called after done.
 */
public fun <Item, K, I, F> GroupInner<K, I, F, Item>.nextElement(): Item? where I : Iterator<Item>, F : KeyFunction<Item, K> {
    check(!this.done)
    return when (val matchVal = if (this.iter.hasNext()) this.iter.next() else null) {
        null -> {
            this.done = true
            null
        }
        else -> {
            val otherwise = matchVal
            otherwise
        }
    }
}

public fun <Item, K, I, F> GroupInner<K, I, F, Item>.stepBuffering(client: Int): Item? where I : Iterator<Item>, F : KeyFunction<Item, K> {
    // requested a later group -- walk through the current group up to
    // the requested group index, and buffer the elements (unless
    // the group is marked as dropped).
    // Because the `Groups` iterator is always the first to request
    // each group index, client is the next index efter topGroup.
    check(this.topGroup + 1 == client)
    val group = Vec.new<Item>()
    when (val matchVal = this.currentElt.also { this.currentElt = null }) {
        null -> {}
        else -> {
            val elt = matchVal
            if (this.topGroup != this.droppedGroup) {
                group.push(elt)
            }
        }
    }
    var firstElt = null
    // first element of the next group
    while (true) {
        val matchVal1 = this.nextElement()
        if (matchVal1 == null) break
        val elt1 = matchVal1
        val key = this.key.callMut(elt1)
        when (val matchVal2 = this.currentKey.also { this.currentKey = null }) {
            null -> {}
            else -> {
                val oldKey = matchVal2
                if (oldKey != key) {
                    this.currentKey = key
                    firstElt = elt1
                    break
                }
            }
        }
        this.currentKey = key
        if (this.topGroup != this.droppedGroup) {
            group.push(elt1)
        }
    }
    if (this.topGroup != this.droppedGroup) {
        this.pushNextGroup(group)
    }
    if (firstElt != null) {
        this.topGroup += 1
        check(this.topGroup == client)
    }
    return firstElt
}

public fun <Item, K, I, F> GroupInner<K, I, F, Item>.pushNextGroup(group: Vec<Item, Global>) where I : Iterator<Item>, F : KeyFunction<Item, K> {
    // When we add a new buffered group, fill up slots between oldestBufferedGroup and topGroup
    while (this.topGroup - this.bottomGroup > this.buffer.len()) {
        if (this.buffer.isEmpty()) {
            this.bottomGroup += 1
            this.oldestBufferedGroup += 1
        } else {
            this.buffer.push(ArrayDeque(Vec.new().asSlice()))
        }
    }
    this.buffer.push(ArrayDeque(group.asSlice()))
    check(this.topGroup + 1 - this.bottomGroup == this.buffer.len())
}

/**
 * This is the immediate case, where we use no buffering
 */
public fun <Item, K, I, F> GroupInner<K, I, F, Item>.stepCurrent(): Item? where I : Iterator<Item>, F : KeyFunction<Item, K> {
    check(!this.done)
    if (this.currentElt.also { this.currentElt = null } != null) {
        val elt = this.currentElt.also { this.currentElt = null }
        return elt
    }
    return when (val matchVal = this.nextElement()) {
        null -> null
        else -> {
            val elt1 = matchVal
            val key = this.key.callMut(elt1)
            when (val matchVal1 = this.currentKey.also { this.currentKey = null }) {
                null -> {}
                else -> {
                    val oldKey = matchVal1
                    if (oldKey != key) {
                        this.currentKey = key
                        this.currentElt = elt1
                        this.topGroup += 1
                        return null
                    }
                }
            }
            this.currentKey = key
            elt1
        }
    }
}

/**
 * Request the just started groups' key.
 *
 * `client`: Index of group
 *
 * **Panics** if no group key is available.
 */
public fun <Item, K, I, F> GroupInner<K, I, F, Item>.groupKey(client: Int): K where I : Iterator<Item>, F : KeyFunction<Item, K> {
    // This can only be called after we have just returned the first
    // element of a group.
    // Perform this by simply buffering one more element, grabbing the
    // next key.
    check(!this.done)
    check(client == this.topGroup)
    check(this.currentKey != null)
    check(this.currentElt == null)
    val oldKey = (this.currentKey.also { this.currentKey = null })!!
    when (val matchVal = this.nextElement()) {
        null -> {}
        else -> {
            val elt = matchVal
            val key = this.key.callMut(elt)
            if (oldKey != key) {
                this.topGroup += 1
            }
            this.currentKey = key
            this.currentElt = elt
        }
    }
    return oldKey
}

/**
 * See [`ChunkBy`](structs.ChunkBy).
 */
public typealias GroupBy<K, I, F> = ChunkBy<K, I, F, Item>

/**
 * `ChunkBy` is the storage for the lazy grouping operation.
 *
 * If the groups are consumed in their original order, or if each
 * group is dropped without keeping it around, then `ChunkBy` uses
 * no allocations. It needs allocations only if several group iterators
 * are alive at the same time.
 *
 * This type implements [IntoIterator] (it is **not** an iterator
 * itself), because the group iterators need to borrow from this
 * value. It should be stored in a local variable or temporary and
 * iterated.
 *
 * See [`chunkBy`](Itertools.chunkBy) for more information.
 */
public open class ChunkBy<K, I, F, Item> internal constructor(
    innerCtorArg: RefCell<GroupInner<K, I, F, Item>>,
    indexCtorArg: Cell<Int>,
) where I : Iterator<Item> {
    public var inner: RefCell<GroupInner<K, I, F, Item>> = innerCtorArg
        internal set

    // the group iterator's current index. Keep this in the main value
    // so that simultaneous iterators all use the same state.
    public var index: Cell<Int> = indexCtorArg
        internal set

    /**
     * `client`: Index of group
     */
    public open fun dropGroup(client: Int) {
        this.inner.borrowMut().deref().dropGroup(client)
    }

    public companion object {
        public operator fun <K, I, F, Item> invoke(
            inner: RefCell<GroupInner<K, I, F, Item>>,
            index: Cell<Int>,
        ): ChunkBy<K, I, F, Item> where I : Iterator<Item> = ChunkBy<K, I, F, Item>(
            innerCtorArg = inner,
            indexCtorArg = index,
        )
    }
}

/**
 * Create a new
 */
public fun <K, J> new(iter: J, f: (Item) -> K): ChunkBy<K, IntoIter, (Item) -> K, Item> = ChunkBy(inner = RefCell.new(GroupInner(key = f, iter = iter.iterator(), currentKey = null, currentElt = null, done = false, topGroup = 0, oldestBufferedGroup = 0, bottomGroup = 0, buffer = Vec.new(), droppedGroup = 0.inv())), index = Cell.new(0))

/**
 * `client`: Index of group that requests next element
 */
public fun <Item, K, I, F> ChunkBy<K, I, F, Item>.step(client: Int): Item? where I : Iterator<Item> = this.inner.borrowMut().deref().step(client)

public fun <Item, K, I> (ChunkBy<K, I, (Item) -> K, Item>).intoIter(): Groups<K, I, (Item) -> K, Item> where I : Iterator<Item> = Groups(parent = this)

/**
 * An iterator that yields the Group iterators.
 *
 * Iterator element type is `(K, Group)`:
 * the group's key `K` and the group's iterator.
 *
 * See [`chunkBy`](Itertools.chunkBy) for more information.
 */
public open class Groups<K, I, F, Item> internal constructor(
    parentCtorArg: ChunkBy<K, I, F, Item>,
) where I : Iterator<Item> {
    public var parent: ChunkBy<K, I, F, Item> = parentCtorArg
        internal set

    public companion object {
        public operator fun <K, I, F, Item> invoke(
            parent: ChunkBy<K, I, F, Item>,
        ): Groups<K, I, F, Item> where I : Iterator<Item> = Groups<K, I, F, Item>(
            parentCtorArg = parent,
        )
    }
}

public fun <Item, K, I> (Groups<K, I, (Item) -> K, Item>).next(): Pair<K, Group<K, I, (Item) -> K, Item>>? where I : Iterator<Item> {
    val index = this.parent.index.get()
    this.parent.index.set(index + 1)
    val inner = (this.parent.inner.borrowMut()).value
    return inner.step(index)?.let({ elt ->
        val key = inner.groupKey(index)
        Pair(key, Group(parent = this.parent, index = index, first = elt))
    })
}

/**
 * An iterator for the elements in a single group.
 *
 * Iterator element type is `I.Item`.
 */
public open class Group<K, I, F, Item> internal constructor(
    parentCtorArg: ChunkBy<K, I, F, Item>,
    public var index: Int,
    public var first: Item?,
) : AutoCloseable where I : Iterator<Item> {
    public var parent: ChunkBy<K, I, F, Item> = parentCtorArg
        internal set

    override fun close() {
        this.drop()
    }

    public open fun drop() {
        this.parent.dropGroup(this.index)
    }

    public companion object {
        public operator fun <K, I, F, Item> invoke(
            parent: ChunkBy<K, I, F, Item>,
            index: Int,
            first: Item?,
        ): Group<K, I, F, Item> where I : Iterator<Item> = Group<K, I, F, Item>(
            parentCtorArg = parent,
            index = index,
            first = first,
        )
    }
}

public fun <Item, K, I> (Group<K, I, (Item) -> K, Item>).next(): Item? where I : Iterator<Item> {
    if (this.first.also { this.first = null } != null) {
        val elt = this.first.also { this.first = null }
        return elt
    }
    return this.parent.step(this.index)
}

// IntoChunks /////

/**
 * Create a new
 */
public fun <J> newChunks(iter: J, size: Int): IntoChunks<IntoIter, Item> = IntoChunks(inner = RefCell.new(GroupInner(key = ChunkIndex.new(size), iter = iter.iterator(), currentKey = null, currentElt = null, done = false, topGroup = 0, oldestBufferedGroup = 0, bottomGroup = 0, buffer = Vec.new(), droppedGroup = 0.inv())), index = Cell.new(0))

/**
 * `ChunkLazy` is the storage for a lazy chunking operation.
 *
 * `IntoChunks` behaves just like `ChunkBy`: it is iterable, and
 * it only buffers if several chunk iterators are alive at the same time.
 *
 * This type implements [IntoIterator] (it is **not** an iterator
 * itself), because the chunk iterators need to borrow from this
 * value. It should be stored in a local variable or temporary and
 * iterated.
 *
 * Iterator element type is `Chunk`, each chunk's iterator.
 *
 * See [`chunks`](Itertools.chunks) for more information.
 */
public open class IntoChunks<I, Item> internal constructor(
    innerCtorArg: RefCell<GroupInner<Int, I, ChunkIndex, Item>>,
    indexCtorArg: Cell<Int>,
) where I : Iterator<Item> {
    public var inner: RefCell<GroupInner<Int, I, ChunkIndex, Item>> = innerCtorArg
        internal set

    // the chunk iterator's current index. Keep this in the main value
    // so that simultaneous iterators all use the same state.
    public var index: Cell<Int> = indexCtorArg
        internal set

    public open fun clone(): IntoChunks<I, Item> = IntoChunks(inner = this.inner.clone(), index = this.index.clone())

    /**
     * `client`: Index of chunk that requests next element
     */
    public open fun step(client: Int): Item? = this.inner.borrowMut().deref().step(client)

    /**
     * `client`: Index of chunk
     */
    public open fun dropGroup(client: Int) {
        this.inner.borrowMut().deref().dropGroup(client)
    }

    public open fun intoIter(): Chunks<I, Item> = Chunks(parent = this)

    public companion object {
        public operator fun <I, Item> invoke(
            inner: RefCell<GroupInner<Int, I, ChunkIndex, Item>>,
            index: Cell<Int>,
        ): IntoChunks<I, Item> where I : Iterator<Item> = IntoChunks<I, Item>(
            innerCtorArg = inner,
            indexCtorArg = index,
        )
    }
}

/**
 * An iterator that yields the Chunk iterators.
 *
 * Iterator element type is `Chunk`.
 *
 * See [`chunks`](Itertools.chunks) for more information.
 */
public open class Chunks<I, Item> internal constructor(
    parentCtorArg: IntoChunks<I, Item>,
) : Iterable<Chunk<I, Item>> where I : Iterator<Item> {
    public var parent: IntoChunks<I, Item> = parentCtorArg
        internal set

    override fun iterator(): Iterator<Chunk<I, Item>> = object : AbstractIterator<Chunk<I, Item>>() {
        override fun computeNext() {
            when (val v = this@Chunks.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): Chunks<I, Item> = Chunks(parent)

    public open fun next(): Chunk<I, Item>? {
        val index = this.parent.index.get()
        this.parent.index.set(index + 1)
        val inner = (this.parent.inner.borrowMut()).value
        return inner.step(index)?.let({ elt -> Chunk(parent = this.parent, index = index, first = elt) })
    }

    public companion object {
        public operator fun <I, Item> invoke(
            parent: IntoChunks<I, Item>,
        ): Chunks<I, Item> where I : Iterator<Item> = Chunks<I, Item>(
            parentCtorArg = parent,
        )
    }
}

/**
 * An iterator for the elements in a single chunk.
 *
 * Iterator element type is `I.Item`.
 */
public open class Chunk<I, Item> internal constructor(
    parentCtorArg: IntoChunks<I, Item>,
    public var index: Int,
    public var first: Item?,
) : Iterable<Item>, AutoCloseable where I : Iterator<Item> {
    public var parent: IntoChunks<I, Item> = parentCtorArg
        internal set

    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@Chunk.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    override fun close() {
        this.drop()
    }

    public open fun drop() {
        this.parent.dropGroup(this.index)
    }

    public open fun next(): Item? {
        if (this.first.also { this.first = null } != null) {
            val elt = this.first.also { this.first = null }
            return elt
        }
        return this.parent.step(this.index)
    }

    public companion object {
        public operator fun <I, Item> invoke(
            parent: IntoChunks<I, Item>,
            index: Int,
            first: Item?,
        ): Chunk<I, Item> where I : Iterator<Item> = Chunk<I, Item>(
            parentCtorArg = parent,
            index = index,
            first = first,
        )
    }
}
