# ES-PLAYTEST-01 — First meaningful internal playtest

Owner direction (2026-12-31): visuals are as important as functionality. Prepare a cohesive, useful mobile tabletop experience before the first persistent APK; do not wait for multiplayer or advanced mapping. Hub d28131ff1a00889a6cd3037d66d4e7e0c60d56c1 compared from cdee11e: Ledger/Anchor registry/backlog additions only. EDT-10 native visual capture recipe reviewed.

## First playtest acceptance
- Review actual app screenshots, not mockups: home, dice tray/history, counters, characters, inventory, initiative, creative collection, adventures, backup. Capture populated scenarios and key dialogs in subsequent passes.
- Grounded fantasy visual identity, clear hierarchy, readable type, consistent color and controls, meaningful empty states, minimum 48dp touch controls, sensible phone/tablet layout. Home should be a useful organized satchel, not a flat developer demo list; retain existing routes and avoid hiding tools from users. Remove or relocate developer-only demonstration content only with test-aware changes.
- Review dice geometry, results, feedback controls, adventure scene readability, creative art placement, and form/confirmation clarity. Verify physical audio, haptics and responsiveness separately. Include landscape and larger text/tablet acceptance before claiming full visual polish.
- Preserve existing functional and persistence regression gates; current backup v1 clearly labels excluded data. Comprehensive portable workspace restoration continues as a separate work lane, not a prerequisite for a first limited playtest.
- Stable isolated QA identity, owner recovery, trusted signing, controlled private delivery and verified update continuity; no public release. No credentials or real user records in public repo.
- Baseline capture uses exact same-run debug APK, synthetic data only, validated PNG structure and source/device receipt. Captures intended to enable manual pixel review; no visual acceptance claimed until actual images inspected. Branch-only visual job avoids unrelated runs; no runtime change.

PR #4 D03J.01 merged d9847b53e18b42b561bf650aeaea2d8b49ad77f6; exact reviewed head matched main content. 223 configured checks per candidate workflow and automatic code review no findings. Main CI pending at start of this checkpoint. Next: inspect visual artifacts, refine top priority screens and run full regression plus visual captures; then prepare owner signing and physical playtest. D03J.02 media/adventure backup remains next backup milestone.

