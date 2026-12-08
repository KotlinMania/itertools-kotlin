// port-lint: source adaptors/coalesce.rs
package io.github.kotlinmania.itertools.adaptors

import io.github.kotlinmania.itertools.sizehint.addScalar
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.option.Option
import io.github.kotlinmania.rustlang.core.result.Result

public open class CoalesceBy<I, F, C, Item, CItem> internal constructor(
    public var iter: I,
    lastCtorArg: Option<CItem?>,
    public var f: F,
) where I : Iterator<Item>, C : CountItem<Item, CItem> {
    /**
     * `last` is `None` while no item have been taken out of `iter` (at definition).
     * Then `last` will be `Some(Some(item))` until `iter` is exhausted,
     * in which case `last` will be `Some(None)`.
     */
    public var last: Option<CItem?> = lastCtorArg
        internal set

    public open fun clone(): CoalesceBy<I, F, C, Item, CItem> = CoalesceBy(last = this.last, iter = this.iter.clone(), f = this.f.clone())

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "CoalesceBy").field("iter", this.iter).field("last", this.last).finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object {
        public operator fun <I, F, C, Item, CItem> invoke(
            iter: I,
            last: Option<CItem?>,
            f: F,
        ): CoalesceBy<I, F, C, Item, CItem> where I : Iterator<Item>, C : CountItem<Item, CItem> = CoalesceBy<I, F, C, Item, CItem>(
            iter = iter,
            lastCtorArg = last,
            f = f,
        )
    }
}

public interface CoalescePredicate<Item, T> {
    public fun coalescePair(t: T, item: Item): Result<T, Pair<T, T>>
}

public fun <Item, CItem, I, F, C> CoalesceBy<I, F, C, Item, CItem>.next(newCFn: (Item) -> CItem): CItem? where I : Iterator<Item>, F : CoalescePredicate<Item, CItem>, C : CountItem<Item, CItem> {
    val iter = this.iter
    val last = this.last
    val f = this.f
    // this fuses the iterator
    val init =
        (when (last) {
            is Option.Some -> {
                var elt = last.value
                try {
                    elt.also { elt = null }
                } finally {
                    last.value = elt
                }
            }
            is Option.None -> {
                last = Option.Some<CItem?>(null)
                (if (iter.hasNext()) iter.next() else null)?.let(newCFn)
            }
        } ?: return null)
    return iter.tryFold(init, { accum, next -> run {
        val matchVal = f.coalescePair(accum, next)
        when (matchVal) { is Result.Ok -> {
            val joined = matchVal.okValue()
            Result.Ok(joined)
        }; is Result.Err -> {
            val last1 = matchVal.errValue().first
            val next1 = matchVal.errValue().second
            last = Option.Some<CItem?>(next1)
            Result.Err(last1)
        } }
    } }, { wArg0: CItem? -> Result.fromOutput<CItem?, Any?>(wArg0) }, { wArg0: Result<Nothing, Any?> -> Result.fromResidual<CItem?, Any?>(wArg0) }).unwrapOrElse({ x -> x })
}

public fun <Item, CItem, I, F, C> CoalesceBy<I, F, C, Item, CItem>.sizeHint(): Pair<Int, Int?> where I : Iterator<Item>, F : CoalescePredicate<Item, CItem>, C : CountItem<Item, CItem> {
    val (low, hi) =
        addScalar(Pair(0, null), (run {
            val matchVal = this.last
            when {
                matchVal is Option.Some && matchVal.value != null -> true
                else -> false
            }
        }).toInt())
    return Pair((if (low > 0) 1 else 0), hi)
}

public fun <Item, CItem, I, F, C, Acc> CoalesceBy<I, F, C, Item, CItem>.fold(acc: Acc, fnAcc: (Acc, CItem) -> Acc, newCFn: (Item) -> CItem): Acc where I : Iterator<Item>, F : CoalescePredicate<Item, CItem>, C : CountItem<Item, CItem> {
    var iter = this.iter
    val last = this.last
    var f = this.f
    return when (val matchVal = last.unwrapOrElse({ (if (iter.hasNext()) iter.next() else null)?.let(newCFn) })) {
        null -> {
            acc
        }
        else -> {
            val last1 = matchVal
            val (last2, acc1) =
                iter.fold(Pair(last1, acc), { (last2, acc1), elt ->
                    run {
                        val matchVal1 = f.coalescePair(last2, elt)
                        when (matchVal1) { is Result.Ok -> {
                            val joined = matchVal1.okValue()
                            Pair(joined, acc1)
                        }; is Result.Err -> {
                            val last3 = matchVal1.errValue().first
                            val next = matchVal1.errValue().second
                            Pair(next, fnAcc(acc1, last3))
                        } }
                    }
                })
            fnAcc(acc1, last2)
        }
    }
}

public open class NoCount {
    public companion object
}

public open class WithCount {
    public companion object
}

public interface CountItem<T, out CItem> {
    public fun new(t: T): CItem
}

public fun <T> countItemNewNoCount(t: T): T = t

public fun <T> countItemNewWithCount(t: T): Pair<Int, T> = Pair(1, t)

/**
 * An iterator adaptor that may join together adjacent elements.
 *
 * See [`coalesce`](Itertools.coalesce) for more information.
 */
public typealias Coalesce<I, F> = CoalesceBy<I, F, NoCount, Item, T>

public fun <Item, T> ((T, Item) -> Result<T, Pair<T, T>>).coalescePair(t: T, item: Item): Result<T, Pair<T, T>> = this(t, item)

/**
 * Create a new `Coalesce`.
 */
public fun <Item, I, F> coalesce(iter: I, f: F): Coalesce<I, F> where I : Iterator<Item> = Coalesce(last = null, iter = iter, f = f)

