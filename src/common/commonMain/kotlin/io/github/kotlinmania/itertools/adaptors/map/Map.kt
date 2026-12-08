// port-lint: source adaptors/map.rs
package io.github.kotlinmania.itertools.adaptors.map

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.marker.PhantomData
import io.github.kotlinmania.rustlang.core.result.Result

public open class MapSpecialCase<I, F>(
    public var iter: I,
    public var f: F,
) {
    public open fun clone(): MapSpecialCase<I, F> = MapSpecialCase(iter, f)

    public companion object
}

public interface MapSpecialCaseFn<T, out Out> {
    public fun call(t: T): Out
}

public fun <Item, Out, I, R> MapSpecialCase<I, R>.next(): Out? where I : Iterator<Item>, R : MapSpecialCaseFn<Item, Out> = (if (this.iter.hasNext()) this.iter.next() else null)?.let({ i -> this.f.call(i) })

public fun <Item, Out, I, R> MapSpecialCase<I, R>.sizeHint(): Pair<Int, Int?> where I : Iterator<Item>, R : MapSpecialCaseFn<Item, Out> = Pair(0, null)

public fun <Item, Out, I, R, Acc> MapSpecialCase<I, R>.fold(init: Acc, foldF: (Acc, Out) -> Acc): Acc where I : Iterator<Item>, R : MapSpecialCaseFn<Item, Out> {
    val f = this.f
    return this.iter.fold(init, { acc, v -> foldF(acc, f.call(v)) })
}

public fun <Item, Out, I, R, C> MapSpecialCase<I, R>.collect(): C where I : Iterator<Item>, R : MapSpecialCaseFn<Item, Out> {
    val f = this.f
    return this.iter.map({ v -> f.call(v) }).collect()
}

public fun <Item, Out, I, R> MapSpecialCase<I, R>.nextBack(): Out? where I : Iterator<Item>, R : MapSpecialCaseFn<Item, Out> = this.iter.nextBack()?.let({ i -> this.f.call(i) })

/**
 * An iterator adapter to apply a transformation within a nested `Result.Ok`.
 *
 * See [`mapOk`](Itertools.mapOk) for more information.
 */
public typealias MapOk<I, F> = MapSpecialCase<I, MapSpecialCaseFnOk<F>>

public fun <T, U, E> (MapSpecialCaseFnOk<(T) -> U>).call(t: Result<T, E>): Result<U, E> = t.map({ v -> this.value(v) })

public open class MapSpecialCaseFnOk<F>(
    public var value: F,
) {
    public var field0: F
        get() = value
        set(v) {
            value = v
        }

    public open fun clone(): MapSpecialCaseFnOk<F> = MapSpecialCaseFnOk(value)

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "MapSpecialCaseFnOk").finish(); Result.Ok<Unit, Error>(Unit) }

    public companion object
}

/**
 * Create a new `MapOk` iterator.
 */
public fun <I, T, U, E> mapOk(iter: I, f: (T) -> U): MapOk<I, (T) -> U> where I : Iterator<Result<T, E>> = MapSpecialCase(iter = iter, f = MapSpecialCaseFnOk(f))

/**
 * An iterator adapter to apply `Into` conversion to each element.
 *
 * See [`mapInto`](Itertools.mapInto) for more information.
 */
public typealias MapInto<I, R> = MapSpecialCase<I, MapSpecialCaseFnInto<R>>

public fun <T, U> MapSpecialCaseFnInto<U>.call(t: T): U = t.into()

public open class MapSpecialCaseFnInto<U>(
    public var value: PhantomData<U>,
) {
    public var field0: PhantomData<U>
        get() = value
        set(v) {
            value = v
        }

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "MapSpecialCaseFnInto").field("0", this.value).finish(); Result.Ok<Unit, Error>(Unit) }

    public open fun clone(): MapSpecialCaseFnInto<U> = MapSpecialCaseFnInto(PhantomData())

    public companion object
}

/**
 * Create a new [MapInto] iterator.
 */
public fun <I, R> mapInto(iter: I): MapInto<I, R> = MapSpecialCase(iter = iter, f = MapSpecialCaseFnInto(PhantomData()))
