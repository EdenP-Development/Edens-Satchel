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

Current: D01 frozen at 78519e5; D02B/C/D/E.2/E.3/E.4A passed. F.3B/C complete cumulative CI 49340246414 and 49341361813 passed (includes four Breakfast War endings and registry tests). F.3D actual picker import acceptance 49342445056 blocked at build by confirmed Maven HTTP429 job 151841155436, emulator skipped. D02F.4A 87ec5ad99f9b8fba487d10d62c7c3067b2751e0f on feature/es-d02-adventure-engine adds per-definition native CreateDocument JSON export, immutable selected definition, canonical encoding, bounded exact provider readback, explicit definition-only scope, cancellation/error messaging, three app JVM tests (96 core/8 app JVM/18 native minimum). Latest CI 49352011240:in_progress:null, 49342445056:completed:failure, 49341361813:completed:success. Next reconcile cumulative CI, add actual picker export/import roundtrip and source record preservation; pending export intentionally not restored after activity recreation (empty provider destination possible; no success claim). Then D02G authoring/AI kit. Hub 7e8ff14a4dd7b878a6ad0f89eb11ea1620dbe578 compared from c3cb922; Sector Rebound release updates and BUS-01E narrow optional supporter cosmetic download exception, no Satchel monetization change authorized; no relevant runtime changes. Physical QA, starter mapping, portable adventure saves, dice-dependent outcomes, deletion, final content approval remain open. No merge/signing/distribution.

Owner addition (2026-12-13): [ES-R09A personal physical collection](research/ES-R09A_PERSONAL_COLLECTION.md) — future camera/photo import and standalone collection of miniatures, bosses, mobs, characters and other items; reusable sheet/inventory artwork. Carry into R10, R07 and R11; no implementation or release scope change.

Owner scope clarification (2026-12-13): Mobile-first smartphones/tablets; no planned standalone desktop app. Native Android remains leading candidate; optional mobile-controlled projector/display support retained. No desktop parity requirement or finalized platform/engine selection.

Owner commercial preference (2026-12-13): potential free Lite + USD 2.99 one-time Full, replacing earlier $4.99 planning candidate; Google Play preview/trial option to evaluate. Exact feature split, package identities, eligibility and publication undecided. See ES-R13 addendum.

Owner quality direction (2026-12-13): visuals and interaction feedback equally important as functionality, especially dice. Recognizable die-specific geometry, immediate tap/selection feedback, short optional tumble/settle, clear individual results and total, optional clatter and haptics, reduced-motion immediate result. Outcome independent of presentation; no duplicate or changed roll on interruption. Apply visual, audio/haptic and accessibility review as relevant to all modules. Actual device feedback/visual acceptance separate from logic tests.


## Shared troubleshooting and lessons learned — portfolio operating practice
Search the [hub lessons library](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/LESSONS_LEARNED.md) before material investigations. Record transferable issues, failed approaches, verified fixes and workarounds centrally during normal development; link exact evidence, distinguish hypotheses from confirmed outcomes, sanitize public entries, keep private campaign data out of Git. If hub access is blocked, record pending synchronization here. No extra reporting gate or mandatory cross-game feature adoption. Apply relevant startup, navigation, audio/feedback and persistence guidance to the mobile-first product as appropriate.
