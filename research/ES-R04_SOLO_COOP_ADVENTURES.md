# ES-R04 — Solo/cooperative adventures and GM-less play (2026-12-12)

Initial desk research; no playtests, implementation or third-party content adoption.

## Sources
- [Ironsworn](https://tomkinpress.com/pages/ironsworn), [digital edition](https://tomkinpress.com/products/ironsworn-digital-edition), [Starforged](https://tomkinpress.com/pages/ironsworn-starforged): solo/co-op/guided roles, moves, quests and oracle prompts; genre transfer is a useful design reference.
- [Mythic GME 2e publisher listing](https://wordmillgames.itch.io/mythic-game-master-emulator-second-edition): oracle questions, random events and variable adventure tempo; do not copy proprietary tables.
- [Writing with Ink](https://github.com/inkle/ink/blob/master/Documentation/WritingWithInk.md): conditional choices, variables, branching and gathering paths; [runtime guide](https://github.com/inkle/ink/blob/master/Documentation/RunningYourInk.md) as later interoperability reference, not dependency selection.
- [Choice of Games delayed branching](https://www.choiceofgames.com/2011/07/by-the-numbers-how-to-write-a-long-interactive-novel-that-doesnt-suck/), [interesting choices](https://www.choiceofgames.com/2010/03/5-rules-for-writing-interesting-choices-in-multiple-choice-games/), [endgame design](https://www.choiceofgames.com/2016/11/end-game-and-victory-design/): consequences via persistent state, reconverging paths, meaningful later variation and differentiated endings.
- ES-R01B prior gamebook competitors remain relevant; no new hands-on comparison here.

## Design hypotheses
Separate scripted authored adventures (player plays, no required improvisation), procedural events (bounded authored tables), oracle-assisted freeform play (players interpret results), human-guided play and optional external AI. Combine as configured. Offline authored mode must not require any AI or external service. Explicitly communicate limits of finite choices; unsupported freeform action may be handled by human/AI handoff or agreed manual adjudication, not pretend an offline script understands arbitrary intent.
Use branch-and-rejoin with persistent flags, relationships, inventory, quests and world changes. Preserve meaningful consequences rather than cosmetic choices. Conditions may reveal or disable options with spoiler-safe explanations; always provide valid continuation, explicit ending or intentional pause. Allow multiple endings, partial success, failure-forward and optional side adventures. Do not require every adventure to contain combat.
Random tables: typed entries, weights, eligibility, repeat policy, bounded draws, deterministic seed/state where appropriate, explicit fallback. Never regenerate committed outcomes on resume. Keep narrative text distinct from state effects. No executable imported logic. Avoid arbitrary complexity and unbounded procedural loops.
Co-op: separate individual actions from shared party decisions; configurable vote/leader/consensus/GM policy, explicit tie and absence handling, no automatic unauthorized actions. Host commits one authoritative outcome, prevents duplicate effects, handles reconnect. Solo and pass-and-play use same conceptual state; local networking details deferred R08. Authored campaigns declare supported player counts, party scaling policy and incompatible modes; no promise every campaign works in every mode.
Portable sessions: autosave committed choice/outcome atomically, preserve pending roll/decision, recap without spoilers, pause any time, no mandatory journaling, optional session notes. Separate original campaign, active run, characters and chronicle. Replay creates new run; optional rewind/branch save explicitly configured; do not overwrite prior progress. Sequel import carries selected compatible state via preview and consent; avoid silent migration.
Campaign authors select length, tone, genre, mechanics, preparation and modes. Include concise scene text, meaningful choices, optional art, progress milestones and clear endings. Support short one-shots and longer arcs. Generate chapter-by-chapter against shared continuity when needed; R05/R06 define actual format.

## Formative acceptance proposals
A: offline authored one-shot from import through ending without GM, AI or mandatory notes.
B: early choice changes later scene after paths rejoin; alternate run preserves first save.
C: interruption before/after random resolution cannot reroll or double-apply rewards.
D: two players resolve personal turns and party vote, including tie/absence, with single outcome.
E: procedural table has no eligible entries; declared fallback or clear pause, no infinite loop.
F: finite script handles unavailable choices, terminal nodes, deliberate cycles and conditional dead ends; validate graph and bounded state exploration, not claim exhaustive proof.
G: sequel selectively imports character/world state without modifying previous campaign.
H: manual/oracle mode can operate independently; authored mode does not require oracle interpretation.
I: short-session play and recap tested with owner group; measure friction, comprehension, agency and enjoyment rather than assume outcomes.

Next ES-R05 campaign/state architecture: formalize content vs runtime state, identifiers, declarative conditions/effects, graph validation, versioning, dependency and save boundaries. All proposals subject to synthesis and owner approval; no platform, runtime or license selected.
