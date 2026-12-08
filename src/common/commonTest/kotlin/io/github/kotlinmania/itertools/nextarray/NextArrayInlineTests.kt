// port-lint: tests next_array.rs
package io.github.kotlinmania.itertools.nextarray

import io.github.kotlinmania.rustlang.core.mem.drop
import io.github.kotlinmania.rustlang.core.panic.unwindsafe.AssertUnwindSafe
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.sync.atomic.AtomicU16
import io.github.kotlinmania.rustlang.core.sync.atomic.Ordering
import io.github.kotlinmania.rustlang.core.sync.atomic.fetchAdd
import io.github.kotlinmania.rustlang.core.sync.atomic.load
import io.github.kotlinmania.rustlang.core.sync.atomic.new
import io.github.kotlinmania.rustlang.core.sync.atomic.swap

public class NextArrayInlineTests {
    @kotlin.test.Test
    public fun zeroLenTake() {
        val builder = ArrayBuilder.new<Unit>()
        val taken = builder.take()
        check(taken == run { val repeatElem0 = Unit; List(0) { repeatElem0 } })
    }

    @kotlin.test.Test
    public fun zeroLenPush() {
        kotlin.test.assertFails(block = fun() {
            val builder = ArrayBuilder.new<Unit>()
            builder.push(Unit)
        })
    }

    @kotlin.test.Test
    public fun push4() {
        val builder = ArrayBuilder.new<Unit>()
        check(builder.take() == null)
        builder.push(Unit)
        check(builder.take() == null)
        builder.push(Unit)
        check(builder.take() == null)
        builder.push(Unit)
        check(builder.take() == null)
        builder.push(Unit)
        check(builder.take() == run { val repeatElem1 = Unit; List(4) { repeatElem1 } })
    }

    @kotlin.test.Test
    public fun trackedDrop() {
        TrackedDropScope.run()
    }
}

private object TrackedDropScope {
    public var DROPPED: AtomicU16 = AtomicU16.new(0u.toUShort())

    public open class TrackedDrop : AutoCloseable {
        override fun close() {
            this.drop()
        }

        public open fun drop() {
            DROPPED.fetchAdd(1u.toUShort(), Ordering.Relaxed)
        }

        public companion object
    }

    internal fun run() {
        run {
            val builder = ArrayBuilder.new<TrackedDrop>()
            check(DROPPED.load(Ordering.Relaxed) == 0u.toUShort())
            drop(builder)
            check(DROPPED.load(Ordering.Relaxed) == 0u.toUShort())
        }
        run {
            val builder1 = ArrayBuilder.new<TrackedDrop>()
            builder1.push(TrackedDrop())
            check(builder1.take() == null)
            check(DROPPED.load(Ordering.Relaxed) == 0u.toUShort())
            drop(builder1)
            check(DROPPED.swap(0u.toUShort(), Ordering.Relaxed) == 1u.toUShort())
        }
        run {
            val builder2 = ArrayBuilder.new<TrackedDrop>()
            builder2.push(TrackedDrop())
            builder2.push(TrackedDrop())
            check(run {
                val matchVal = builder2.take()
                when {
                    matchVal != null -> true
                    else -> false
                }
            })
            check(DROPPED.swap(0u.toUShort(), Ordering.Relaxed) == 2u.toUShort())
            drop(builder2)
            check(DROPPED.load(Ordering.Relaxed) == 0u.toUShort())
        }
        run {
            val builder3 = ArrayBuilder.new<TrackedDrop>()
            builder3.push(TrackedDrop())
            builder3.push(TrackedDrop())
            check(try { Result.Ok<Any?, Throwable>((AssertUnwindSafe({
                builder3.push(TrackedDrop())
            }))()) } catch (e: Throwable) { Result.Err<Any?, Throwable>(e) }.isErr())
            check(DROPPED.load(Ordering.Relaxed) == 1u.toUShort())
            drop(builder3)
            check(DROPPED.swap(0u.toUShort(), Ordering.Relaxed) == 3u.toUShort())
        }
        run {
            val builder4 = ArrayBuilder.new<TrackedDrop>()
            builder4.push(TrackedDrop())
            builder4.push(TrackedDrop())
            check(try { Result.Ok<Any?, Throwable>((AssertUnwindSafe({
                builder4.push(TrackedDrop())
            }))()) } catch (e: Throwable) { Result.Err<Any?, Throwable>(e) }.isErr())
            check(DROPPED.load(Ordering.Relaxed) == 1u.toUShort())
            check(run {
                val matchVal1 = builder4.take()
                when {
                    matchVal1 != null -> true
                    else -> false
                }
            })
            check(DROPPED.load(Ordering.Relaxed) == 3u.toUShort())
            builder4.push(TrackedDrop())
            builder4.push(TrackedDrop())
            check(run {
                val matchVal2 = builder4.take()
                when {
                    matchVal2 != null -> true
                    else -> false
                }
            })
            check(DROPPED.swap(0u.toUShort(), Ordering.Relaxed) == 5u.toUShort())
        }
    }
}
