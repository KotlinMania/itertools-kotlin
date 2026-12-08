// port-lint: source permutations.rs
package io.github.kotlinmania.itertools.permutations

import io.github.kotlinmania.itertools.lazybuffer.LazyBuffer
import io.github.kotlinmania.itertools.sizehint.SizeHint
import io.github.kotlinmania.itertools.sizehint.subScalar
import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.new
import io.github.kotlinmania.rustlang.core.clone.clone
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.mem.get
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.rotateLeft
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len

/**
 * An iterator adaptor that iterates through all the `k`-permutations of the
 * elements from an iterator.
 *
 * See [`permutations`](Itertools.permutations) for
 * more information.
 */
public open class Permutations<I : Iterator<Item>, Item> internal constructor(
    valsCtorArg: LazyBuffer<I, Item>,
    public var state: PermutationState,
) : Iterable<Vec<Item, Global>> {
    public var vals: LazyBuffer<I, Item> = valsCtorArg
        internal set

    override fun iterator(): Iterator<Vec<Item, Global>> = object : AbstractIterator<Vec<Item, Global>>() {
        override fun computeNext() {
            when (val v = this@Permutations.next()) {
                null -> done()
                else -> setNext(v)
            }
        }
    }

    public open fun clone(): Permutations<I, Item> = Permutations(vals = this.vals.clone(), state = this.state.clone())

    public open fun fmt(f: StringBuilder): Result<Unit, Error> = run { DebugStruct(f, "Permutations").field("vals", this.vals).field("state", this.state).finish(); Result.Ok<Unit, Error>(Unit) }

    public open fun next(): Vec<Item, Global>? {
        val vals = this.vals
        val state = this.state
        return when {
            state is PermutationState.Start && state.k == 0 -> {
                state = PermutationState.End
                Vec.new()
            }
            state is PermutationState.Start -> {
                val k = state.k
                vals.prefill(k)
                if (vals.len() != k) {
                    state = PermutationState.End
                    return null
                }
                state = PermutationState.Buffered(k = k, minN = k)
                Vec.from(vals[0 until k])
            }
            state is PermutationState.Buffered -> {
                val k1 = state.k
                var minN = state.minN
                if (vals.getNext()) {
                    val item = Vec.from((0 until k1 - 1).chain(listOf(minN)).map({ i -> vals[i].clone() }).toList())
                    minN += 1
                    item
                } else {
                    val n = minN
                    val prevIterationCount = n - k1 + 1
                    var indices = (0 until n).toMutableList()
                    var cycles = ArrayDeque((n - k1 until n).reversed().toList()).toMutableList()
                    // Advance the state to the correct point.
                    for (unused in 0 until prevIterationCount) {
                        if (advance(indices.toMutableList(), cycles)) {
                            state = PermutationState.End
                            return null
                        }
                    }
                    val item1 = vals.getAt(indices[0 until k1])
                    state = PermutationState.Loaded(indices = indices, cycles = cycles)
                    item1
                }
            }
            state is PermutationState.Loaded -> {
                val indices1 = state.indices
                val cycles1 = state.cycles
                if (advance(indices1, cycles1)) {
                    state = PermutationState.End
                    return null
                }
                val k2 = cycles1.len()
                vals.getAt(indices1[0 until k2])
            }
            else -> null
        }
    }

    public open fun count(): Int {
        val vals = this.vals
        val state = this.state
        val n = vals.count()
        return state.sizeHintFor(n).field1.unwrap()
    }

    public open fun sizeHint(): SizeHint {
        var (low, upp) = this.vals.sizeHint()
        low = this.state.sizeHintFor(low).first
        upp = upp.andThen({ n -> this.state.sizeHintFor(n).field1 })
        return Pair(low, upp)
    }

    public companion object {
        public operator fun <I : Iterator<Item>, Item> invoke(
            vals: LazyBuffer<I, Item>,
            state: PermutationState,
        ): Permutations<I, Item> = Permutations<I, Item>(
            valsCtorArg = vals,
            state = state,
        )
    }
}

public sealed class PermutationState {
    /**
     * No permutation generated yet.
     */
    public data class Start(public var k: Int) : PermutationState()
    /**
     * Values from the iterator are not fully loaded yet so `n` is still unknown.
     */
    public data class Buffered(public var k: Int, public var minN: Int) : PermutationState()
    /**
     * All values from the iterator are known so `n` is known.
     */
    public data class Loaded(public var indices: List<Int>, public var cycles: List<Int>) : PermutationState()
    /**
     * No permutation left to generate.
     */
    public data object End : PermutationState()

    public open fun sizeHintFor(n: Int): SizeHint {
        // At the beginning, there are `n / (n - k) !` items to come.
        val atStart =
            { n1: Int, k ->
                check(n1 >= k)
                val total = (n1 - k + 1..n1).tryFold(1, { acc, i -> acc.checkedMul(i) })
                Pair(total.unwrapOr(Int.MAX_VALUE), total)
            }
        return when {
            this is PermutationState.Start && n < (this as PermutationState.Start).k -> Pair(0, 0)
            this is PermutationState.Start -> {
                val k = this.k
                atStart(n, k)
            }
            this is PermutationState.Buffered -> {
                val k1 = this.k
                val minN = this.minN
                // Same as `Start` minus the previously generated items.
                subScalar(atStart(n, k1), minN - k1 + 1)
            }
            this is PermutationState.Loaded -> {
                val indices = this.indices
                val cycles = this.cycles
                val count =
                    cycles.iter().mapIndexed { index, item -> Pair(index, item) }.tryFold(0, { acc, (i, c) ->
                        acc.checkedMul(indices.len() - i)?.let({ count -> count.checkedAdd(c) })
                    })
                Pair(count.unwrapOr(Int.MAX_VALUE), count)
            }
            else -> Pair(0, 0)
        }
    }
}

public fun <Item, I : Iterator<Item>> permutations(iter: I, k: Int): Permutations<I, Item> = Permutations(vals = LazyBuffer.new(iter), state = PermutationState.Start(k = k))

internal fun advance(indices: MutableList<Int>, cycles: MutableList<Int>): Boolean {
    val n = indices.size
    val k = cycles.size
    // NOTE: if `cycles` are only zeros, then we reached the last permutation.
    for (i in ArrayDeque((0 until k).reversed().toList())) {
        if (cycles[i] == 0) {
            cycles[i] = n - i - 1
            ((indices).subList(i, (indices).size)).rotateLeft(1u)
        } else {
            val swapIndex = n - cycles[i]
            indices.swap(i, swapIndex)
            cycles[i] -= 1
            return false
        }
    }
    return true
}
