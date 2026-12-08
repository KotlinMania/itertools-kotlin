// port-lint: source merge_join.rs
package io.github.kotlinmania.itertools.mergejoin

import io.github.kotlinmania.either.Either
import io.github.kotlinmania.itertools.adaptors.PutBack
import io.github.kotlinmania.itertools.adaptors.putBack
import io.github.kotlinmania.itertools.eitherorboth.EitherOrBoth
import io.github.kotlinmania.itertools.sizehint.SizeHint
import io.github.kotlinmania.itertools.sizehint.add
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.cmp.max
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.iter.adapters.fuse.Fuse
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.result.Result

public open class MergeLte {
    public open fun clone(): MergeLte = MergeLte()

    public companion object
}

/**
 * An iterator adaptor that merges the two base iterators in ascending order.
 * If both base iterators are sorted (ascending), the result is sorted.
 *
 * Iterator element type is `I.Item`.
 *
 * See [`merge`](Itertools.mergeBy) for more information.
 */
public typealias Merge<I, J> = MergeBy<I, J, MergeLte, Item, Item>

/**
 * Create an iterator that merges elements in `i` and `j`.
 *
 * [IntoIterator] enabled version of [`Itertools.merge`](Itertools.merge).
 *
 * ```kotlin
 * import itertools.merge
 *
 * for (elt in merge(listOf(1, 2, 3), listOf(2, 3, 4))) {
 *     // loop body
 * }
 * ```
 */
public fun <I, J> merge(i: I, j: J): Merge<IntoIter, IntoIter> where J : Iterable<Item> = mergeByNew(i, j, MergeLte())

/**
 * An iterator adaptor that merges the two base iterators in ascending order.
 * If both base iterators are sorted (ascending), the result is sorted.
 *
 * Iterator element type is `I.Item`.
 *
 * See [`mergeBy`](Itertools.mergeBy) for more information.
 */
public open class MergeBy<I : Iterator<Item>, J : Iterator<Item>, F, Item> internal constructor(
    leftCtorArg: PutBack<Fuse<I>, Item>,
    rightCtorArg: PutBack<Fuse<J>, Item>,
    public var cmpFn: F,
) {
    public var left: PutBack<Fuse<I>, Item> = leftCtorArg
        internal set

    public var right: PutBack<Fuse<J>, Item> = rightCtorArg
        internal set

    public open fun clone(): MergeBy<I, J, F, Item> = MergeBy(left = this.left.clone(), right = this.right.clone(), cmpFn = this.cmpFn.clone())

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "MergeBy").field("left", this.left).field("right", this.right).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun <I : Iterator<Item>, J : Iterator<Item>, F, Item> invoke(
            left: PutBack<Fuse<I>, Item>,
            right: PutBack<Fuse<J>, Item>,
            cmpFn: F,
        ): MergeBy<I, J, F, Item> = MergeBy<I, J, F, Item>(
            leftCtorArg = left,
            rightCtorArg = right,
            cmpFn = cmpFn,
        )
    }
}

/**
 * Create a `MergeBy` iterator.
 */
public fun <I, J, F> mergeByNew(a: I, b: J, cmp: F): MergeBy<IntoIter, Iterator<Item>, F, Item, Item> where J : Iterable<Item> = MergeBy(left = putBack(a.iterator().fuse()), right = putBack(b.iterator().fuse()), cmpFn = cmp)

/**
 * Return an iterator adaptor that merge-joins items from the two base iterators in ascending order.
 *
 * [IntoIterator] enabled version of [Itertools.mergeJoinBy].
 */
public fun <I, J, T> mergeJoinBy(left: I, right: J, cmpFn: (Item, Item) -> T): MergeJoinBy<IntoIter, IntoIter, (Item, Item) -> T> = MergeBy(left = putBack(left.iterator().fuse()), right = putBack(right.iterator().fuse()), cmpFn = MergeFuncLR(cmpFn, PhantomData()))

/**
 * An iterator adaptor that merge-joins items from the two base iterators in ascending order.
 *
 * See [`mergeJoinBy`](Itertools.mergeJoinBy) for more information.
 */
public typealias MergeJoinBy<I, J, F> = MergeBy<I, J, MergeFuncLR<F, T>, Item, Item>

public open class MergeFuncLR<F, T>(
    public var field0: F,
    public var field1: PhantomData<T>,
) {
    public open fun clone(): MergeFuncLR<F, T> = MergeFuncLR(field0, field1)

    public companion object
}

public interface FuncLR<L, R, out T>

