# ES-R15 — CONOPS and development roadmap (2026-12-13)
Status: proposed baseline for owner review. Initial desk research complete, empirical validation incomplete. No implementation or publication authorized.

## Commander's intent
Eden's Satchel: Infinite worlds. One satchel. Maximum capability. Minimum obligation. Deliver a mobile-first offline tabletop toolkit and playable adventure engine, useful independently of campaigns, rulesets, accounts, cloud or AI. Physical and digital play coexist. Make the simplest workflow excellent before scaling. Distinct grounded fantasy identity with muted olive/antique gold; owner likes direction, not final art. Owner-approved name, mobile phones/tablets, no planned desktop application, camera collection and real-world inspiration capture; potential free Lite + USD 2.99 paid Full and Google Play preview/trial evaluation. Exact monetization, platform/toolchain, package identities, art and release scope remain decisions. No mandatory ads/subscription/server proposed.

## Operating concepts
1. Quick use: dice/counters/notes without setup; optional pinned tools.
2. Personal workspace: reusable character templates, inventory, collection, field capture and local notes.
3. Adventure: choose/import original authored content, play offline with supported choices and typed effects, autosave/resume, optional coaching, chronicle and sequel export. No mandatory improvisation or live AI.
4. Tabletop group: physical dice/sheets/minis or digital equivalents; standalone shared tools or authored co-op, same reachable LAN, host authority distinct from GM, personal and shared actions, role-filtered public display.
5. Workshop: human or external AI uses versioned generation contract, validates and repairs staged content, optional media; no executable imports or live provider dependency.
6. Collect: capture quickly into private inbox, organize later, use original or derivatives in multiple campaigns, physical counts separate from fictional quantities; selective AI/LAN/export sharing.

## Requirements and evidence trace
Priority F = initial foundation; A = first playable alpha target; B = candidate beta expansion; L = later evaluation. Priority means sequence, not release promise.
| ID | Requirement / acceptance evidence | Phase | Research |
|---|---|---|---|
| ES-01 | Launch to usable dice, no account/campaign, target <=2 deliberate taps; actual device | F | R01,R07,R11 |
| ES-02 | Versioned local records, durable atomic effects and no duplicate reward on retry/crash; fault tests | F/A | R05,R14 |
| ES-03 | Manual freeform sheets, inventory, counters and notes usable independently; no mandatory HP/class | F/A | R02,R03,R07 |
| ES-04 | Minimal authored adventure offline with meaningful branches/rejoin, ending and resume; full playthrough | A | R04,R05 |
| ES-05 | Declarative typed conditions/effects, no arbitrary code; structural/semantic import validation with repair diagnostics; negative fixtures | A | R05,R06,R14 |
| ES-06 | Provider-independent generation kit, example and local import; at least one actual external generation and repair test, broader comparisons later | A | R06 |
| ES-07 | Versioned backup/export/restore; no transport credentials, preserve originals; actual roundtrip and upgrade | F/A | R05,R14 |
| ES-08 | Pinned campaign/ruleset revision, independent run and character instances; no silent migrations | A | R03,R05 |
| ES-09 | Optional original/freeform starter rules and manual/assisted automation, explicit coverage; no third-party text without rights | A/B | R02,R03,R07 |
| ES-10 | Quick camera/picker capture, private inbox, local reuse and safe media import/export; permission denial/restore test | B | R09A,R10,R11 |
| ES-11 | Same-Wi-Fi shared tools, host auth, reconnect without duplicate actions, two/four physical devices no WAN | B | R08,R14 |
| ES-12 | Cooperative authored play, individual and party decisions, role privacy and explicit pause/recovery | B | R04,R08 |
| ES-13 | Raster map import, physical scale and calibrated public display; measured physical test and no secret payload leakage | B/L | R09 |
| ES-14 | Optional art/audio, fallback chain, stable asset IDs, exact rights and archive receipts; text-only playable | A/B | R03,R10 |
| ES-15 | Accessible readable UI, logical navigation, reduced motion, audio controls, interruption and permission recovery | F onward | R11 |
| ES-16 | Lite/Full migration, user data export in both, store-specific identity/entitlement checks if selected | commercial | R13,R14 |
| ES-17 | Explicit rights, privacy, signing, archive, exact artifact and owner publication gates | all distributions | R03,R10,R13,R14 |

