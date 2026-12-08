// port-lint: source either_or_both.rs
package io.github.kotlinmania.itertools.eitherorboth

import io.github.kotlinmania.either.Either
import io.github.kotlinmania.itertools.eitherorboth.EitherOrBoth.*
import io.github.kotlinmania.rustlang.core.hint.unreachableUnchecked
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.mutPtrFromRustCast
import io.github.kotlinmania.rustlang.core.ptr.read
import io.github.kotlinmania.rustlang.core.ptr.write

/**
 * Value that either holds a single A or B, or both.
 */
public sealed class EitherOrBoth<A, B> {
    /**
     * Both values are present.
     */
    public data class Both<A, B>(public var field0: A, public var field1: B) : EitherOrBoth<A, B>()
    /**
     * Only the left value of type `A` is present.
     */
    public data class Left<A, B>(public var value: A) : EitherOrBoth<A, B>()
    /**
     * Only the right value of type `B` is present.
     */
    public data class Right<A, B>(public var value: B) : EitherOrBoth<A, B>()

    public fun rustEquals(other: EitherOrBoth<A, B>): Boolean = this == other

    /**
     * If `Left`, or `Both`, return true. Otherwise, return false.
     */
    public open fun hasLeft(): Boolean = this.asRef().left() != null

    /**
     * If `Right`, or `Both`, return true, otherwise, return false.
     */
    public open fun hasRight(): Boolean = this.asRef().right() != null

    /**
     * If `Left`, return true. Otherwise, return false.
     * Exclusive version of [`hasLeft`](EitherOrBoth.hasLeft).
     */
    public open fun isLeft(): Boolean =
        when (this) {
            is Left -> true
            else -> false
        }

    /**
     * If `Right`, return true. Otherwise, return false.
     * Exclusive version of [`hasRight`](EitherOrBoth.hasRight).
     */
    public open fun isRight(): Boolean =
        when (this) {
            is Right -> true
            else -> false
        }

    /**
     * If `Both`, return true. Otherwise, return false.
     */
    public open fun isBoth(): Boolean = this.asRef().both() != null

    /**
     * If `Left`, or `Both`, return `Some` with the left value. Otherwise, return `None`.
     */
    public open fun left(): A? =
        when (this) {
            is Left -> {
                val (left) = this
                left
            }
            is Both -> {
                val (left1, _) = this
                left1
            }
            else -> null
        }

    /**
     * If `Right`, or `Both`, return `Some` with the right value. Otherwise, return `None`.
     */
    public open fun right(): B? =
        when (this) {
            is Right -> {
                val (right) = this
                right
            }
            is Both -> {
                val (_, right1) = this
                right1
            }
            else -> null
        }

    /**
     * Return tuple of options corresponding to the left and right value respectively
     *
     * If `Left` return `(Some(..), None)`, if `Right` return `(None, Some(..))`, else return
     * `(Some(..), Some(..))`
     */
    public open fun leftAndRight(defaultAFn: () -> A, defaultBFn: () -> B): Pair<A?, B?> = this.mapAny({ it }, { it }).orDefault({ L.default() }, { R.default() })

    /**
     * If `Left`, return `Some` with the left value. If `Right` or `Both`, return `None`.
     *
     * # Examples
     *
     * ```kotlin
     * // On the `Left` variant.
     * val x = Left("bonjour")
     * check(x.justLeft() == "bonjour")
     * // On the `Right` variant.
     * val x1 = Right("hola")
     * check(x1.justLeft() == null)
     * // On the `Both` variant.
     * val x2 = Both("bonjour", "hola")
     * check(x2.justLeft() == null)
     * ```
     */
    public open fun justLeft(): A? =
        when (this) {
            is Left -> {
                val (left) = this
                left
            }
            else -> null
        }