/**
 * An iterator adaptor that removes repeated duplicates, determining equality using a comparison function.
 *
 * See [`dedupBy`](Itertools.dedupBy) or [`dedup`](Itertools.dedup) for more information.
 */
public typealias DedupBy<I, Pred> = CoalesceBy<I, DedupPred2CoalescePred<Pred>, NoCount, Item, T>

public open class DedupPred2CoalescePred<DP>(
    public var value: DP,
) {
    public var field0: DP
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): DedupPred2CoalescePred<DP> = DedupPred2CoalescePred(value)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "DedupPred2CoalescePred").finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

public interface DedupPredicate<T> {
    public fun dedupPair(a: T, b: T): Boolean
}

public fun <DP, T> DedupPred2CoalescePred<DP>.coalescePair(t: T, item: T): Result<T, Pair<T, T>> where DP : DedupPredicate<T> =
    if (this.value.dedupPair(t, item)) {
        Result.Ok<T, Pair<T, T>>(t)
    } else {
        Result.Err<T, Pair<T, T>>(Pair(t, item))
    }

public class DedupPred2CoalescePredCoalescePredicateAdapter<DP, T>(
    public val value: DedupPred2CoalescePred<DP>,
) : CoalescePredicate<T, T> where DP : DedupPredicate<T> {
    public override fun coalescePair(t: T, item: T): Result<T, Pair<T, T>> = this.value.coalescePair(t, item)
}

public fun <DP, T> DedupPred2CoalescePred<DP>.asCoalescePredicate(): CoalescePredicate<T, T> where DP : DedupPredicate<T> = DedupPred2CoalescePredCoalescePredicateAdapter<DP, T>(this)

public open class DedupEq {
    public open fun clone(): DedupEq = DedupEq()

    public companion object
}

public fun <T> DedupEq.dedupPair(a: T, b: T): Boolean = a == b

public fun <T> ((T, T) -> Boolean).dedupPair(a: T, b: T): Boolean = this(a, b)

/**
 * Create a new `DedupBy`.
 */
public fun <Item, I, Pred> dedupBy(iter: I, dedupPred: Pred): DedupBy<I, Pred> where I : Iterator<Item> = DedupBy(last = null, iter = iter, f = DedupPred2CoalescePred(dedupPred))

/**
 * An iterator adaptor that removes repeated duplicates.
 *
 * See [`dedup`](Itertools.dedup) for more information.
 */
public typealias Dedup<I> = DedupBy<I, DedupEq>

/**
 * Create a new `Dedup`.
 */
public fun <Item, I> dedup(iter: I): Dedup<I> where I : Iterator<Item> = dedupBy(iter, DedupEq())

/**
 * An iterator adaptor that removes repeated duplicates, while keeping a count of how many
 * repeated elements were present. This will determine equality using a comparison function.
 *
 * See [`dedupByWithCount`](Itertools.dedupByWithCount) or
 * [`dedupWithCount`](Itertools.dedupWithCount) for more information.
 */
public typealias DedupByWithCount<I, Pred> = CoalesceBy<I, DedupPredWithCount2CoalescePred<Pred>, WithCount, Item, Pair<Int, T>>

public open class DedupPredWithCount2CoalescePred<DP>(
    public var value: DP,
) {
    public var field0: DP
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): DedupPredWithCount2CoalescePred<DP> = DedupPredWithCount2CoalescePred(value)

    public companion object
}

public fun <DP, T> DedupPredWithCount2CoalescePred<DP>.coalescePair(tupleArg0: Pair<Int, T>, item: T): Result<Pair<Int, T>, Pair<Pair<Int, T>, Pair<Int, T>>> where DP : DedupPredicate<T> {
    val (c, t) = tupleArg0
    return if (this.value.dedupPair(t, item)) {
        Result.Ok<Pair<Int, T>, Pair<Any?, Pair<Int, T>>>(Pair(c + 1, t))
    } else {
        Result.Err<Pair<Int, T>, Pair<Any?, Pair<Int, T>>>(Pair(Pair(c, t), Pair(1, item)))
    }
}

public class DedupPredWithCount2CoalescePredCoalescePredicateAdapter<DP, T>(
    public val value: DedupPredWithCount2CoalescePred<DP>,
) : CoalescePredicate<T, Pair<Int, T>> where DP : DedupPredicate<T> {
    public override fun coalescePair(tupleArg0: Pair<Int, T>, item: T): Result<Pair<Int, T>, Pair<Pair<Int, T>, Pair<Int, T>>> = this.value.coalescePair(tupleArg0, item)
}

public fun <DP, T> DedupPredWithCount2CoalescePred<DP>.asCoalescePredicate(): CoalescePredicate<T, Pair<Int, T>> where DP : DedupPredicate<T> = DedupPredWithCount2CoalescePredCoalescePredicateAdapter<DP, T>(this)

/**
 * An iterator adaptor that removes repeated duplicates, while keeping a count of how many
 * repeated elements were present.
 *
 * See [`dedupWithCount`](Itertools.dedupWithCount) for more information.
 */
public typealias DedupWithCount<I> = DedupByWithCount<I, DedupEq>

/**
 * Create a new `DedupByWithCount`.
 */
public fun <Item, I, Pred> dedupByWithCount(iter: I, dedupPred: Pred): DedupByWithCount<I, Pred> where I : Iterator<Item> = DedupByWithCount(last = null, iter = iter, f = DedupPredWithCount2CoalescePred(dedupPred))

/**
 * Create a new `DedupWithCount`.
 */
public fun <Item, I> dedupWithCount(iter: I): DedupWithCount<I> where I : Iterator<Item> = dedupByWithCount(iter, DedupEq())
