// port-lint: source unique_impl.rs
package io.github.kotlinmania.itertools.uniqueimpl

import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.TransparentTypeLayout
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.allocateNativeCell
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.std.collections.hashmap.Entry

/**
 * An iterator adapter to filter out duplicate elements.
 *
 * See [`uniqueBy`](Itertools.unique) for more information.
 */
public open class UniqueBy<I : Iterator<Item>, V, F, Item>(
    public var iter: I,
    // Use a Hashmap for the Entry API in order to prevent hashing twice.
    // This can maybe be replaced with a HashSet once `getOrInsertWith`
    // or a proper Entry API for Hashset is stable and meets this msrv
    public var used: MutableMap<V, Unit>,
    public var f: F,
) {
    public open fun clone(): UniqueBy<I, V, F, Item> = UniqueBy(iter, used, f)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "UniqueBy").field("iter", this.iter).field("used", this.used).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

/**
 * Create a new `UniqueBy` iterator.
 */
public fun <Item, I, V> uniqueBy(iter: I, f: (Item) -> V): UniqueBy<I, V, (Item) -> V, Item> where I : Iterator<Item> = UniqueBy(iter = iter, used = mutableMapOf(), f = f)

// count the number of new unique keys in iterable (`used` is the set already seen)
internal fun <I, K> countNewKeys(used: MutableMap<K, Unit>, iterable: I): Int where I : Iterable<K> {
    val iter = iterable.iterator()
    val currentUsed = used.size
    used.extend(iter.map({ key -> Pair(key, Unit) }))
    return used.size - currentUsed
}

public fun <Item, I, V> (UniqueBy<I, V, (Item) -> V, Item>).next(): Item? where I : Iterator<Item> {
    val iter = this.iter
    val used = this.used
    val f = this.f
    return iter.find({ v -> used.put(f(v), Unit) == null })
}

public fun <Item, I, V> (UniqueBy<I, V, (Item) -> V, Item>).sizeHint(): Pair<Int, Int?> where I : Iterator<Item> {
    val (low, hi) = Pair(0, null)
    return Pair((if (low > 0 && this.used.isEmpty()) 1 else 0), hi)
}

public fun <Item, I, V> (UniqueBy<I, V, (Item) -> V, Item>).count(): Int where I : Iterator<Item> {
    val keyF = this.f
    return countNewKeys(this.used, this.iter.map({ elt -> keyF(elt) }))
}

public fun <Item, I, V> (UniqueBy<I, V, (Item) -> V, Item>).nextBack(): Item? where I : Iterator<Item> {
    val iter = this.iter
    val used = this.used
    val f = this.f
    return iter.rfind({ v -> used.put(f(v), Unit) == null })
}

/**
 * An iterator adapter to filter out duplicate elements.
 *
 * See [`unique`](Itertools.unique) for more information.
 */
public open class Unique internal constructor(
    public val fieldStorage: MutPtr,
    public val fieldLayout: TypeLayout<UniqueBy<I, Item, Unit, Item>> = UnresolvedTypeLayout(),
) : Iterable<Item> where I : Iterator<Item> {
    override fun iterator(): Iterator<Item> = object : AbstractIterator<Item>() {
        override fun computeNext() {
            when (val v = this@Unique.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public var iter: UniqueBy<I, Item, Unit, Item>
        get() = fieldLayout.readNative(fieldStorage.rawAddress)
        internal set(value) { fieldLayout.writeNative(fieldStorage.rawAddress, value) }

    internal constructor(iter: UniqueBy<I, Item, Unit, Item>, fieldLayout: TypeLayout<UniqueBy<I, Item, Unit, Item>> = UnresolvedTypeLayout()) : this(allocateNativeCell(iter, fieldLayout), fieldLayout)

    public fun pointerLayout(): TypeLayout<Unique> = TransparentTypeLayout(fieldLayout, { ptr, layout -> Unique(ptr, layout) }, { it.iter })

    public open fun clone(): Unique = Unique(iter, fieldLayout)

    public open fun next(): Item? {
        val iter = this.iter.iter
        val used = this.iter.used
        return iter.findMap(closure@{ v ->
            when (val matchVal = used.entry(v)) {
                is Entry.Vacant -> {
                    val (entry) = matchVal
                    val elt = entry.key().clone()
                    entry.insert(Unit)
                    return@closure elt
                }
                else -> {}
            }
            null
        })
    }

    public open fun sizeHint(): Pair<Int, Int?> {
        val (low, hi) = Pair(0, null)
        return Pair((if (low > 0 && this.iter.used.isEmpty()) 1 else 0), hi)
    }

    public open fun count(): Int = countNewKeys(this.iter.used, this.iter.iter)

    public open fun nextBack(): Item? {
        val iter = this.iter.iter
        val used = this.iter.used
        return iter.rev().findMap(closure1@{ v ->
            when (val matchVal = used.entry(v)) {
                is Entry.Vacant -> {
                    val (entry) = matchVal
                    val elt = entry.key().clone()
                    entry.insert(Unit)
                    return@closure1 elt
                }
                else -> {}
            }
            null
        })
    }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Unique").field("iter", this.iter).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun <I, Item> invoke(iter: UniqueBy<I, Item, Unit, Item>, fieldLayout: TypeLayout<UniqueBy<I, Item, Unit, Item>> = UnresolvedTypeLayout()): Unique where I : Iterator<Item> = Unique(iter, fieldLayout)

        public fun <I, Item> fromFieldStorage(fieldStorage: MutPtr, fieldLayout: TypeLayout<UniqueBy<I, Item, Unit, Item>> = UnresolvedTypeLayout()): Unique where I : Iterator<Item> = Unique(fieldStorage, fieldLayout)
    }
}

public fun <Item, I> unique(iter: I): Unique where I : Iterator<Item> = Unique(iter = UniqueBy(iter = iter, used = mutableMapOf(), f = Unit), fieldLayout = UnresolvedTypeLayout<UniqueBy<I, Item, Unit, Item>>())
