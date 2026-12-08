// port-lint: source process_results_impl.rs
package io.github.kotlinmania.itertools.processresultsimpl

import io.github.kotlinmania.rustlang.core.result.Result

/**
 * An iterator that produces only the `T` values as long as the
 * inner iterator produces `Ok(T)`.
 *
 * Used by [`processResults`](processResults), see its docs
 * for more information.
 */
public open class ProcessResults<I, E> internal constructor(
    errorCtorArg: Result<Unit, E>,
    public var iter: I,
) {
    public var error: Result<Unit, E> = errorCtorArg
        internal set

    public open fun <T> nextBody(item: Result<T, E>?): T? =
        when (item) {
            is Result.Ok -> {
                val x = item.okValue()
                x
            }
            is Result.Err -> {
                val e = item.errValue()
                this.error = Result.Err<Unit, E>(e)
                null
            }
            null -> null
        }

    public companion object {
        public operator fun <I, E> invoke(
            error: Result<Unit, E>,
            iter: I,
        ): ProcessResults<I, E> = ProcessResults<I, E>(
            errorCtorArg = error,
            iter = iter,
        )
    }
}

public fun <I, T, E> ProcessResults<I, E>.next(): T? where I : Iterator<Result<T, E>> {
    val item = if (this.iter.hasNext()) this.iter.next() else null
    return this.nextBody(item)
}

public fun <I, T, E> ProcessResults<I, E>.sizeHint(): Pair<Int, Int?> where I : Iterator<Result<T, E>> = Pair(0, Pair(0, null).second)

public fun <I, T, E, B> ProcessResults<I, E>.fold(init: B, f: (B, T) -> B): B where I : Iterator<Result<T, E>> {
    var error = this.error
    return this.iter.tryFold(init, { acc, opt -> when (opt) { is Result.Ok -> {
        val x = opt.okValue()
        Result.Ok(f(acc, x))
    }; is Result.Err -> {
        val e = opt.errValue()
        error = Result.Err<Unit, E>(e)
        Result.Err(acc)
    } } }, { wArg0: B -> Result.fromOutput<B, Any?>(wArg0) }, { wArg0: Result<Nothing, Any?> -> Result.fromResidual<B, Any?>(wArg0) }).unwrapOrElse({ e -> e })
}

public fun <Item, I, T, E> ProcessResults<I, E>.nextBack(): T? where I : Iterator<Result<T, E>>, I : Iterator<Item> {
    val item = this.iter.nextBack()
    return this.nextBody(item)
}

public fun <Item, I, T, E, B> ProcessResults<I, E>.rfold(init: B, f: (B, T) -> B): B where I : Iterator<Result<T, E>>, I : Iterator<Item> {
    var error = this.error
    return this.iter.tryRfold(init, { acc, opt -> when (opt) { is Result.Ok -> {
        val x = opt.okValue()
        Result.Ok(f(acc, x))
    }; is Result.Err -> {
        val e = opt.errValue()
        error = Result.Err<Unit, E>(e)
        Result.Err(acc)
    } } }, { wArg0: B -> Result.fromOutput<B, Any?>(wArg0) }, { wArg0: Result<Nothing, Any?> -> Result.fromResidual<B, Any?>(wArg0) }).unwrapOrElse({ e -> e })
}

/**
 * “Lift” a function of the values of an iterator so that it can process
 * an iterator of `Result` values instead.
 *
 * [IntoIterator] enabled version of [Itertools.processResults].
 */
public fun <I, T, E, R> processResults(iterable: I, processor: (ProcessResults<IntoIter, E>) -> R): Result<R, E> where I : Iterable<Result<T, E>> {
    val iter = iterable.iterator()
    var error = Result.Ok<R, E>(Unit)
    val result = processor(ProcessResults(error = error, iter = iter))
    return error.map({ result })
}
