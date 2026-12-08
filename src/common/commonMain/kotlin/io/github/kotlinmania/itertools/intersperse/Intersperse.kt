// port-lint: source intersperse.rs
package io.github.kotlinmania.itertools.intersperse

import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.itertools.sizehint.subScalar
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.option.Option

public interface IntersperseElement<Item> {
    public fun generate(): Item
}

public open class IntersperseElementSimple<Item>(
    public var value: Item,
) : IntersperseElement<Item> {
    public var field0: Item
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): IntersperseElementSimple<Item> = IntersperseElementSimple(value)

    public override fun generate(): Item = this.value.clone()

    public companion object
}

/**
 * An iterator adaptor to insert a particular value
 * between each element of the adapted iterator.
 *
 * Iterator element type is `I.Item`
 *
 * This iterator is *fused*.
 *
 * See [`intersperse`](Itertools.intersperse) for more information.
 */
public typealias Intersperse<I> = IntersperseWith<I, IntersperseElementSimple<Item>, Item>

/**
 * Create a new Intersperse iterator
 */
public fun <Item, I> intersperse(iter: I, elt: Item): Intersperse<I> where I : Iterator<Item> = intersperseWith(iter, IntersperseElementSimple(elt))

public fun <Item> (() -> Item).generate(): Item = this()

/**
 * An iterator adaptor to insert a particular value created by a function
 * between each element of the adapted iterator.
 *
 * Iterator element type is `I.Item`
 *
 * This iterator is *fused*.
 *
 * See [`intersperseWith`](Itertools.intersperseWith) for more information.
 */
public open class IntersperseWith<I, ElemF, Item> internal constructor(
    public var element: ElemF,
    iterCtorArg: Fuse<I>,
    peekCtorArg: Option<Item?>,
) where I : Iterator<Item> {
    public var iter: Fuse<I> = iterCtorArg
        internal set

    /**
     * `peek` is None while no item have been taken out of `iter` (at definition).
     * Then `peek` will alternatively be `Some(None)` and `Some(Some(item))`,
     * where `None` indicates it's time to generate from `element` (unless `iter` is empty).
     */
    public var peek: Option<Item?> = peekCtorArg
        internal set

    public open fun clone(): IntersperseWith<I, ElemF, Item> = IntersperseWith(element, iter, peek)

    public companion object {
        public operator fun <I, ElemF, Item> invoke(
            element: ElemF,
            iter: Fuse<I>,
            peek: Option<Item?>,
        ): IntersperseWith<I, ElemF, Item> where I : Iterator<Item> = IntersperseWith<I, ElemF, Item>(
            element = element,
            iterCtorArg = iter,
            peekCtorArg = peek,
        )
    }
}

/**
 * Create a new `IntersperseWith` iterator
 */
public fun <Item, I, ElemF> intersperseWith(iter: I, elt: ElemF): IntersperseWith<I, ElemF, Item> where I : Iterator<Item> = IntersperseWith(peek = Option.None<Item?>(), iter = iter.fuse(), element = elt)

public fun <Item, I, ElemF> IntersperseWith<I, ElemF, Item>.next(): Item? where I : Iterator<Item>, ElemF : IntersperseElement<Item> {
    val element = this.element
    val iter = this.iter
    val peek = this.peek
    return when {
        peek is Option.Some && peek.value != null -> {
            var item = peek.value
            try {
                item.also { item = null }
            } finally {
                peek.value = item
            }
        }
        peek is Option.Some && peek.value == null -> when (val matchVal = iter.next()) {
            else -> {
                val new = matchVal
                peek = Option.Some<Item?>(new)
                element.generate()
            }
            null -> null
        }
        else -> {
            peek = Option.Some<Item?>(null)
            iter.next()
        }
    }
}

public fun <Item, I, ElemF> IntersperseWith<I, ElemF, Item>.sizeHint(): Pair<Int, Int?> where I : Iterator<Item>, ElemF : IntersperseElement<Item> {
    var sh = this.iter.sizeHint()
    sh = add(sh, sh)
    return run {
        val matchVal = this.peek
        when {
            matchVal is Option.Some && matchVal.value != null -> addScalar(sh, 1)
            matchVal is Option.Some && matchVal.value == null -> sh
            else -> subScalar(sh, 1)
        }
    }
}

public fun <Item, I, ElemF, B> IntersperseWith<I, ElemF, Item>.fold(init: B, f: (B, Item) -> B): B where I : Iterator<Item>, ElemF : IntersperseElement<Item> {
    var element = this.element
    var iter = this.iter
    val peek = this.peek
    var accum = init
    when (val matchVal = peek.unwrapOrElse({ iter.next() })) {
        null -> {}
        else -> {
            val x = matchVal
            accum = f(accum, x)
        }
    }
    return iter.fold(accum, { accum1, x1 ->
        val accum2 = f(accum1, element.generate())
        f(accum2, x1)
    })
}
