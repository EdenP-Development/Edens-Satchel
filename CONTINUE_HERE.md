# Eden's Satchel — ES-R00

Owner selected name and completed repository transfer 2026-12-11. Original repository ID 869312443, public, legacy baseline `66d377a68a336beeb9bd46f5147fb744373b05a7` (2024-10-08). Preserve all original source and history; no runtime changes authorized. Legacy source inspection at pinned baseline retrieved index.html, script.js, story.json, style.css and README.md. Seven nodes, hardcoded choice-text rewards, in-memory inventory/log; restart does not explicitly clear inventory. No runtime tests or exhaustive tree inventory; preserve historical source. PR #1 merged at 0115eccc7ad3bd9044201083143b968fea48a8cb.

## Intent
Infinite worlds. One satchel. Maximum capability. Minimum obligation. Eden evokes fantasy creation and beginnings, the owner's name and Eden Practical's practical ethos. Standalone tools require no campaign; optional modules can combine into a full offline adventure. Support physical dice/manual tracking, assisted and automatic rules, solo short-session autosave, human GM, optional external AI, and same-Wi-Fi cooperative play with individual turns, permissions and reconnect. Projector/maps optional. Provider-independent generation instructions and versioned validated campaign imports; built-in assets, optional custom images/audio/maps, fallbacks and portable packages. Separate world/campaign/save. No mandatory account, cloud, subscription or AI for core play.

## Research plan (initial desk passes documented; validation pending)
- ES-R01 competition, user pain points and market sustainability.
- ES-R02 tabletop fundamentals and beginner session flow.
- ES-R03 rulesets, licensing and homebrew.
- ES-R04 solo/co-op, gamebooks and GM-less play.
- ES-R05 campaign/state architecture.
- ES-R06 AI templates and interoperability.
- ES-R07 independent tools and optional automation.
- ES-R08 local networking, authority, secrets and reconnect.
- ES-R09 physical tabletop, projectors and calibration.
- ES-R10 assets, content packages and rights.
- ES-R11 UX/accessibility and interrupted mobile play.
- ES-R12 technology/reuse assessment.
- ES-R13 pricing/distribution/maintenance.
- ES-R14 import safety, persistence and recovery.
- ES-R15 synthesize findings into CONOPS, requirements, decisions and roadmap for owner review.

Record sources, evidence, limitations and decision implications. Combine overlapping work; no speculative implementation. Name owner-approved; trademark clearance incomplete. Tagline and technical design remain proposals; platform, identifiers, license and signing plan undecided. No publication authorized; bounded foundation development authorized by owner at ES-D00.

## Hub alignment
Follow [ESIP](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/SESSION_INITIALIZATION.md) and new-project starter. Hub recent commit reference `3c71a33f2c5ad6371c5af455f294a5211e365610`; README/ESIP/starter read in preceding planning, not full pinned review. Reconcile fresh head, applicable lessons, registry and toolkit before material work. Hub research-only portfolio registration verified at `6494811f0bf149bd67eceedeb9ab5096e1b6007d`. Scoped registry, toolkit, priorities and lessons excerpts reviewed at earlier pinned reference; full relevant policy reconciliation remains outstanding. Distribution registry deferred pending channel scope. Regular ChatGPT + GitHub first; Work as needed; Codex last resort with explicit approval. Never store secrets or personal campaign saves in public repo.

Current: D01 frozen at 78519e5; D02B/C/D/E.2/E.3/E.4A and F.3B/C passed. F.4A/F.4B full CI 49352011240/49354335162 passed including real import/restart/export/duplicate reimport. G.1 full CI 49355191590 passed. G.2 build passed, emulator pending at first observation; G.3 Maven429 blocker; G.4 running. D02G.5 b20465ccf32229cb96871bebc7bac6e4c8428551 on feature/es-d02-adventure-engine adds dependency-free focused authoring schema drift gate checking runtime required fields, typed operations, structural limits, diagnostic coverage and positive/negative structural examples; adds docs/ES-D02H_ACCEPTANCE_PREPARATION.md. Latest CI 49359406649:queued:null, 49358599539:queued:null, 49357417687:completed:failure, 49356196223:in_progress:null. Next verify latest cumulative CI and actual authoring kit export, inspect schema gate if failure, review D02H legacy blob/source mapping, exact APK and remaining physical gates; no claim of complete JSON Schema engine or runtime equivalence. Minimum 97 core/8 app JVM/20 native unchanged. Hub 45f2c2b06ea36be176c9e047223af2197309305e compared from 6b8aa88, website devlog sync only, no runtime policy impact. Physical QA, starter mapping, portable adventure saves, dice-dependent outcomes, deletion and final content approval remain open. No merge/signing/distribution.