    /**
     * If `Right`, return `Some` with the right value. If `Left` or `Both`, return `None`.
     *
     * # Examples
     *
     * ```kotlin
     * // On the `Left` variant.
     * val x = Left("auf wiedersehen")
     * check(x.justLeft() == "auf wiedersehen")
     * // On the `Right` variant.
     * val x1 = Right("adios")
     * check(x1.justLeft() == null)
     * // On the `Both` variant.
     * val x2 = Both("auf wiedersehen", "adios")
     * check(x2.justLeft() == null)
     * ```
     */
    public open fun justRight(): B? =
        when (this) {
            is Right -> {
                val (right) = this
                right
            }
            else -> null
        }

    /**
     * If `Both`, return `Some` containing the left and right values. Otherwise, return `None`.
     */
    public open fun both(): Pair<A, B>? =
        when (this) {
            is Both -> {
                val (a, b) = this
                Pair(a, b)
            }
            else -> null
        }

    /**
     * If `Left` or `Both`, return the left value. Otherwise, convert the right value and return it.
     */
    public open fun intoLeft(): A =
        when (this) {
            is Left -> {
                val (a) = this
                a
            }
            is Both -> {
                val (a1, _) = this
                a1
            }
            is Right -> {
                val (b) = this
                b.into()
            }
        }

    /**
     * If `Right` or `Both`, return the right value. Otherwise, convert the left value and return it.
     */
    public open fun intoRight(): B =
        when (this) {
            is Right -> {
                val (b) = this
                b
            }
            is Both -> {
                val (_, b1) = this
                b1
            }
            is Left -> {
                val (a) = this
                a.into()
            }
        }

    /**
     * Converts from `EitherOrBoth<A, B>` to `EitherOrBoth<A, B>`.
     */
    public open fun asRef(): EitherOrBoth<A, B> =
        when (this) {
            is Left -> {
                val (left) = this
                Left(left)
            }
            is Right -> {
                val (right) = this
                Right(right)
            }
            is Both -> {
                val (left1, right1) = this
                Both(left1, right1)
            }
        }

    /**
     * Converts from `EitherOrBoth<A, B>` to `EitherOrBoth<A, B>`.
     */
    public open fun asMut(): EitherOrBoth<A, B> =
        when (this) {
            is Left -> {
                val (left) = this
                Left(left)
            }
            is Right -> {
                val (right) = this
                Right(right)
            }
            is Both -> {
                val (left1, right1) = this
                Both(left1, right1)
            }
        }

    /**
     * Converts from `EitherOrBoth<A, B>` to `EitherOrBoth<_, _>` using the [Deref] trait.
     */
    public open fun asDeref(): EitherOrBoth<Target, Target> =
        when (this) {
            is Left -> {
                val (left) = this
                Left(left)
            }
            is Right -> {
                val (right) = this
                Right(right)
            }
            is Both -> {
                val (left1, right1) = this
                Both(left1, right1)
            }
        }

    /**
     * Converts from `EitherOrBoth<A, B>` to `EitherOrBoth<_, _>` using the [DerefMut] trait.
     */
    public open fun asDerefMut(): EitherOrBoth<Target, Target> =
        when (this) {
            is Left -> {
                val (left) = this
                Left(left)
            }
            is Right -> {
                val (right) = this
                Right(right)
            }
            is Both -> {
                val (left1, right1) = this
                Both(left1, right1)
            }
        }

    /**
     * Convert `EitherOrBoth<A, B>` to `EitherOrBoth<B, A>`.
     */
    public open fun flip(): EitherOrBoth<B, A> =
        when (this) {
            is Left -> {
                val (a) = this
                Right(a)
            }
            is Right -> {
                val (b) = this
                Left(b)
            }
            is Both -> {
                val (a1, b1) = this
                Both(b1, a1)
            }
        }

    /**
     * Apply the function `f` on the value `a` in `Left(a)` or `Both(a, b)` variants. If it is
     * present rewrapping the result in `self`s original variant.
     */
    public open fun <M> mapLeft(f: (A) -> M): EitherOrBoth<M, B> =
        when (this) {
            is Both -> {
                val (a, b) = this
                Both(f(a), b)
            }
            is Left -> {
                val (a1) = this
                Left(f(a1))
            }
            is Right -> {
                val (b1) = this
                Right(b1)
            }
        }

