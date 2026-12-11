# Immediate Actions - High-Value Files

Based on AST analysis, here are the concrete next steps.

## Summary

- **Files Present:** 29/50 (58.0%)
- **Function parity:** 203/406 matched (target 429) — 50.0%
- **Class/type parity:** 65/156 matched (target 81) — 41.7%
- **Combined symbol parity:** 268/562 matched (target 510) — 47.7%
- **Average inline-code cosine:** 0.31 (function body across 29 matched files)
- **Average documentation cosine:** 0.83 (doc text across 29 matched files)
- **Cheat-zeroed Files:** 2
- **Critical Issues:** 27 files with <0.60 function similarity
- **Needs Review:** 2 files with 0.60-0.84 function similarity
- **Excellent:** 0 files with >=0.85 function similarity

## Priority 1: Fix Incomplete High-Dependency Files

### 1. size_hint
- **Similarity:** 0.40 (needs 45% improvement)
- **Dependencies:** 15
- **Priority Score:** 15010906.0
- **Functions:** 7/8 matched (target 7)
- **Missing functions:** `mul_size_hints`
- **Types:** 1/1 matched
- **Missing types:** _none_
- **Symbol Deficit:** 1 (functions: 1, types: 0)
- **Missing Tests:** 1 of 1 `#[test]` functions have no Kotlin counterpart
- **Action:** Deep review - likely missing major functionality

## Priority 2: Port Missing High-Value Files

Critical missing files (>10 dependencies):

No missing high-value files detected.

## Detailed Work Items

Every matched file is listed below with function and type symbol parity.

### 1. size_hint

- **Target:** `sizehint.SizeHint`
- **Similarity:** 0.40
- **Dependents:** 15
- **Priority Score:** 15010906.0
- **Functions:** 7/8 matched (target 7)
- **Missing functions:** `mul_size_hints`
- **Types:** 1/1 matched
- **Missing types:** _none_
- **Tests:** 0/1 matched

### 2. either_or_both

- **Target:** `eitherorboth.EitherOrBoth`
- **Similarity:** 0.20
- **Dependents:** 3
- **Priority Score:** 3013708.0
- **Functions:** 35/36 matched (target 37)
- **Missing functions:** `from`
- **Types:** 1/1 matched (target 4)
- **Missing types:** _none_

### 3. repeatn

- **Target:** `repeatn.Repeatn`
- **Similarity:** 0.28
- **Dependents:** 2
- **Priority Score:** 2010807.1
- **Functions:** 6/6 matched (target 9)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 4. peeking_take_while

- **Target:** `peekingtakewhile.PeekingTakeWhile`
- **Similarity:** 0.28
- **Dependents:** 1
- **Priority Score:** 1011207.2
- **Functions:** 9/9 matched (target 15)
- **Missing functions:** _none_
- **Types:** 2/3 matched (target 2)
- **Missing types:** `Item`

### 5. flatten_ok

- **Target:** `flattenok.FlattenOk`
- **Similarity:** 0.22
- **Dependents:** 1
- **Priority Score:** 1010807.8
- **Functions:** 6/6 matched (target 10)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 6. zip_longest

- **Target:** `ziplongest.ZipLongest`
- **Similarity:** 0.34
- **Dependents:** 1
- **Priority Score:** 1010806.6
- **Functions:** 6/6 matched (target 9)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 7. with_position

- **Target:** `withposition.WithPosition`
- **Similarity:** 0.38
- **Dependents:** 1
- **Priority Score:** 1010706.2
- **Functions:** 4/4 matched (target 19)
- **Missing functions:** _none_
- **Types:** 2/3 matched (target 6)
- **Missing types:** `Item`

### 8. take_while_inclusive

- **Target:** `takewhileinclusive.TakeWhileInclusive`
- **Similarity:** 0.27
- **Dependents:** 1
- **Priority Score:** 1010607.3
- **Functions:** 4/4 matched (target 6)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 9. diff

