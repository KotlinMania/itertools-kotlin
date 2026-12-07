// port-lint: source repeatn.rs
package io.github.kotlinmania.itertools

/**
 * An iterator that produces *n* repetitions of an element.
 *
 * See [repeatN] for more information.
 */
class RepeatN<A>(
    internal var elt: A?,
    private var n: Int,
) : PeekingNext<A> {
    init {
        if (n <= 0) {
            n = 0
            elt = null
        }
    }

    override fun hasNext(): Boolean = n > 0

    @Suppress("UNCHECKED_CAST")
    override fun next(): A {
        if (n <= 0) throw NoSuchElementException("RepeatN exhausted")
        val value = this.elt as A
        if (n > 1) {
            n -= 1
            return value
        } else {
            n = 0
            this.elt = null
            return value
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun peekingNext(accept: (A) -> Boolean): A? {
        if (n <= 0) return null
        val current = this.elt as A
        if (accept(current)) {
            return next()
        }
        return null
    }

    /** Exact remaining length. */
    val size: Int
        get() = n

    /** `(n, n)` size hint. */
    fun sizeHint(): SizeHint {
        val n = this.n
        return SizeHint(n, n)
    }

    /** Fold over the remaining elements, consuming the iterator. */
    @Suppress("UNCHECKED_CAST")
    fun <B> fold(init: B, f: (B, A) -> B): B {
        if (n > 0) {
            val value = this.elt as A
            var acc = init
            repeat(n - 1) {
                acc = f(acc, value)
            }
            n = 0
            this.elt = null
            return f(acc, value)
        }
        return init
    }

    /** Fold over the remaining elements in reverse order, consuming the iterator. */
    fun <B> rfold(init: B, f: (B, A) -> B): B = fold(init, f)

    /** Returns the next element from the back; identical to [next]. */
    fun nextBack(): A? {
        val next = if (hasNext()) next() else null
        return next
    }
}

/** Create an iterator that produces `n` repetitions of `element`. */
fun <A> repeatN(element: A, n: Int): RepeatN<A> =
    if (n <= 0) {
        RepeatN(elt = null, n = 0)
    } else {
        RepeatN(
            elt = element,
            n = n,
        )
    }