    /**
     * Apply the function `f` on the value `b` in `Right(b)` or `Both(a, b)` variants.
     * If it is present rewrapping the result in `self`s original variant.
     */
    public open fun <M> mapRight(f: (B) -> M): EitherOrBoth<A, M> =
        when (this) {
            is Left -> {
                val (a) = this
                Left(a)
            }
            is Right -> {
                val (b) = this
                Right(f(b))
            }
            is Both -> {
                val (a1, b1) = this
                Both(a1, f(b1))
            }
        }

    /**
     * Apply the functions `f` and `g` on the value `a` and `b` respectively;
     * found in `Left(a)`, `Right(b)`, or `Both(a, b)` variants.
     * The Result is rewrapped `self`s original variant.
     */
    public open fun <L, R> mapAny(f: (A) -> L, g: (B) -> R): EitherOrBoth<L, R> =
        when (this) {
            is Left -> {
                val (a) = this
                Left(f(a))
            }
            is Right -> {
                val (b) = this
                Right(g(b))
            }
            is Both -> {
                val (a1, b1) = this
                Both(f(a1), g(b1))
            }
        }

    /**
     * Apply the function `f` on the value `a` in `Left(a)` or `Both(a, _)` variants if it is
     * present.
     */
    public open fun <L> leftAndThen(f: (A) -> EitherOrBoth<L, B>): EitherOrBoth<L, B> =
        when (this) {
            is Left -> {
                val (a) = this
                f(a)
            }
            is Both -> {
                val (a1, _) = this
                f(a1)
            }
            is Right -> {
                val (b) = this
                Right(b)
            }
        }

    /**
     * Apply the function `f` on the value `b`
     * in `Right(b)` or `Both(_, b)` variants if it is present.
     */
    public open fun <R> rightAndThen(f: (B) -> EitherOrBoth<A, R>): EitherOrBoth<A, R> =
        when (this) {
            is Left -> {
                val (a) = this
                Left(a)
            }
            is Right -> {
                val (b) = this
                f(b)
            }
            is Both -> {
                val (_, b1) = this
                f(b1)
            }
        }

    /**
     * Returns a tuple consisting of the `l` and `r` in `Both(l, r)`, if present.
     * Otherwise, returns the wrapped value for the present element, and the supplied
     * value for the other. The first (`l`) argument is used for a missing `Left`
     * value. The second (`r`) argument is used for a missing `Right` value.
     *
     * Arguments passed to `or` are eagerly evaluated; if you are passing
     * the result of a function call, it is recommended to use [orElse],
     * which is lazily evaluated.
     *
     * [orElse]: EitherOrBoth.orElse
     *
     * # Examples
     *
     * ```kotlin
     * check(EitherOrBoth.Both("tree", 1).or("stone", 5) == Pair("tree", 1))
     * check(EitherOrBoth.Left("tree").or("stone", 5) == Pair("tree", 5))
     * check(EitherOrBoth.Right(1).or("stone", 5) == Pair("stone", 1))
     * ```
     */
    public open fun or(l: A, r: B): Pair<A, B> =
        when (this) {
            is Left -> {
                val (innerL) = this
                Pair(innerL, r)
            }
            is Right -> {
                val (innerR) = this
                Pair(l, innerR)
            }
            is Both -> {
                val (innerL1, innerR1) = this
                Pair(innerL1, innerR1)
            }
        }

    /**
     * Returns a tuple consisting of the `l` and `r` in `Both(l, r)`, if present.
     * Otherwise, returns the wrapped value for the present element, and the [`default`](Default.default)
     * for the other.
     */
    public open fun orDefault(defaultAFn: () -> A, defaultBFn: () -> B): Pair<A, B> =
        when (this) {
            is Left -> {
                val (l) = this
                Pair(l, defaultBFn())
            }
            is Right -> {
                val (r) = this
                Pair(defaultAFn(), r)
            }
            is Both -> {
                val (l1, r1) = this
                Pair(l1, r1)
            }
        }

