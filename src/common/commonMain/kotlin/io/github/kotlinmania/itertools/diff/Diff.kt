// port-lint: source diff.rs
package io.github.kotlinmania.itertools.diff

import io.github.kotlinmania.itertools.adaptors.PutBack
import io.github.kotlinmania.itertools.adaptors.putBack
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugTuple
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.result.Result

// "Diff"ing iterators for caching elements to sequential collections without requiring the new
// elements' iterator to be `Clone`.
//
// [Diff] (produced by the [diffWith] function)
// describes the difference between two non-`Clone` iterators `I` and `J` after breaking ASAP from
// a lock-step comparison.

/**
 * A type returned by the [diffWith] function.
 *
 * `Diff` represents the way in which the elements yielded by the iterator `I` differ to some
 * iterator `J`.
 */
public sealed class Diff<I, J, Item> {
    /**
     * The index of the first non-matching element along with both iterator's remaining elements
     * starting with the first mis-match.
     */
    public class FirstMismatch<I, J, Item> internal constructor(public var field0: Int, field1CtorArg: PutBack<I, Item>, field2CtorArg: PutBack<J, Item>) : Diff<I, J, Item>() {
        public var field1: PutBack<I, Item> = field1CtorArg
            internal set
        public var field2: PutBack<J, Item> = field2CtorArg
            internal set

        public operator fun component1(): Int = this.field0

        public operator fun component2(): PutBack<I, Item> = this.field1

        public operator fun component3(): PutBack<J, Item> = this.field2

        public fun copy(field0: Int = this.field0, field1: PutBack<I, Item> = this.field1, field2: PutBack<J, Item> = this.field2): FirstMismatch<I, J, Item> = FirstMismatch<I, J, Item>(field0 = field0, field1CtorArg = field1, field2CtorArg = field2)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FirstMismatch<*, *>) return false
            if (this.field0 != other.field0) return false
            if (this.field1 != other.field1) return false
            if (this.field2 != other.field2) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.field0.hashCode()
            result = 31 * result + this.field1.hashCode()
            result = 31 * result + this.field2.hashCode()
            return result
        }

        public companion object {
            public operator fun <I, J, Item> invoke(
                field0: Int,
                field1: PutBack<I, Item>,
                field2: PutBack<J, Item>,
            ): FirstMismatch<I, J, Item> = FirstMismatch<I, J, Item>(
                field0 = field0,
                field1CtorArg = field1,
                field2CtorArg = field2,
            )
        }
    }
    /**
     * The total number of elements that were in `J` along with the remaining elements of `I`.
     */
    public class Shorter<I, J, Item> internal constructor(public var field0: Int, field1CtorArg: PutBack<I, Item>) : Diff<I, J, Item>() {
        public var field1: PutBack<I, Item> = field1CtorArg
            internal set

        public operator fun component1(): Int = this.field0

        public operator fun component2(): PutBack<I, Item> = this.field1

        public fun copy(field0: Int = this.field0, field1: PutBack<I, Item> = this.field1): Shorter<I, J, Item> = Shorter<I, J, Item>(field0 = field0, field1CtorArg = field1)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Shorter<*, *>) return false
            if (this.field0 != other.field0) return false
            if (this.field1 != other.field1) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.field0.hashCode()
            result = 31 * result + this.field1.hashCode()
            return result
        }

        public companion object {
            public operator fun <I, J, Item> invoke(
                field0: Int,
                field1: PutBack<I, Item>,
            ): Shorter<I, J, Item> = Shorter<I, J, Item>(
                field0 = field0,
                field1CtorArg = field1,
            )
        }
    }
    /**
     * The total number of elements that were in `I` along with the remaining elements of `J`.
     */
    public class Longer<I, J, Item> internal constructor(public var field0: Int, field1CtorArg: PutBack<J, Item>) : Diff<I, J, Item>() {
        public var field1: PutBack<J, Item> = field1CtorArg
            internal set

        public operator fun component1(): Int = this.field0

        public operator fun component2(): PutBack<J, Item> = this.field1

        public fun copy(field0: Int = this.field0, field1: PutBack<J, Item> = this.field1): Longer<I, J, Item> = Longer<I, J, Item>(field0 = field0, field1CtorArg = field1)

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Longer<*, *>) return false
            if (this.field0 != other.field0) return false
            if (this.field1 != other.field1) return false
            return true
        }

        override fun hashCode(): Int {
            var result = this.field0.hashCode()
            result = 31 * result + this.field1.hashCode()
            return result
        }

        public companion object {
            public operator fun <I, J, Item> invoke(
                field0: Int,
                field1: PutBack<J, Item>,
            ): Longer<I, J, Item> = Longer<I, J, Item>(
                field0 = field0,
                field1CtorArg = field1,
            )
        }
    }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> =
        when (this) {
            is Diff.FirstMismatch -> {
                val (idx, i, j) = this
                run { DebugTuple(f, "FirstMismatch").field(idx).field(i).field(j).finish(); Result.Ok<Unit, Error>(Unit) }
            }
            is Diff.Shorter -> {
                val (idx1, i1) = this
                run { DebugTuple(f, "Shorter").field(idx1).field(i1).finish(); Result.Ok<Unit, Error>(Unit) }
            }
            is Diff.Longer -> {
                val (idx2, j1) = this
                run { DebugTuple(f, "Longer").field(idx2).field(j1).finish(); Result.Ok<Unit, Error>(Unit) }
            }
        }

    public open fun clone(): Diff<I, J, Item> =
        when (this) {
            is Diff.FirstMismatch -> {
                val (idx, i, j) = this
                Diff.FirstMismatch(idx, i.clone(), j.clone())
            }
            is Diff.Shorter -> {
                val (idx1, i1) = this
                Diff.Shorter(idx1, i1.clone())
            }
            is Diff.Longer -> {
                val (idx2, j1) = this
                Diff.Longer(idx2, j1.clone())
            }
        }
}

/**
 * Compares every element yielded by both `i` and `j` with the given function in lock-step and
 * returns a [Diff] which describes how `j` differs from `i`.
 *
 * If the number of elements yielded by `j` is less than the number of elements yielded by `i`,
 * the number of `j` elements yielded will be returned along with `i`s remaining elements as
 * `Diff.Shorter`.
 *
 * If the two elements of a step differ, the index of those elements along with the remaining
 * elements of both `i` and `j` are returned as `Diff.FirstMismatch`.
 *
 * If `i` becomes exhausted before `j` becomes exhausted, the number of elements in `i` along with
 * the remaining `j` elements will be returned as `Diff.Longer`.
 */
public fun <I, J> diffWith(i: I, j: J, isEqual: (Item, Item) -> Boolean): Diff<IntoIter, IntoIter, Item, Item>? {
    val i1 = i.iterator()
    val j1 = j.iterator()
    var idx = 0
    while (true) {
        val matchVal = i1.next()
        if (matchVal == null) break
        val iElem = matchVal
        when (val matchVal1 = j1.next()) {
            null -> { return Diff.Shorter(idx, putBack(i1).withValue(iElem)) }
            else -> {
                val jElem = matchVal1
                if (!isEqual(iElem, jElem)) {
                    val remainingI = putBack(i1).withValue(iElem)
                    val remainingJ = putBack(j1).withValue(jElem)
                    return Diff.FirstMismatch(idx, remainingI, remainingJ)
                }
            }
        }
        idx += 1
    }
    return j1.next()?.let({ jElem1 -> Diff.Longer(idx, putBack(j1).withValue(jElem1)) })
}