- **Target:** `diff.Diff`
- **Similarity:** 0.28
- **Dependents:** 1
- **Priority Score:** 1000407.2
- **Functions:** 3/3 matched (target 22)
- **Missing functions:** _none_
- **Types:** 1/1 matched (target 4)
- **Missing types:** _none_

### 10. merge_join

- **Target:** `mergejoin.MergeJoin`
- **Similarity:** 0.19
- **Dependents:** 0
- **Priority Score:** 163308.1
- **Functions:** 10/23 matched (target 28)
- **Missing functions:** `left`, `right`, `left`, `right`, `size_hint`, `left`, `right`, `size_hint`, `left`, `right`, `merge`, `size_hint`, `size_hint`
- **Types:** 7/10 matched (target 7)
- **Missing types:** `T`, `MergeResult`, `Item`

### 11. next_array

- **Target:** `nextarray.NextArray`
- **Similarity:** 0.14
- **Dependents:** 0
- **Priority Score:** 61408.6
- **Functions:** 7/12 matched (target 8)
- **Missing functions:** `zero_len_take`, `zero_len_push`, `push_4`, `tracked_drop`, `drop`
- **Types:** 1/2 matched (target 1)
- **Missing types:** `TrackedDrop`
- **Tests:** 0/5 matched

### 12. adaptors.coalesce

- **Target:** `adaptors.Coalesce`
- **Similarity:** 0.35
- **Dependents:** 0
- **Priority Score:** 43106.4
- **Functions:** 13/15 matched (target 26)
- **Missing functions:** `new`, `new`
- **Types:** 14/16 matched
- **Missing types:** `Item`, `CItem`

### 13. free

