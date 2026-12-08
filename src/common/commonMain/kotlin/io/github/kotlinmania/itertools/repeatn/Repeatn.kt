// port-lint: source repeatn.rs
package io.github.kotlinmania.itertools.repeatn

import io.github.kotlinmania.rustlang.core.clone.clone

/**
 * An iterator that produces *n* repetitions of an element.
 *
 * See [`repeatN`](repeatN) for more information.
 */
public open class RepeatN<A>(
    public var elt: A?,
    public var n: Int,
) : Iterable<A> {
    override fun iterator(): Iterator<A> = object : AbstractIterator<A>() {
        override fun computeNext() {
            when (val v = this@RepeatN.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): RepeatN<A> = RepeatN(elt, n)

    public open fun next(): A? =
        if (this.n > 1) {
            this.n -= 1
            this.elt
        } else {
            this.n = 0
            this.elt.also { this.elt = null }
        }

    public open fun sizeHint(): Pair<Int, Int?> = Pair(this.n, this.n)

    public open fun <B> fold(init: B, f: (B, A) -> B): B {
        var init1 = init
        return when {
            this.elt != null -> {
                val elt = this.elt!!
                val n = this.n
                check(n > 0)
                init1 = (1 until n).map({ elt.clone() }).fold(init1, f)
                f(init1, elt)
            }
            else -> init1
        }
    }

    public open fun nextBack(): A? = this.next()

    public open fun <B> rfold(init: B, f: (B, A) -> B): B = this.fold(init, f)

    public companion object
}

/**
 * Create an iterator that produces `n` repetitions of `element`.
 */
public fun <A> repeatN(element: A, n: Int): RepeatN<A> =
    if (n == 0) {
        RepeatN(elt = null, n = n)
    } else {
        RepeatN(elt = element, n = n)
    }
