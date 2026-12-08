// port-lint: source rciter_impl.rs
package io.github.kotlinmania.itertools.rciterimpl

import io.github.kotlinmania.rustlang.core.cell.RefCell
import io.github.kotlinmania.rustlang.core.clone.clone

/**
 * A wrapper for `Rc<RefCell<I >>`, that implements the `Iterator` trait.
 */
public open class RcIter<I>(
    /**
     * The boxed iterator.
     */
    public var rciter: RefCell<I>,
) {
    public open fun clone(): RcIter<I> = RcIter(rciter = this.rciter.clone())

    public open fun nextBack(): Item? = this.rciter.borrowMut().nextBack()

    /**
     * Return an iterator from `RcIter<I>` (by simply cloning it).
     */
    public open fun intoIter(): RcIter<I> = this.clone()

    public companion object
}

/**
 * Return an iterator inside a `Rc<RefCell<_ >>` wrapper.
 *
 * The returned `RcIter` can be cloned, and each clone will refer back to the
 * same original iterator.
 *
 * `RcIter` allows doing interesting things like using `.zip()` on an iterator with
 * itself, at the cost of runtime borrow checking which may have a performance
 * penalty.
 *
 * Iterator element type is `Self.Item`.
 *
 * ```kotlin
 * import itertools.rciter
 * import itertools.zip
 *
 * // In this example a range iterator is created and we iterate it using
 * // three separate handles (two of them given to zip).
 * // We also use the IntoIterator implementation for `RcIter`.
 * var iter = rciter(0 until 9)
 * var z = zip(iter, iter)
 * check(z.next() == Pair(0, 1))
 * check(z.next() == Pair(2, 3))
 * check(z.next() == Pair(4, 5))
 * check(iter.next() == 6)
 * check(z.next() == Pair(7, 8))
 * check(z.next() == null)
 * ```
 *
 * **Panics** in iterator methods if a borrow error is encountered in the
 * iterator methods. It can only happen if the `RcIter` is reentered in
 * `.next()`, i.e. if it somehow participates in an “iterator knot”
 * where it is an adaptor of itself.
 */
public fun <I> rciter(iterable: I): RcIter<IntoIter> = RcIter(rciter = RefCell.new(iterable.iterator()))

public fun <A, I> RcIter<I>.next(): A? where I : Iterator<A> = this.rciter.borrowMut().next()

public fun <A, I> RcIter<I>.sizeHint(): Pair<Int, Int?> where I : Iterator<A> {
    // To work sanely with other API that assume they own an iterator,
    // so it can't change in other places, we can't guarantee as much
    // in our sizeHint. Other clones may drain values under our feet.
    return Pair(0, this.rciter.borrow().sizeHint().second)
}