- **Target:** `free.Free [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 41610.0
- **Functions:** 12/15 matched (target 12)
- **Missing functions:** `join`, `sorted`, `sorted_unstable`
- **Types:** 0/1 matched (target 0)
- **Missing types:** `VecIntoIter`

### 14. adaptors.map

- **Target:** `map.Map`
- **Similarity:** 0.39
- **Dependents:** 0
- **Priority Score:** 21806.1
- **Functions:** 10/10 matched (target 14)
- **Missing functions:** _none_
- **Types:** 6/8 matched (target 6)
- **Missing types:** `Item`, `Out`

### 15. exactly_one_err

- **Target:** `exactlyoneerr.ExactlyOneErr`
- **Similarity:** 0.17
- **Dependents:** 0
- **Priority Score:** 20908.3
- **Functions:** 6/7 matched (target 11)
- **Missing functions:** `fmt`
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 16. tuple_impl

- **Target:** `tupleimpl.TupleImpl`
- **Similarity:** 0.31
- **Dependents:** 0
- **Priority Score:** 12206.9
- **Functions:** 15/15 matched (target 70)
- **Missing functions:** _none_
- **Types:** 6/7 matched (target 6)
- **Missing types:** `Item`

### 17. intersperse

- **Target:** `intersperse.Intersperse`
- **Similarity:** 0.32
- **Dependents:** 0
- **Priority Score:** 11206.8
- **Functions:** 7/7 matched (target 10)
- **Missing functions:** _none_
- **Types:** 4/5 matched (target 4)
- **Missing types:** `Item`

### 18. iter_index

- **Target:** `iterindex.IterIndex`
- **Similarity:** 0.50
- **Dependents:** 0
- **Priority Score:** 11005.0
- **Functions:** 7/7 matched
- **Missing functions:** _none_
- **Types:** 2/3 matched (target 2)
- **Missing types:** `Output`

### 19. process_results_impl

- **Target:** `processresultsimpl.ProcessResultsImpl`
- **Similarity:** 0.27
- **Dependents:** 0
- **Priority Score:** 10907.3
- **Functions:** 7/7 matched (target 8)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 20. sources

- **Target:** `sources.Sources`
- **Similarity:** 0.26
- **Dependents:** 0
- **Priority Score:** 10807.4
- **Functions:** 5/5 matched (target 9)
- **Missing functions:** _none_
- **Types:** 2/3 matched (target 2)
- **Missing types:** `Item`

### 21. pad_tail

- **Target:** `padtail.PadTail`
- **Similarity:** 0.41
- **Dependents:** 0
- **Priority Score:** 10805.9
- **Functions:** 6/6 matched (target 8)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 22. zip_eq_impl

- **Target:** `zipeqimpl.ZipEqImpl`
- **Similarity:** 0.23
- **Dependents:** 0
- **Priority Score:** 10507.7
- **Functions:** 3/3 matched (target 6)
- **Missing functions:** _none_
- **Types:** 1/2 matched (target 1)
- **Missing types:** `Item`

### 23. format

- **Target:** `format.Format`
- **Similarity:** 0.22
- **Dependents:** 0
- **Priority Score:** 1207.8
- **Functions:** 9/9 matched (target 18)
- **Missing functions:** _none_
- **Types:** 3/3 matched (target 4)
- **Missing types:** _none_

### 24. minmax

- **Target:** `minmax.Minmax`
- **Similarity:** 0.22
- **Dependents:** 0
- **Priority Score:** 307.8
- **Functions:** 2/2 matched (target 3)
- **Missing functions:** _none_
- **Types:** 1/1 matched (target 4)
- **Missing types:** _none_

### 25. cons_tuples_impl

- **Target:** `constuplesimpl.ConsTuplesImpl`
- **Similarity:** 0.46
- **Dependents:** 0
- **Priority Score:** 305.4
- **Functions:** 1/1 matched (target 12)
- **Missing functions:** _none_
- **Types:** 2/2 matched
- **Missing types:** _none_

### 26. unziptuple

- **Target:** `unziptuple.Unziptuple`
- **Similarity:** 0.67
- **Dependents:** 0
- **Priority Score:** 203.3
- **Functions:** 1/1 matched (target 14)
- **Missing functions:** _none_
- **Types:** 1/1 matched
- **Missing types:** _none_

### 27. ziptuple

- **Target:** `ziptuple.Ziptuple`
- **Similarity:** 0.81
- **Dependents:** 0
- **Priority Score:** 201.9
- **Functions:** 1/1 matched (target 26)
- **Missing functions:** _none_
- **Types:** 1/1 matched
- **Missing types:** _none_

### 28. concat_impl

- **Target:** `concatimpl.ConcatImpl`
- **Similarity:** 0.51
- **Dependents:** 0
- **Priority Score:** 104.9
- **Functions:** 1/1 matched
- **Missing functions:** _none_
- **Types:** 0/0 matched
- **Missing types:** _none_

### 29. impl_macros

- **Target:** `ImplMacros [ZERO]`
- **Similarity:** 0.00
- **Dependents:** 0
- **Priority Score:** 10.0
- **Functions:** 0/0 matched (target 4)
- **Missing functions:** _none_
- **Types:** 0/0 matched
- **Missing types:** _none_

## Success Criteria

For each file to be considered "complete":
- **Similarity ≥ 0.85** (Excellent threshold)
- All public APIs ported
- All tests ported
- Documentation ported
- port-lint header present

## Reexport / Wiring Modules

These files match `reexport_modules` patterns in `.ast_distance_config.json`. They are filtered out of
normal priority and missing-file ladders because they are wiring
modules, not direct logic ports. Consult them for call-site routing;
do not treat them as the next implementation target by default.

### Missing

| Source | Expected target | Deps | Source path | Expected path |
|--------|-----------------|------|-------------|---------------|
| `adaptors.mod` | `adaptors.Mod` | 0 | `adaptors/mod.rs` | `adaptors/Mod.kt` |
| `lib` | `Lib` | 0 | `lib.rs` | `Lib.kt` |

