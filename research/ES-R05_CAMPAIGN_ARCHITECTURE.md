# ES-R05 — Campaign architecture and persistent state (2026-12-12)

Research only. No runtime, schema implementation, database or dependency selection.

## Evidence
- [Ink writing guide](https://github.com/inkle/ink/blob/master/Documentation/WritingWithInk.md), [runtime guide](https://github.com/inkle/ink/blob/master/Documentation/RunningYourInk.md), [runtime JSON](https://github.com/inkle/ink/blob/master/Documentation/ink_JSON_runtime_format.md): named story sections, conditions, variables, compiled content and separate saved state. Useful precedent, not adoption.
- [Twee 3 specification](https://github.com/iftechfoundation/twine-specs/blob/master/twee-3-specification.md): portable passage source and metadata. Evaluate later conversion of supported subset, never execute imported HTML/scripts.
- [JSON Schema 2020-12](https://json-schema.org/draft/2020-12/): structural validation; custom semantic checks still required.
- [SQLite atomic commit](https://www.sqlite.org/atomiccommit.html), [transactions](https://www.sqlite.org/lang_transaction.html): transaction semantics as persistence reference, not platform selection.
- [Hub save preservation](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/SAVE_PRESERVATION.md), inspected blob 704677983268b13e0d99ad48ff58739c0531d83d: versioned portable exports, preview/confirmation/rollback, exclude credentials/admission tokens/live sessions, actual upgrade tests before distribution.

## Logical boundaries
Immutable published definitions: ruleset, world, content catalog, campaign, assets; mutable drafts separate. Installed bundle manifest pins content IDs, schema version, revision/hash, dependencies, required vs optional capabilities, license notices. Simple self-contained text campaign can inline definitions; no mandatory separate world or asset pack. Missing required gameplay dependency blocks activation; optional media falls back. Local-only validation without network fetch. Explicit stable identifiers independent of display names; namespace references and versioned revisions. Distinguish format version, content revision, runtime compatibility and save schema.

Character template vs owned character vs campaign-specific instance; transfers explicitly copy/map compatible state, no silent cross-campaign mutation. Party and world instance scoped to run. Standalone tools can store independent records, link optionally. Campaign definition never mutated by playing. Multiple runs pin exact content versions; updating library doesn't change active runs. Sequel transfer preview and explicit selected state.

## Narrative model
Scene nodes with stable ID, text, optional presentation, available choices, typed conditions, bounded effects, outcome targets and terminal/pause markers. Named quests, encounters, NPCs, locations and random tables referenced by ID. Keep text separate from mechanics. Example: help merchant -> deduct 10 gold + set merchant_helped flag -> common road scene -> later gate checks flag. No reward keyed to display text (legacy issue). Support manual GM scenes, scripted scenes, oracle prompts, and hybrid mode; no forced graph for standalone or freeform use. Conditions evaluate against authorized state and supported operators only; effects use allowlisted typed operations (set flag, adjust bounded resource, transfer item, quest transition). No arbitrary code, eval, remote URLs or unrestricted expressions. Explicit preconditions, order, failure and rollback. Bound evaluation cost, loops, random draws and nesting. Optional features may be disabled only when not required by current content; explain dependencies before changing.

## State and transactions
Run metadata, pinned definitions, scene cursor, character instances, party, inventory, quest flags, relationships, revealed locations, time, pending actions, committed roll results, revision and history. Model action intent -> permission and precondition check -> resolve -> atomic commit effects + outcome + revision + action ID -> publish permitted state. Retry same action ID returns committed outcome, not duplicate loot. Pending rolls and decisions survive restart; never silently reroll committed result. Manual changes recorded distinctly. Authoritative host for LAN later; clients request changes, cannot directly overwrite shared state. GM secrets never included in player snapshots; separate projection/export views. Local host save may preserve campaign progress but portable backup excludes active transport session, admission credentials and tokens. Offline solo uses same conceptual action model without network.

Prefer snapshot + bounded history for initial evaluation rather than mandatory full event sourcing; exact retention and recovery depend on platform. Keep durable chronicle facts independently if history is compacted. Atomic storage and backup tests must establish actual guarantees; no claim SQLite alone solves every failure. Preserve originals on failure; export preview, restore to new slot by default, explicit overwrite with backup/rollback. No automatic migration of active campaign; preserve old definition or require tested mapping.

## Import pipeline
Stage untrusted input; enforce byte/depth/count limits and reject ambiguous duplicate keys; parse; structural schema validation; ID uniqueness/reference checks; capability and license metadata checks (not legal clearance); graph reachability and terminal/intentional cycle review; semantic state invariants and bounded exploration; preview warnings/errors; commit atomically only after approval. Static graph reachability cannot prove all conditional paths playable; report limits, distinguish intentional loops from unintended dead ends. Reject unsupported required operations, do not silently skip. No executable imports. Archive and security specifics R10/R14.

## Proposed acceptance scenarios
1. Minimal text-only three-scene campaign, no separate assets/world required.
2. Two runs of one campaign retain separate choices and inventory.
3. Rename choice display text without changing effects; duplicate action retry grants reward once.
4. Crash before/after commit leaves consistent state; preserve pending and committed rolls.
5. Invalid ID, duplicate ID, missing required dependency, unknown effect, conditional dead end and deliberate loop receive appropriate diagnostics.
6. Update library while old run remains pinned; migration preview and rollback retain original.
7. Standalone character links to compatible campaign by explicit copy; incompatible transfer rejected or mapped.
8. Player/spectator export excludes hidden state and credentials; owner backup restores progress without reviving transport session.
9. Missing custom cover falls back; missing required ruleset blocks play.
10. Valid local import/export roundtrip, corrupt/oversize import leaves previous data untouched.

Next ES-R06 provider-independent AI generation contracts: human-readable prompt, schema, examples, asset catalog references, staged generation, validation feedback and continuation exports. No schema or implementation approved. Full hub reconciliation, legacy tree inventory and rights clearance remain outstanding.
