// port-lint: source duplicates_impl.rs
package io.github.kotlinmania.itertools.duplicatesimpl.priv

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.result.Result

public open class DuplicatesBy<I : Iterator<Item>, Key, F, Item>(
    public var iter: I,
    public var meta: Meta<Key, F>,
) {
    public open fun clone(): DuplicatesBy<I, Key, F, Item> = DuplicatesBy(iter, meta)

    public companion object {
        public fun <Item, I : Iterator<Item>, Key, F> new(iter: I, keyMethod: F): DuplicatesBy<I, Key, F, Item> = DuplicatesBy(iter = iter, meta = Meta(used = mutableMapOf(), pending = 0, keyMethod = keyMethod))
    }
}

public fun <Item, I, V, F> DuplicatesBy<I, V, F, Item>.fmt(f: StringBuilder): Result<Unit, Error> where I : Iterator<Item> = run { DebugStruct(f, "DuplicatesBy").field("iter", this.iter).field("meta .used", this.meta.used).finish(); Result.Ok<Unit, Error>(Unit) }

public open class Meta<Key, F>(
    public var used: MutableMap<Key, Boolean>,
    public var pending: Int,
    public var keyMethod: F,
) {
    public open fun clone(): Meta<Key, F> = Meta(used, pending, keyMethod)

    public companion object
}

/**
 * Takes an item and returns it back to the caller if it's the second time we see it.
 * Otherwise the item is consumed and None is returned
 */
public fun <Container, Key, F, I> Meta<Key, F>.filter(item: I): I? where F : KeyMethod<Key, I, Container>, Container : KeyXorValue<Key, I> {
    val kv = this.keyMethod.make(item)
    return when (val matchVal = this.used.get(kv.keyRef())) {
        null -> {
            this.used.put(kv.key(), false)
            this.pending += 1
            null
        }
        true -> null
        else -> {
            var produced = matchVal
            produced = true
            this.pending -= 1
            kv.value()
        }
    }
}

public fun <Item, Container, I, Key, F> DuplicatesBy<I, Key, F, Item>.next(): Item? where I : Iterator<Item>, F : KeyMethod<Key, Item, Container>, Container : KeyXorValue<Key, Item> {
    val iter = this.iter
    val meta = this.meta
    return iter.findMap({ v -> meta.filter(v) })
}

public fun <Item, Container, I, Key, F> DuplicatesBy<I, Key, F, Item>.sizeHint(): Pair<Int, Int?> where I : Iterator<Item>, F : KeyMethod<Key, Item, Container>, Container : KeyXorValue<Key, Item> {
    val (_, hi) = Pair(0, null)
    val hi1 =
        hi.map({ hi1 ->
            if (hi1 <= this.meta.pending) {
                // fewer or equally many iter-remaining elements than pending elements
                // => at most, each iter-remaining element is matched
                hi1
            } else {
                // fewer pending elements than iter-remaining elements
                // => at most:
                // * each pending element is matched
                // * the other iter-remaining elements come in pairs
                this.meta.pending + (hi1 - this.meta.pending) / 2
            }
        })
    // The lower bound is always 0 since we might only get unique items from now on
    return Pair(0, hi1)
}

public fun <Item, Container, I, Key, F> DuplicatesBy<I, Key, F, Item>.nextBack(): Item? where I : Iterator<Item>, F : KeyMethod<Key, Item, Container>, Container : KeyXorValue<Key, Item> {
    val iter = this.iter
    val meta = this.meta
    return iter.rev().findMap({ v -> meta.filter(v) })
}

/**
 * A keying method for use with `DuplicatesBy`
 */
public interface KeyMethod<K, V, out Container> {
    public fun make(value: V): Container
}

/**
 * Apply the identity function to elements before checking them for equality.
 */
public open class ById {
    public open fun clone(): ById = ById()

    public companion object
}

public fun <V> ById.make(v: V): JustValue<V> = JustValue(v)

/**
 * Apply a user-supplied function to elements before checking them for equality.
 */
public open class ByFn<F>(
    public var value: F,
) {
    public var field0: F
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): ByFn<F> = ByFn(value)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "ByFn").finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public fun <K, V> (ByFn<(V) -> K>).make(v: V): KeyValue<K, V> = KeyValue((this.value)(v), v)

// Implementors of this trait can hold onto a key and a value but only give access to one of them
// at a time. This allows the key and the value to be the same value internally
public interface KeyXorValue<K, V> {
    public fun keyRef(): K

    public fun key(): K

    public fun value(): V
}

public open class KeyValue<K, V>(
    public var field0: K,
    public var field1: V,
) : KeyXorValue<K, V> {
    public override fun keyRef(): K = this.field0

    public override fun key(): K = this.field0

    public override fun value(): V = this.field1

    public companion object
}

public open class JustValue<V>(
    internal var value: V,
) : KeyXorValue<V, V> {
    public var field0: V
        get() = value
        set(v) {
            value = v
        }

    public override fun keyRef(): V = this.value

    public override fun key(): V = this.value

    public override fun value(): V = this.value

    public companion object
}
