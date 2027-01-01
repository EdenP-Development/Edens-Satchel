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
