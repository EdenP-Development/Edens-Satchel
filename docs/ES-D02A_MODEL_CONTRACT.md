# ES-D02A — Adventure model contract (draft, 2026-12-13)

Design preparation while D01 integrated picker CI remains open. No executable runtime change. Source: ES-R05, ES-R06, ES-R15 and D01 acceptance receipt. Hub main d37958848dd8c30e99eaff4b1d2aa7333cd3f4da.

## Initial vertical slice
Original text-only adventure, one player, one active run per slot, no mandatory character sheet, ruleset, network, account, media or AI. Breakfast War remains a proposed story premise, not a locked content decision. The engine must also work with neutral synthetic fixtures.

## Model
- Definition: format version 1, stable adventure ID, positive content revision, title, entry scene ID, declared items and flags, ordered scene list. Exact canonical content digest pinned to each run when serialization is implemented; revision number alone is insufficient.
- Scene: stable ID, title, inert narrative text, ordered choices, explicit ending marker. Endings have no outgoing choices; non-endings require choices.
- Choice: stable ID scoped to scene, label, existing target scene ID, conjunction of typed conditions, ordered typed effects.
- Conditions: item quantity at least N, flag equals boolean. Empty conjunction is true.
- Effects: bounded signed item adjustment, set flag. No implicit reward from choice label. All effects simulated in order against a private candidate snapshot; reject entire action on underflow, overflow or unmet conditions.
- Run: independent run ID, definition ID/revision/digest, current scene ID, inventory quantities, flag values, monotonically increasing action revision and bounded action receipts. No definition mutation.
- Action: caller action ID, expected run revision, scene ID, choice ID. Match repeated receipt identity and return existing committed outcome; conflicting ID reuse rejected. Stale revision rejected even after receipt eviction. Never automatically replay an old choice.
- D02B engine starts deterministic, no random mechanic until typed dice outcome and commit semantics are specified. Reuse existing DiceRoller rather than fork RNG. No arbitrary expressions, embedded HTML execution, network fetch or external provider.

## Provisional bounds
IDs ASCII lowercase letters/digits/hyphens/underscores, 1–64 chars; title 1–120; narrative 1–8000; label 1–160. 1–128 scenes, max 12 choices/scene, max 64 declared items, max 64 flags, max 8 conditions and 8 effects/choice, quantity 0–9999, nonzero adjustment within -9999..9999. Bounds are engineering starting points, not owner-approved content limits. JSON byte/depth limits and duplicate key handling separate import gate. No recursion required for reachability; iterative traversal. Structural reachability does not prove all conditional paths playable.

## Validation
Reject duplicate identifiers, missing entry/targets/items/flags, invalid values, terminal choices, nonterminal missing choices, no reachable ending. Warn on unreachable scenes and potential conditional dead ends; distinguish warning from proof. Report stable diagnostic code and path. Static graph checks do not execute content. Defensive copies or immutable collections at model boundary; mutation of caller-owned lists must not alter installed definitions.

## Persistence
One atomic run snapshot is leading D02C candidate; include outcome and action receipt in same write. Test interruption before and after replacement, separate runs of one pinned definition, corrupted/future version blocks, restart and duplicate action retry. Do not silently extend v1 tools-only backup; adventure portable transfer explicitly versioned and tested. No database dependency selected yet.

## Next
D02A executable model and structural validator after integrated D01 gate or explicit scope change. D02B pure transition engine, D02C durable run records, then native story UI. JSON import and external generation kit after playable slice. No distribution authorization.
