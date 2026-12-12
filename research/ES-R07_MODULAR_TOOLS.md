# ES-R07 — Standalone tools and optional automation (2026-12-12)

Initial desk research; no implementation, dependency adoption or usability testing.

## References
- [RPG Spark FAQ](https://rpgspark.app/faq): offline dice, custom sheets, generators, cards and linked records.
- [Owlbear Rodeo getting started](https://docs.owlbear.rodeo/docs/getting-started/), [initiative extension](https://docs.owlbear.rodeo/extensions/examples/initiative-tracker/): focused base experience and optional extensions; not evidence of offline operation.
- [Foundry dice](https://foundryvtt.com/article/dice/), [journals](https://foundryvtt.com/article/journal/): reusable roll expressions and links embedded in other activities.
- [SessionForge](https://jinyhw.itch.io/sessionforge): offline GM utility listing.
- [Crypt Table](https://crypt-table.com/index.html): standalone utilities plus playable narrative, close competitive overlap.
- [d20s](https://d20s.com/tools): discrete tools and shared dice/campaign workflows.
- Hub [game-native navigation standard](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/toolkit/GAME_UI_NAVIGATION_STANDARD.md), inspected blob 7b83d804ab608036e717ee63bb4a198e7c309140: frequent actions direct, purposeful scrolling, logical Back/Home/Close/Resume, accessibility and physical review. No forced common UI.
Publisher claims, not hands-on verification or commercial evidence.

## Proposed tool inventory and staging
Foundation candidates: dice (standard/custom dice, quantities, modifiers, presets, history, physical roll entry), generic counters (bounded/unbounded, named, reset confirmation), notes (scratchpad, optional saved notes), freeform character sheet and inventory (items/quantity/optional weight and currency). No campaign/account/ruleset needed. Start with minimal useful versions.
Session candidates: initiative/turn order (manual ordering, optional rolls, ties, round and phase, optional actors), conditions and resources, party roster, encounter notes, shared dice/counters. No combat requirement. Maps and projector views (R09), generators and oracle tables, cards/decks (draw/discard/shuffle), quest/NPC journals, time/clocks, reference lookup, campaign library and adventure runner as separate research lanes. Do not promise every module in first release.
Optional advanced: encumbrance, derived stats, combat action economy, spell slots, crafting/trade, calendar/travel, encounter balancing, loot distribution, progression. Ruleset-dependent, demand and rights gated. No default universal HP, initiative or class system.

## Context and interaction
Standalone scratch use (no persistence required), saved personal workspace, linked campaign record, local shared session, contextual campaign overlay. Explicit selection when promoting scratch data or attaching saved record; do not silently merge or mutate other runs. Reuse same tool behavior and typed records across contexts, not separate conflicting implementations. Optional links via stable IDs, visible current scope, missing-link fallback, safe detach preserving underlying data. Each independent tool remains useful if unrelated modules absent. A campaign may declare required capabilities; explain why before disabling one. Separate UI preference (hide/unpin) from actual feature/state disable. No executable extension loading proposed.
"My Satchel" pinned/recent tools and all-tool catalog; direct quick dice action; separate adventure library and party host/join entry. Clear back/close/resume and save status. Long notes/lists may scroll; no forced fixed layout. Accessibility: readable results, large touch targets, no color-only information, optional motion/sound, keyboard support if platform permits. No final navigation/art direction.

## Automation model
Per applicable capability/scope: manual (record physical roll or GM outcome), assisted (calculate/propose, user confirms effects), automatic (resolve explicitly supported rules and commit within permissions). Never treat all modules as having to expose all levels. Separate dice result, interpretation and state mutation. Switching defaults does not retrospectively alter history or silently change campaign rules. Preview calculated effects, identify source/rules version, distinguish manual input from generated roll, show visibility and owner. GM overrides permission-checked and recorded; corrections are compensating actions or explicit rollback with dependencies, not deleting unrelated changes. No client-side claims of authoritative multiplayer outcomes. Reuse shared action IDs and atomic commit principles from R05; no duplicate rewards on retries. Dice randomness appropriate to platform, bounded dice counts and expression parser (no eval), no animation dependency. Public/private/GM roll visibility subject to R08; offline private physical rolls cannot prove fairness. No hidden telemetry or AI requirement.

## Example workflows
1. Open app -> dice -> D20 -> result; no setup, optional history. Target <=2 deliberate taps from Home to first roll for usability testing, not measured.
2. Paper character sheet + digital HP counter + physical dice; no mandatory character record.
3. GM builds turn order manually, adds optional health counters, runs combat, exports notes without campaign.
4. Character attack uses linked dice result; manual mode records only, assisted previews consequence, automatic applies supported rule after valid authority. Switching mode preserves records.
5. During solo campaign open notes or dice overlay, return to exact pending scene; no accidental progression.
6. Party hosts shared dice/counters without authored campaign; local session mechanics R08.
7. Remove optional map link; character and notes remain usable. Hide combat tile without deleting encounters.
8. Restore portable records; exclude transport credentials/live session state per hub save standard.

## Validation and open decisions
Measure first-action taps/time, independent use, permission/visibility, duplicate effects, scope confusion, missing links, save recovery and accessibility; compare physical tabletop workflow. No tests run. Tool staging and My Satchel naming are proposals, not owner-approved release scope. Exact data formats, platform, dependency design, rights and monetization deferred. Next ES-R08 local multiplayer, host authority, discovery, reconnect and privacy. Full hub reconciliation, exhaustive legacy inventory and trademark clearance outstanding.