    /**
     * Returns a tuple consisting of the `l` and `r` in `Both(l, r)`, if present.
     * Otherwise, returns the wrapped value for the present element, and computes the
     * missing value with the supplied closure. The first argument (`l`) is used for a
     * missing `Left` value. The second argument (`r`) is used for a missing `Right` value.
     *
     * # Examples
     *
     * ```kotlin
     * val k = 10
     * check(EitherOrBoth.Both("tree", 1).orElse({ "stone" }, { 2 * k }) == Pair("tree", 1))
     * check(EitherOrBoth.Left("tree").orElse({ "stone" }, { 2 * k }) == Pair("tree", 20))
     * check(EitherOrBoth.Right(1).orElse({ "stone" }, { 2 * k }) == Pair("stone", 1))
     * ```
     */
    public open fun orElse(l: () -> A, r: () -> B): Pair<A, B> =
        when (this) {
            is Left -> {
                val (innerL) = this
                Pair(innerL, r())
            }
            is Right -> {
                val (innerR) = this
                Pair(l(), innerR)
            }
            is Both -> {
                val (innerL1, innerR1) = this
                Pair(innerL1, innerR1)
            }
        }

    /**
     * Returns a mutable reference to the left value. If the left value is not present,
     * it is replaced with `val`.
     */
    public open fun leftOrInsert(value: A): A = this.leftOrInsertWith({ value })

    /**
     * Returns a mutable reference to the right value. If the right value is not present,
     * it is replaced with `val`.
     */
    public open fun rightOrInsert(value: B): B = this.rightOrInsertWith({ value })

    /**
     * If the left value is not present, replace it the value computed by the closure `f`.
     * Returns a mutable reference to the now-present left value.
     */
    public open fun leftOrInsertWith(f: () -> A): A =
        when (this) {
            is Left -> {
                val (left) = this
                left
            }
            is Both -> {
                val (left1, _) = this
                left1
            }
            is Right -> this.insertLeft(f())
        }

    /**
     * If the right value is not present, replace it the value computed by the closure `f`.
     * Returns a mutable reference to the now-present right value.
     */
    public open fun rightOrInsertWith(f: () -> B): B =
        when (this) {
            is Right -> {
                val (right) = this
                right
            }
            is Both -> {
                val (_, right1) = this
                right1
            }
            is Left -> this.insertRight(f())
        }

    /**
     * Sets the `left` value of this instance, and returns a mutable reference to it.
     * Does not affect the `right` value.
     *
     * # Examples
     * ```kotlin
     * // Overwriting a pre-existing value.
     * var either = Left(0u)
     * check(either.insertLeft(69) == 69)
     * // Inserting a second value.
     * var either1 = Right("no")
     * check(either1.insertLeft("yes") == "yes")
     * check(either1 == Both("yes", "no"))
     * ```
     */
    public open fun insertLeft(value: A): A =
        when (this) {
            is Left -> {
                var (left) = this
                try {
                    left = value
                    left
                } finally {
                                    this.value = left
                }
            }
            is Both -> {
                var (left1, _) = this
                try {
                    left1 = value
                    left1
                } finally {
                                    this.field0 = left1
                }
            }
            is Right -> {
                val (right) = this
                // This is like a map in place operation. We move out of the reference,
                // change the value, and then move back into the reference.
                run {
                    // SAFETY: We know this pointer is valid for reading since we got it from a reference.
                    val right1 = read((mutPtrFromRustCast(right)).asConstPtr(), typeLayoutT = UnresolvedTypeLayout<Any?>())
                    // SAFETY: Again, we know the pointer is valid since we got it from a reference.
                    write(mutPtrFromRustCast(this), Both(value, right1), typeLayoutT = UnresolvedTypeLayout<Any?>())
                }
                if (this is Both) {
                    val (left2, _) = this
                    left2
                } else {
                    // SAFETY: The above pattern will always match, since we just
                    // set `self` equal to `Both`.
                    unreachableUnchecked()
                }
            }
        }