Owner addition (2026-12-13): [ES-R09A personal physical collection](research/ES-R09A_PERSONAL_COLLECTION.md) — future camera/photo import and standalone collection of miniatures, bosses, mobs, characters and other items; reusable sheet/inventory artwork. Carry into R10, R07 and R11; no implementation or release scope change.

Owner scope clarification (2026-12-13): Mobile-first smartphones/tablets; no planned standalone desktop app. Native Android remains leading candidate; optional mobile-controlled projector/display support retained. No desktop parity requirement or finalized platform/engine selection.

Owner commercial preference (2026-12-13): potential free Lite + USD 2.99 one-time Full, replacing earlier $4.99 planning candidate; Google Play preview/trial option to evaluate. Exact feature split, package identities, eligibility and publication undecided. See ES-R13 addendum.

Owner quality direction (2026-12-13): visuals and interaction feedback equally important as functionality, especially dice. Recognizable die-specific geometry, immediate tap/selection feedback, short optional tumble/settle, clear individual results and total, optional clatter and haptics, reduced-motion immediate result. Outcome independent of presentation; no duplicate or changed roll on interruption. Apply visual, audio/haptic and accessibility review as relevant to all modules. Actual device feedback/visual acceptance separate from logic tests.


## Shared troubleshooting and lessons learned — portfolio operating practice
Search the [hub lessons library](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/LESSONS_LEARNED.md) before material investigations. Record transferable issues, failed approaches, verified fixes and workarounds centrally during normal development; link exact evidence, distinguish hypotheses from confirmed outcomes, sanitize public entries, keep private campaign data out of Git. If hub access is blocked, record pending synchronization here. No extra reporting gate or mandatory cross-game feature adoption. Apply relevant startup, navigation, audio/feedback and persistence guidance to the mobile-first product as appropriate.


## Owner direction — ES-D05 mapping reuse (2026-12-14)
Evaluate Eden Ready Map Studio as a reusable foundation for an advanced in-app tabletop/world map builder, not merely raster import. Eden Ready main ea1094bcd7d3aaeefb4b0ea332bc172b6120b583 and its handoff inspected: PR #7 ER-04F verified 54 core/14 emulator tests for manual route tools; ER-04G selection, movement, point/label editing and undo/redo at ec1045a are pending verification, maps/history still session-only. Candidate common primitives: bounded geometry, coordinates/transforms, snapping, viewport, selection/hit testing, editing history, portable serialization, symbol placement and local storage once verified. Satchel-specific extensions to evaluate in D05: dungeon/interior and outdoor/world maps, square/hex/gridless play, terrain and layered decorations, reusable custom symbols and miniature tokens linked to collection/characters, encounter/scene links, manual fog and GM-only layers, projector calibration and public-only views, versioned local map libraries and optional declarative AI-assisted map exchange. These are design candidates, not implemented or promised features. Start with reusable editor primitives and independent standalone map creation, then expand as play demands. Keep emergency-planning semantics, safety content, real floorplans, workspace records and signing identities entirely separate. No cross-app runtime dependency, shared storage, mandatory SDK, or premature extraction; inspect pinned source and rights, test compatibility and use a small independently versioned shared module only if evidence justifies it. Preserve Ready's safety-focused scope and current development priority. D02/D03/D04 sequencing unchanged; revisit at D05 discovery, no implementation now.

## ES-D02H.1 — session recovery and legacy preservation (2026-12-14)
ESIP read; hub main cd02a42265313c2c5a5b8ce2f49210ba5f087d61 compared against 45f2c2b06ea36be176c9e047223af2197309305e: one registry-only commit formally records D05 map reuse; no current scope or policy change. Relevant README, lessons (LL-042), toolkit, registry and priorities reviewed. Feature head b20465ccf32229cb96871bebc7bac6e4c8428551 unchanged; no open PR returned. G.4 run 49358599539 and G.5 run 49359406649 build jobs successful, emulator jobs in progress at observation; avoid redundant retries. Exact recursive tree comparison against original 66d377a68a336beeb9bd46f5147fb744373b05a7 confirms all five legacy blobs README.md, index.html, script.js, story.json, style.css unchanged (5/5). Next verify cumulative emulator and schema gate evidence, starter mapping, then candidate acceptance; no release, merge or physical acceptance. Documentation-only main checkpoint; feature CI left undisturbed.