## Actual visual triage
See [issue #5](https://github.com/EdenP-Development/Edens-Satchel/issues/5). Baseline and grouped home ten-image sets have verified ZIP/PNG SHA256 receipts. Grouped home at 060b81f8 visibly improves route hierarchy at API 36 portrait, retains the starter demo below the primary routes and still has dark status icons. Next candidate fixes system bar icon appearance based on actual branding/app surface, with startup transition assertions. Not yet physical acceptance, populated screen review, or final art.

## Populated visual evidence candidate
The expanded lane retains all ten original comparison views before inserting disposable synthetic data for four more populated views, character editor, cancelled encounter confirmation and actual built-in adventure scenes (18 total). Creative screenshot uses metadata only, not a real photo; populated media/portrait styling and device review remain future work. Source/device and PNG hashes retained; no runtime change.

## Product home cleanup candidate
Accessibility / reduce-motion remains visible. Developer demonstration and foreground status are kept for diagnostics and existing data/recovery coverage, but are hidden by default behind an explicit Diagnostics action. Tests exercise disclosure, recreation, and exact cold restart. Pending actual visual and functional acceptance.

## Home art candidate
[Original generated satchel concept (WebP)](../design/visuals/satchel-home-concept.webp) is a proposed hero/background, not yet an in-app asset. Generated as a text-free still life with dark left negative space and focal objects on the right. Retain native title text, preserve route visibility, compare actual crops/contrast and font scaling, and avoid adding decoration that displaces the toolkit. See [candidate notes](../design/visuals/README.md).

## Populated review and actual art integration candidate
All 18 hashes matched receipt for [visual artifact 18376745460](https://github.com/EdenP-Development/Edens-Satchel/actions/runs/53075652840/artifacts/18376745460). Review of eight detail views identifies default purple highlights/cards inconsistent with theme, below-fold content (not evidence of clipping), plain story framing and clear editor/dialog/active-turn information. Home candidate embeds the exact local WebP as decorative imagery, with native text and dark scrim. For narrow/large-text layouts, title gets full width below artwork. Actual new screenshots, accessibility and on-device testing pending.

## Palette candidate
[Role and contrast table](../design/visuals/PALETTE.md) records explicit olive, brass, moss, copper and neutral Material color roles to remove unintended default purple from cards/active turns. Opaque text-pair design calculations exceed 4.5:1; actual pixel, focus and accessibility review remain pending. Wait for current runs before changing runtime theme.

## Runtime palette candidate
ES-PLAYTEST-03D applies the measured exact color roles to the shared Material theme, adding an instrumentation assertion for role identities and 23 opaque color ratios. All existing functional routes and controls remain. Compare actual captured screens to prior visual artifacts; no claim of rendered color or accessibility acceptance until inspected.

## Adventure illustration candidate
[The Crossroads](../design/visuals/lantern-road-crossroads.webp) is an original visual candidate for the first built-in The Lantern Road scene, kept outside runtime. A traveler holds a lantern beside supplies at a dusk road fork; no baked-in story text. Future artwork binding must match exact built-in definition and scene identity, keep text/choices accessible, and fall back gracefully for unmapped/imported adventures. No runtime alteration, no additional compile run. Private APK delivery and owner recovery remain separate signing gates.

## Illustrated home review and second scene candidate
Actual [illustrated home visual artifact](https://github.com/EdenP-Development/Edens-Satchel/actions/runs/53077400403/artifacts/18376558550) has 18 verified PNGs; reviewed phone home shows readable title and all eight main routes in view. [The Old Bridge](../design/visuals/lantern-road-bridge.webp) is a companion original scene candidate, showing crossing road and dark passage (illustrative, not a tactical map). Do not infer player inventory in art. Exact built-in key/scene match only, no imported title matching; current two ending scenes remain unmapped until assets exist.


## ES-PLAYTEST-04C — scene illustration runtime candidate (2026-12-31)
02C 53075652840 and 02D 53076246598 all four jobs passed; actual emulator logs each show 30 native tests, zero failures/errors/skips and 26 integrated acceptance markers. 03B/03D build, startup and visual jobs passed, full emulators still running at observation. Palette artifact 18376427636 ZIP SHA256 c637bff8b3c8029312ca5141c07e7743f6f6163303df2e7eeceebe851cbb2fbd, 18/18 PNG hashes match revision 5025b13e7d8db5d12c8d8b94d5c3838de3922111 and APK SHA256 88b5911984083c0b03bf1101fa8aac2ab940ce785b6a5c0686d9656a57f7df35. Phone detail screenshots show moss dice selection, olive cards, brass active turn and consistent editor/dialog surfaces; no purple visible in reviewed views. Hub d28131ff unchanged at review. Add exact two original candidate WebP blobs under drawable-nodpi; bounded 156dp decorative cropped art only for exact Lantern Road key and crossroads/bridge IDs, no added semantics speech, native narrative and choices unchanged. Existing journey test extended for exact identity, unrelated revisions/digests, art presence/recreation and unillustrated endings/Breakfast; native gate unchanged (31). No new dependencies, migration, signing or publication. Await actual two scene screenshots and cumulative regression; large font/tablet, physical review and private signing/delivery remain open.


## ES-PLAYTEST-05A — dice result priority and actual roll visual evidence (2026-12-31)
Hub d28131ff unchanged. 04C run 53079571068 build and startup smoke passed; visual/emulator pending at observation. 03B/03D full emulators still active. Dice result card now emphasizes the resolved total and subtotal/modifier before the individual faces, with width-based wrapping of 1–5 64dp dice per row (stable indices and no changes to randomness, saving, motion, cues, or enabled controls). Extend existing percentile/recreation test for displayed total and result detail; minimum 31 native tests unchanged. Capture script preserves the 18 comparison screenshots, verifies untouched seeded fixtures before performing two actual disposable D20/D100 rolls, adds 19-d20-result and 20-d100-pair-result and requires exact count/order/ranges of two new history records plus all prior entries and other fixtures unchanged. Python parse passed locally; Android and rendered evidence pending. The result remains in scrollable tray below Roll; large-font/tablet/physical feedback still requires review. No signing, release, or new dependency.
