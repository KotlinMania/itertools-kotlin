package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.SizeHint
import io.github.kotlinmania.itertools.add
import io.github.kotlinmania.itertools.mul
import io.github.kotlinmania.itertools.subScalar

/**
 * An iterator adaptor that iterates over the cartesian product of two iterators.
 */
class Product<A, B>(
    private val iterA: Iterator<A>,
    private val iterBFactory: () -> Iterator<B>,
) : Iterator<Pair<A, B>> {
    private val curA: ArrayDeque<A> = ArrayDeque(1)
    private var curIterB: Iterator<B> = iterBFactory()
    private val initialBHint: SizeHint = sizeHintOf(curIterB)
    private var aConsumed: Int = 0
    private var curBConsumed: Int = 0
    internal var aInitHint: SizeHint? = null
    internal var bInitHint: SizeHint? = null

    private fun computeHasNext(): Boolean {
        if (curA.isEmpty()) {
            if (iterA.hasNext()) {
                curA.addLast(iterA.next())
                aConsumed += 1
                curIterB = iterBFactory()
                curBConsumed = 0
            } else {
                return false
            }
        }
        while (!curIterB.hasNext()) {
            if (iterA.hasNext()) {
                curA.removeFirst()
                curA.addLast(iterA.next())
                aConsumed += 1
                curIterB = iterBFactory()
                curBConsumed = 0
            } else {
                return false
            }
        }
        return true
    }

    override fun hasNext(): Boolean = computeHasNext()

    override fun next(): Pair<A, B> {
        if (!hasNext()) {
            throw NoSuchElementException("Product exhausted")
        }
        val bItem = curIterB.next()
        curBConsumed += 1
        return Pair(curA.first(), bItem)
    }

    /** Returns the size hint for this iterator. */
    fun sizeHint(): SizeHint {
        val aHint = aInitHint?.let { subScalar(it, aConsumed) } ?: sizeHintOf(iterA)
        val bOrigHint = bInitHint ?: initialBHint
        val curBHint = bInitHint?.let { subScalar(it, curBConsumed) } ?: sizeHintOf(curIterB)
        var sh = mul(aHint, bOrigHint)
        if (curA.isNotEmpty()) {
            sh = add(sh, curBHint)
        }
        return sh
    }

    /** Fold over elements. */
    fun <Acc> fold(init: Acc, f: (Acc, Pair<A, B>) -> Acc): Acc {
        var acc = init
        while (hasNext()) {
            acc = f(acc, next())
        }
        return acc
    }
}

/**
 * Create a new cartesian product iterator.
 */
fun <A, B> cartesianProduct(a: Iterable<A>, b: Iterable<B>): Product<A, B> {
    val product = Product(a.iterator()) { b.iterator() }
    if (a is Collection<*>) {
        product.aInitHint = SizeHint(a.size, a.size)
    }
    if (b is Collection<*>) {
        product.bInitHint = SizeHint(b.size, b.size)
    }
    return product
}

/**
 * Create a new cartesian product iterator from iterators.
 */
fun <A, B> cartesianProduct(a: Iterator<A>, bFactory: () -> Iterator<B>): Product<A, B> =
    Product(a, bFactory)