public interface OrderingOrBool<L, R, out MergeResult> {
    public fun left(left: L): MergeResult

    public fun right(right: R): MergeResult

    public fun merge(left: L, right: R): Pair<Either<L, R>?, MergeResult>

    public fun sizeHint(left: SizeHint, right: SizeHint): SizeHint
}

public fun <L, R> orderingOrBoolLeftMergeFuncLRFOrdering(left: L): EitherOrBoth<L, R> = left.left()

public fun <L, R> orderingOrBoolRightMergeFuncLRFOrdering(right: R): EitherOrBoth<L, R> = right.right()

public fun <L, R> (MergeFuncLR<(L, R) -> Ordering, Ordering>).merge(left: L, right: R): Pair<Either<L, R>?, EitherOrBoth<L, R>> =
    when (this.field0(left, right)) {
        Ordering.Equal -> Pair(null, left.both(right))
        Ordering.Less -> Pair(Either.Right(right), left.left())
        Ordering.Greater -> Pair(Either.Left(left), right.right())
    }

public fun <L, R> orderingOrBoolSizeHintMergeFuncLRFOrdering(left: SizeHint, right: SizeHint): SizeHint {
    val (aLower, aUpper) = left
    val (bLower, bUpper) = right
    val lower = max(aLower, bLower)
    val upper =
        run {
            val matchVal = Pair(aUpper, bUpper)
            when {
                matchVal.first != null && matchVal.second != null -> {
                    val x = matchVal.first!!
                    val y = matchVal.second!!
                    x.checkedAdd(y)
                }
                else -> null
            }
        }
    return Pair(lower, upper)
}

public fun <L, R> orderingOrBoolLeftMergeFuncLRFBoolean(left: L): Either<L, R> = Either.Left(left)

public fun <L, R> orderingOrBoolRightMergeFuncLRFBoolean(right: R): Either<L, R> = Either.Right(right)

public fun <L, R> (MergeFuncLR<(L, R) -> Boolean, Boolean>).mergeLR(left: L, right: R): Pair<Either<L, R>?, Either<L, R>> =
    if (this.field0(left, right)) {
        Pair(Either.Right(right), Either.Left(left))
    } else {
        Pair(Either.Left(left), Either.Right(right))
    }

public fun <L, R> orderingOrBoolSizeHintMergeFuncLRFBoolean(left: SizeHint, right: SizeHint): SizeHint {
    // Not ExactSizeIterator because size may be larger than Int
    return add(left, right)
}

public fun <T> orderingOrBoolLeftF(left: T): T = left

public fun <T> orderingOrBoolRightF(right: T): T = right

public fun <T> ((T, T) -> Boolean).merge(left: T, right: T): Pair<Either<T, T>?, T> =
    if (this(left, right)) {
        Pair(Either.Right(right), left)
    } else {
        Pair(Either.Left(left), right)
    }

public fun <T> orderingOrBoolSizeHintF(left: SizeHint, right: SizeHint): SizeHint {
    // Not ExactSizeIterator because size may be larger than Int
    return add(left, right)
}

public fun <T> orderingOrBoolLeftMergeLte(left: T): T = left

public fun <T> orderingOrBoolRightMergeLte(right: T): T = right

public fun <T> MergeLte.merge(left: T, right: T): Pair<Either<T, T>?, T> =
    if ((kmCompareValues(left, right) <= 0)) {
        Pair(Either.Right(right), left)
    } else {
        Pair(Either.Left(left), right)
    }

public fun <T> orderingOrBoolSizeHintMergeLte(left: SizeHint, right: SizeHint): SizeHint {
    // Not ExactSizeIterator because size may be larger than Int
    return add(left, right)
}

public fun <ItemI, ItemJ, MergeResult, I, J, F> MergeBy<I, J, F, ItemI, ItemJ>.next(leftFFn: (ItemI) -> MergeResult = { wArg0 -> wArg0 }, rightFFn: (ItemJ) -> MergeResult = { wArg0 -> wArg0 }): MergeResult? where F : OrderingOrBool<ItemI, ItemJ, MergeResult> =
    run {
        val matchVal = Pair(this.left.next(), this.right.next())
        when {
            matchVal.first == null && matchVal.second == null -> null
            matchVal.first != null && matchVal.second == null -> {
                val left = matchVal.first!!
                leftFFn(left)
            }
            matchVal.first == null && matchVal.second != null -> {
                val right = matchVal.second!!
                rightFFn(right)
            }
            else -> {
                val left1 = matchVal.first!!
                val right1 = matchVal.second!!
                val (notNext, next) = this.cmpFn.merge(left1, right1)
                when (notNext) {
                    is Either.Left -> {
                        check(notNext is Either.Left)
                        val (l) = notNext
                        this.left.putBack(l)
                    }
                    is Either.Right -> {
                        check(notNext is Either.Right)
                        val (r) = notNext
                        this.right.putBack(r)
                    }
                    null -> Unit
                }
                next
            }
        }
    }

