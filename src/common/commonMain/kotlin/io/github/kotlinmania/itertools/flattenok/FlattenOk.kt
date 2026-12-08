// port-lint: source flatten_ok.rs
package io.github.kotlinmania.itertools.flattenok

import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.result.Result

public fun <I, T, E> flattenOk(iter: I): FlattenOk<I, T, E, Result<T, E>, Item, IntoIter> where I : Iterator<Result<T, E>> = FlattenOk<I, T, E>(iter = iter, innerFront = null, innerBack = null)

/**
 * An iterator adaptor that flattens `Result.Ok` values and
 * allows `Result.Err` values through unchanged.
 *
 * See [`flattenOk`](Itertools.flattenOk) for more information.
 */
public open class FlattenOk<I, T, E, Item, IntoIter>(
    public var iter: I,
    public var innerFront: IntoIter?,
    public var innerBack: IntoIter?,
) : Iterable<Result<Item, E>> where I : Iterator<Result<T, E>> {
    override fun iterator(): Iterator<Result<Item, E>> = object : AbstractIterator<Result<Item, E>>() {
        override fun computeNext() {
            when (val v = this@FlattenOk.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun next(): Result<Item, E>? {
        while (true) {
            // Handle the front inner iterator.
            when (val matchVal = this.innerFront) {
                null -> {}
                else -> {
                    val inner = matchVal
                    when (val matchVal1 = inner.next()) {
                        null -> {}
                        else -> {
                            val item = matchVal1
                            return Result.Ok(item)
                        }
                    }
                    // This is necessary for the iterator to implement `FusedIterator`
                    // with only the original iterator being fused.
                    this.innerFront = null
                }
            }
            when (val matchVal2 = if (this.iter.hasNext()) this.iter.next() else null) {
                is Result.Ok -> {
                    val ok = matchVal2.okValue()
                    this.innerFront = ok.intoIter()
                }
                is Result.Err -> {
                    val e = matchVal2.errValue()
                    return Result.Err(e)
                }
                null -> {
                    // Handle the back inner iterator.
                    when (val matchVal3 = this.innerBack) {
                        null -> {
                            return null
                        }
                        else -> {
                            val inner1 = matchVal3
                            when (val matchVal4 = inner1.next()) {
                                null -> {}
                                else -> {
                                    val item1 = matchVal4
                                    return Result.Ok(item1)
                                }
                            }
                            // This is necessary for the iterator to implement `FusedIterator`
                            // with only the original iterator being fused.
                            this.innerBack = null
                        }
                    }
                }
            }
        }
    }

    public open fun <B> fold(init: B, f: (B, Result<Item, E>) -> B): B {
        // Front
        var acc =
            when (val matchVal = this.innerFront) {
                null -> init
                else -> {
                    val x = matchVal
                    x.fold(init, { a, o -> f(a, Result.Ok(o)) })
                }
            }
        acc = this.iter.fold(acc, { acc1, x1 -> when (x1) { is Result.Ok -> {
            val it = x1.okValue()
            it.intoIter().fold(acc1, { a, o -> f(a, Result.Ok(o)) })
        }; is Result.Err -> {
            val e = x1.errValue()
            f(acc1, Result.Err(e))
        } } })
        // Back
        return when (val matchVal1 = this.innerBack) {
            null -> acc
            else -> {
                val x1 = matchVal1
                x1.fold(acc, { a, o -> f(a, Result.Ok(o)) })
            }
        }
    }

    public open fun sizeHint(): Pair<Int, Int?> {
        val innerHint =
            { inner: IntoIter? ->
                inner.asRef().map(Iterator::sizeHint).unwrapOr(Pair(0, 0))
            }
        val innerFront = innerHint(this.innerFront)
        val innerBack = innerHint(this.innerBack)
        // The outer iterator `Ok` case could be (0, None) as we don't know its sizeHint yet.
        val outer =
            run {
                val matchVal = Pair(0, null)
                when {
                    matchVal.first == 0 && matchVal.second != null && matchVal.second == 0 -> Pair(0, 0)
                    else -> Pair(0, null)
                }
            }
        return add(add(innerFront, innerBack), outer)
    }

    public open fun nextBack(): Result<Item, E>? {
        while (true) {
            // Handle the back inner iterator.
            when (val matchVal = this.innerBack) {
                null -> {}
                else -> {
                    val inner = matchVal
                    when (val matchVal1 = inner.nextBack()) {
                        null -> {}
                        else -> {
                            val item = matchVal1
                            return Result.Ok(item)
                        }
                    }
                    // This is necessary for the iterator to implement `FusedIterator`
                    // with only the original iterator being fused.
                    this.innerBack = null
                }
            }
            when (val matchVal2 = this.iter.nextBack()) {
                is Result.Ok -> {
                    val ok = matchVal2.okValue()
                    this.innerBack = ok.intoIter()
                }
                is Result.Err -> {
                    val e = matchVal2.errValue()
                    return Result.Err(e)
                }
                null -> {
                    // Handle the front inner iterator.
                    when (val matchVal3 = this.innerFront) {
                        null -> {
                            return null
                        }
                        else -> {
                            val inner1 = matchVal3
                            when (val matchVal4 = inner1.nextBack()) {
                                null -> {}
                                else -> {
                                    val item1 = matchVal4
                                    return Result.Ok(item1)
                                }
                            }
                            // This is necessary for the iterator to implement `FusedIterator`
                            // with only the original iterator being fused.
                            this.innerFront = null
                        }
                    }
                }
            }
        }
    }

    public open fun <B> rfold(init: B, f: (B, Result<Item, E>) -> B): B {
        // Back
        var acc =
            when (val matchVal = this.innerBack) {
                null -> init
                else -> {
                    val x = matchVal
                    x.rfold(init, { a, o -> f(a, Result.Ok(o)) })
                }
            }
        acc = this.iter.rfold(acc, { acc1, x1 -> when (x1) { is Result.Ok -> {
            val it = x1.okValue()
            it.intoIter().rfold(acc1, { a, o -> f(a, Result.Ok(o)) })
        }; is Result.Err -> {
            val e = x1.errValue()
            f(acc1, Result.Err(e))
        } } })
        // Front
        return when (val matchVal1 = this.innerFront) {
            null -> acc
            else -> {
                val x1 = matchVal1
                x1.rfold(acc, { a, o -> f(a, Result.Ok(o)) })
            }
        }
    }

    public open fun clone(): FlattenOk<I, T, E, Item, IntoIter> = FlattenOk<I, T, E>(iter = this.iter.clone(), innerFront = this.innerFront, innerBack = this.innerBack)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "FlattenOk").field("iter", this.iter).field("inner_front", this.innerFront).field("inner_back", this.innerBack).finish(); Result.Ok<Unit, Error>(Unit) }

    /**
     * Only the iterator being flattened needs to implement [FusedIterator].
     */

    public companion object
}