    /**
     * Sets the `right` value of this instance, and returns a mutable reference to it.
     * Does not affect the `left` value.
     *
     * # Examples
     * ```kotlin
     * // Overwriting a pre-existing value.
     * var either = Left(0u)
     * check(either.insertLeft(69) == 69)
     * // Inserting a second value.
     * var either1 = Left("what's")
     * check(either1.insertRight(9 + 10) == 21 - 2)
     * check(either1 == Both("what's", 9 + 10))
     * ```
     */
    public open fun insertRight(value: B): B =
        when (this) {
            is Right -> {
                var (right) = this
                try {
                    right = value
                    right
                } finally {
                                    this.value = right
                }
            }
            is Both -> {
                var (_, right1) = this
                try {
                    right1 = value
                    right1
                } finally {
                                    this.field1 = right1
                }
            }
            is Left -> {
                val (left) = this
                // This is like a map in place operation. We move out of the reference,
                // change the value, and then move back into the reference.
                run {
                    // SAFETY: We know this pointer is valid for reading since we got it from a reference.
                    val left1 = read((mutPtrFromRustCast(left)).asConstPtr(), typeLayoutT = UnresolvedTypeLayout<Any?>())
                    // SAFETY: Again, we know the pointer is valid since we got it from a reference.
                    write(mutPtrFromRustCast(this), Both(left1, value), typeLayoutT = UnresolvedTypeLayout<Any?>())
                }
                if (this is Both) {
                    val (_, right2) = this
                    right2
                } else {
                    // SAFETY: The above pattern will always match, since we just
                    // set `self` equal to `Both`.
                    unreachableUnchecked()
                }
            }
        }

    /**
     * Set `self` to `Both(..)`, containing the specified left and right values,
     * and returns a mutable reference to those values.
     */
    public open fun insertBoth(left: A, right: B): Pair<A, B> {
        var selfMut = this
        selfMut = Both(left, right)
        return if (selfMut is Both) {
            val (left1, right1) = selfMut
            Pair(left1, right1)
        } else {
            // SAFETY: The above pattern will always match, since we just
            // set `self` equal to `Both`.
            unreachableUnchecked()
        }
    }

    public companion object {
        public fun <A, B> from(either: Either<A, B>): EitherOrBoth<A, B> =
            when (either) {
                is Either.Left -> {
                    val (l) = either
                    Left(l)
                }
                is Either.Right -> {
                    val (l1) = either
                    Right(l1)
                }
            }
    }
}

/**
 * Return either value of left, right, or apply a function `f` to both values if both are present.
 * The input function has to return the same type as both Right and Left carry.
 *
 * This function can be used to preferrably extract the left resp. right value,
 * but fall back to the other (i.e. right resp. left) if the preferred one is not present.
 *
 * # Examples
 * ```kotlin
 * check(EitherOrBoth.Both(3, 7).reduce(UInt.max) == 7)
 * check(EitherOrBoth.Left(3).reduce(UInt.max) == 3)
 * check(EitherOrBoth.Right(7).reduce(UInt.max) == 7)
 * // Extract the left value if present, fall back to the right otherwise.
 * check(EitherOrBoth.Left("left").reduce({ l, r -> l }) == "left")
 * check(EitherOrBoth.Right("right").reduce({ l, r -> l }) == "right")
 * check(EitherOrBoth.Both("left", "right").reduce({ l, r -> l }) == "left")
 * ```
 */
public fun <T> EitherOrBoth<T, T>.reduce(f: (T, T) -> T): T =
    when (this) {
        is EitherOrBoth.Left -> {
            val (a) = this
            a
        }
        is EitherOrBoth.Right -> {
            val (b) = this
            b
        }
        is EitherOrBoth.Both -> {
            val (a1, b1) = this
            f(a1, b1)
        }
    }

public fun <A, B> fromOptionEitherAB(value: EitherOrBoth<A, B>): Either<A, B>? =
    when (value) {
        is EitherOrBoth.Left -> {
            val (l) = value
            Either.Left(l)
        }
        is EitherOrBoth.Right -> {
            val (r) = value
            Either.Right(r)
        }
        is EitherOrBoth.Both -> null
    }