public fun <ItemI, ItemJ, MergeResult, I, J, F, B> MergeBy<I, J, F, ItemI, ItemJ>.fold(init: B, f: (B, MergeResult) -> B, leftFFn: (ItemI) -> MergeResult = { wArg0 -> wArg0 }, rightFFn: (ItemJ) -> MergeResult = { wArg0 -> wArg0 }): B where F : OrderingOrBool<ItemI, ItemJ, MergeResult> {
    var acc = init
    var left = this.left.next()
    var right = this.right.next()
    while (true) {
        run {
            val matchVal = Pair(left, right)
            when {
                matchVal.first != null && matchVal.second != null -> {
                    val l = matchVal.first!!
                    val r = matchVal.second!!
                    run {
                        val matchVal1 = this.cmpFn.merge(l, r)
                        when {
                            matchVal1.first != null && matchVal1.first is Either.Right -> {
                                val (r1) = matchVal1.first!! as Either.Right<*, *>
                                val x = matchVal1.second
                                acc = f(acc, x)
                                left = this.left.next()
                                right = r1
                            }
                            matchVal1.first != null && matchVal1.first is Either.Left -> {
                                val (l1) = matchVal1.first!! as Either.Left<*, *>
                                val x1 = matchVal1.second
                                acc = f(acc, x1)
                                left = l1
                                right = this.right.next()
                            }
                            else -> {
                                val x2 = matchVal1.second
                                acc = f(acc, x2)
                                left = this.left.next()
                                right = this.right.next()
                            }
                        }
                    }
                }
                matchVal.first != null && matchVal.second == null -> {
                    val l2 = matchVal.first!!
                    this.left.putBack(l2)
                    acc = this.left.fold(acc, { acc1, x3 -> f(acc1, leftFFn(x3)) })
                    break
                }
                matchVal.first == null && matchVal.second != null -> {
                    val r2 = matchVal.second!!
                    this.right.putBack(r2)
                    acc = this.right.fold(acc, { acc1, x3 -> f(acc1, rightFFn(x3)) })
                    break
                }
                else -> {
                    break
                }
            }
        }
    }
    return acc
}

public fun <ItemI, ItemJ, MergeResult, I, J, F> MergeBy<I, J, F, ItemI, ItemJ>.sizeHint(sizeHintFFn: (SizeHint, SizeHint) -> SizeHint): SizeHint where F : OrderingOrBool<ItemI, ItemJ, MergeResult> = sizeHintFFn(this.left.sizeHint(), this.right.sizeHint())

public fun <ItemI, ItemJ, MergeResult, I, J, F> MergeBy<I, J, F, ItemI, ItemJ>.nth(n: Int, leftFFn: (ItemI) -> MergeResult = { wArg0 -> wArg0 }, rightFFn: (ItemJ) -> MergeResult = { wArg0 -> wArg0 }): MergeResult? where F : OrderingOrBool<ItemI, ItemJ, MergeResult> {
    var n1 = n
    return run loopBlock0@{
        while (true) {
            if (n1 == 0) {
                return@loopBlock0 this.next(leftFFn, rightFFn)
            }
            n1 -= 1
            run {
                val matchVal = Pair(this.left.next(), this.right.next())
                when {
                    matchVal.first == null && matchVal.second == null -> { return@loopBlock0 null }
                    matchVal.first != null && matchVal.second == null -> { return@loopBlock0 this.left.nth(n1)?.let(leftFFn) }
                    matchVal.first == null && matchVal.second != null -> { return@loopBlock0 this.right.nth(n1)?.let(rightFFn) }
                    else -> {
                        val left = matchVal.first!!
                        val right = matchVal.second!!
                        val (notNext, _) = this.cmpFn.merge(left, right)
                        when (notNext) {
                            is Either.Left -> {
                                check(notNext is Either.Left)
                                val (l) = notNext
                                this.left.putBack(l)
                            }
                            is Either.Right -> {
                                check(notNext is Either.Right)
                                val (r) = notNext
                                this.right.putBack(r)
                            }
                            null -> Unit
                        }
                    }
                }
            }
        }
        error("unreachable")
    }
}
