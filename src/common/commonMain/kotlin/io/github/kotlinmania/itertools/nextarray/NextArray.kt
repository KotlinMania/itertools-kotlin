// port-lint: source next_array.rs
package io.github.kotlinmania.itertools.nextarray

import io.github.kotlinmania.rustlang.core.convert.AsMut
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.maybeuninit.MaybeUninit
import io.github.kotlinmania.rustlang.core.mem.mutPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.rustDerefPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.dropInPlace
import io.github.kotlinmania.rustlang.core.ptr.mutptr.asMut
import io.github.kotlinmania.rustlang.core.ptr.nonnull.NonNull
import io.github.kotlinmania.rustlang.core.slice.asPtr

/**
 * An array of at most `N` elements.
 */
public open class ArrayBuilder<T>(
    /**
     * The (possibly uninitialized) elements of the `ArrayBuilder`.
     *
     * # Safety
     *
     * The elements of `arr[.. len]` are valid `T`s.
     */
    public var arr: MutableList<MaybeUninit<T>>,
    /**
     * The number of leading elements of `arr` that are valid `T`s, len <= N.
     */
    public var len: Int,
) : AsMut<List<T>>, AutoCloseable {
    public val n: Int = 0

    override fun close() {
        this.drop()
    }

    /**
     * Pushes `value` onto the end of the array.
     *
     * # Panics
     *
     * This panics if `self.len >= N`.
     */
    public open fun push(value: T) {
        // PANICS: This will panic if `self.len >= N`.
        var place = this.arr[this.len]
        // SAFETY: The safety invariant of `self.arr` applies to elements at
        // indices `0 .. self.len` — not to the element at `self.len`. Writing to
        // the element at index `self.len` therefore does not violate the safety
        // invariant of `self.arr`. Even if this line panics, we have not
        // created any intermediate invalid state.
        place = MaybeUninit.new(value, UnresolvedTypeLayout<T>())
        // Lemma: `self.len<N`. By invariant, `self.len <= N`. Above, we index
        // into `self.arr`, which has size `N`, at index `self.len`. If `self.len == N`
        // at that point, that index would be out-of-bounds, and the index
        // operation would panic. Thus, `self.len != N`, and since `self.len <= N`,
        // that means that `self.len<N`.
        //
        // PANICS: Since `self.len<N`, and since `N <= Int.MAX`,
        // `self.len + 1 <= Int.MAX`, and so `self.len += 1` will not
        // overflow. Overflow is the only panic condition of `+=`.
        //
        // SAFETY:
        // - We are required to uphold the invariant that `self.len <= N`.
        // Since, by the preceding lemma, `self.len<N` at this point in the
        // code, `self.len += 1` results in `self.len <= N`.
        // - We are required to uphold the invariant that `self.arr[.. self.len]`
        // are valid instances of `T`. Since this invariant already held when
        // this method was called, and since we only increment `self.len`
        // by 1 here, we only need to prove that the element at
        // `self.arr[self.len]` (using the value of `self.len` before incrementing)
        // is valid. Above, we construct `place` to point to `self.arr[self.len]`,
        // and then initialize `* place` to `MaybeUninit.new(value)`, which is
        // a valid `T` by construction.
        this.len += 1
    }

    /**
     * Consumes the elements in the `ArrayBuilder` and returns them as an array
     * `[T; N]`.
     *
     * If `self.len()<N`, this returns `None`.
     */
    public open fun take(): List<T>? =
        if (this.len == n) {
            // SAFETY: Decreasing the value of `self.len` cannot violate the
            // safety invariant on `self.arr`.
            this.len = 0
            // SAFETY: Since `self.len` is 0, `self.arr` may safely contain
            // uninitialized elements.
            val arr = (this.arr).also { this.arr = run { val repeatElem1 = Unit; List(n) { repeatElem1 } }.map({ MaybeUninit.uninit(PrimitiveLayouts.U8) }) }
            arr.map({ v ->
                // SAFETY: We know that all elements of `arr` are valid because
                // we checked that `len == N`.
                v.assumeInit()
            })
        } else {
            null
        }

    public override fun asMut(): MutableList<T> {
        val valid = this.arr.subList(0, this.len)
        // SAFETY: By invariant on `self.arr`, the elements of `self.arr` at
        // indices `0 .. self.len` are in a valid state. Since `valid` references
        // only these elements, the safety precondition of
        // `sliceAssumeInitMut` is satisfied.
        return sliceAssumeInitMut(valid)
    }

    // We provide a non-trivial `Drop` impl, because the trivial impl would be a
    // no-op; `MaybeUninit<T>` has no innate awareness of its own validity, and
    // so it can only forget its contents. By leveraging the safety invariant of
    // `self.arr`, we do know which elements of `self.arr` are valid, and can
    // selectively run their destructors.
    public open fun drop() {
        // SAFETY:
        // - by invariant on `[T]`, `self.asMut()` is:
        // - valid for reads and writes
        // - properly aligned
        // - non-null
        // - the dropped `T` are valid for dropping; they do not have any
        // additional library invariants that we've violated
        // - no other pointers to `valid` exist (since we're in the context of
        // `drop`)
        dropInPlace<MutableList<T>>(NonNull.from(this.asMut()).asPtr())
    }

    public companion object {
        /**
         * Initializes a new, empty `ArrayBuilder`.
         */
        public fun <T> new(n: Int = 0): ArrayBuilder<T> {
            // SAFETY: The safety invariant of `arr` trivially holds for `len = 0`.
            return ArrayBuilder(arr = run { val repeatElem0 = Unit; List(n) { repeatElem0 } }.map({ MaybeUninit.uninit(PrimitiveLayouts.U8) }), len = 0)
        }
    }
}

/**
 * Assuming all the elements are initialized, get a mutable slice to them.
 *
 * # Safety
 *
 * The caller guarantees that the elements `T` referenced by `slice` are in a
 * valid state.
 */
internal fun <T> sliceAssumeInitMut(slice: MutableList<MaybeUninit<T>>, typeLayoutT: TypeLayout<T> = UnresolvedTypeLayout()): MutableList<T> {
    // SAFETY: Casting `[MaybeUninit<T>]` to `[T]` is sound, because
    // `MaybeUninit<T>` is guaranteed to have the same size, alignment and ABI
    // as `T`, and because the caller has guaranteed that `slice` is in the
    // valid state.
    return rustDerefPtr<MutableList<T>>(((mutPtrFromRustCast(slice)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }))
}

/**
 * Equivalent to `it.nextArray()`.
 */
public fun <Item, I> nextArray(it: I, n: Int = 0): List<Item>? where I : Iterator<Item> {
    val builder = ArrayBuilder.new(n)
    for (unused in 0 until n) {
        builder.push((if (it.hasNext()) it.next() else null ?: return null))
    }
    return builder.take()
}