## Proposed architecture and technology
Native Android Kotlin/Compose leading recommendation given mobile-only plan, existing Android Starter v1.0 pinned 7325ef229eb002d0e883fd01aead3a758c24109b (historical CI, not product proof). Room/SQLite and private media files candidates. Engine-neutral JSON content + optional bounded ZIP media manifest; separate immutable content versions, drafts, mutable runs, personal library, transport and view state. Typed action/condition/effect contract, durable commit and recipient-specific projection. No forced common SDK, desktop/web edition, custom crypto, AI API, account or server. Test native high-risk capabilities before committing dependencies; alternative hybrid only if concrete blocker. Do not select transport until authenticated offline behavior verified. Original content first; external ruleset packs deferred until exact license and scope review.

## Phased roadmap (no dates or fixed feature promises)
ES-D00 readiness: owner accepts/adjusts plan, select platform and provisional target SDK, inspect legacy tree/license, preserve original baseline, reconcile applicable hub policies, document package/channel/signing plan and rights/privacy boundaries, choose pinned starter and build/test path. No signer provisioning until authorized persistent distribution gate.
ES-D01 foundation: smallest useful native slice, themed accessible Home, D20/manual dice and counters, versioned local persistence, backup skeleton and tests. Standalone no setup. Disposable CI only until signer gate.
ES-D02 adventure vertical slice: one original short Breakfast War or other owner-approved premise, text-only scene graph, choices and persistent effects, import validator and repair report, save/resume, portable roundtrip. One independent generated campaign test. Complete end-to-end before expanding; no required media or multiplayer.
ES-D03 tabletop tools and creative library: freeform character/inventory/notes, initiative, optional manual/assisted links, capture/picker, reusable local asset references and optimized derivatives, starter art/fallbacks; actual storage and permission tests.
ES-D04 LAN: first shared dice/counters/initiative without campaign, authenticated admission and role views, then authored co-op, physical no-WAN/reconnect tests. No host migration initially.
ES-D05 physical tabletop: raster maps and overlay, physical calibration, public-only display, optional tokens/manual fog, actual projector test. Print/export and advanced format support only when justified.
ES-D06 integrated beta: original sample adventures, accessible UI, generation kit revision, measured owner/group usability, exact signed upgrade and restore, licensing and privacy, approved itch candidate if desired. Phase gates depend on advertised scope; defer optional unready features explicitly, no public beta assumed.
ES-D07 commercial: evaluate separate Lite/Full variants from one source, USD 2.99 preferred, genuine useful Lite and compatible migration, optional free guest feasibility, Google Play preview/trial eligibility, Fire tablet/itch as justified. Verify actual store policies, signing, rights, support and acceptance before owner-approved publication.
Later backlog: full external SRD automation, procedural/oracle systems beyond minimal, elaborate creator UI, large chapter assembly/continuation, advanced map formats, printing, automatic mini tracking, background removal, voice/sketch capture, themed packs, additional mobile OS only if justified. Keep architecture extensible without implementing every abstraction now. No desktop app planned.

## Decision register and stop conditions
Owner review required: approve native Android candidate and bounded D00/D01 scope; confirm original starter adventure premise when relevant; select actual identifiers/channel and license after evidence, internal signer custody plan before persistent APK. Lite feature split, pricing finalization, trial eligibility and guest access deferred to commercial readiness. Formal trademark clearance incomplete. Exact third-party art/audio/ruleset rights unresolved. No claim of validated market demand, accessibility compliance, security certification or physical tests. Stop on data loss, incorrect signer, untrusted imports, private leakage, rights uncertainty or missing mandatory gate. Use regular ChatGPT + GitHub, Work as necessary, TUBER for physical/local, Codex only explicit last resort. No speculative infrastructure.

## ESIP checkpoint and research inventory
Hub main resolved 6494811f0bf149bd67eceedeb9ab5096e1b6007d; compare from prior 3c71a33f2c5ad6371c5af455f294a5211e365610 returned one commit changing only PORTFOLIO_REGISTRY.md (+4), research registration checked. README, ESIP and new-project starter reread; prior scoped toolkit, lessons, rights, save, signing, recovery, release, UX and pacing excerpts remain applicable. Not exhaustive policy audit; recheck relevant exact policies at D00.
Product main before synthesis 5651f9ae93fbc69ba83e614941ae722ed5738949; open PR search returned none, push workflow lookup returned none (not passing CI). Compare with legacy 66d377a68a336beeb9bd46f5147fb744373b05a7 returned 38 commits ahead, zero behind, 17 added documentation files only. All 16 research files R01–R14 including R01B/R09A retrieved at pinned product head. Legacy source unchanged by cumulative compare; exhaustive tree enumeration remains unavailable/not performed. Preserve all legacy files and history. Research references are desk evidence, not independently revalidated every source in synthesis. No runtime tests executed. Hub APP_REGISTRY distribution entry deferred until identity/channel established. Next: owner review; then D00 only if approved.
