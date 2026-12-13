# ES-R11 — UX, accessibility and interrupted play (2026-12-13)

Research only; no runtime, visual assets, UI framework or platform selected. No usability tests performed.

## Evidence
- [NN/g progressive disclosure](https://www.nngroup.com/articles/progressive-disclosure/), [recognition and recall](https://www.nngroup.com/articles/recognition-and-recall/), [complex applications](https://www.nngroup.com/articles/usability-heuristics-complex-applications/): prioritize primary actions, contextual help, visible options and recoverable errors. General usability guidance, not proof of our navigation.
- [WCAG 2.2](https://www.w3.org/TR/WCAG22/): web reference for contrast (AA normal text 4.5:1, large text 3:1), nontext contrast, keyboard access, focus, labels, target size (AA 24 CSS px subject to exceptions), alternatives to dragging and motion. Aim for larger comfortable touch controls; native platform units/requirements distinct. No compliance claim.
- [Android saving UI states](https://developer.android.com/topic/libraries/architecture/saving-states): transient UI restoration distinct from durable app data; process death and configuration changes need testing.
- Hub GAME_UI_NAVIGATION_STANDARD.md blob 7b83d804ab608036e717ee63bb4a198e7c309140 and GAME_DESIGN_PACING_RESEARCH.md blob f0ee345a446c51e47c0576d3649ad63b4dc44c43 inspected: direct actions, bounded thematic screens, purposeful scrolling, visible exits, teach/practice/combine/challenge, assess enjoyment separately from correctness. No mandatory shared framework.

## Proposed information architecture
Home with direct Resume (when active), quick dice, quick capture, pinned/recent tools and explicit Host/Join. Four candidate intent destinations: Use (tool catalog/workspaces), Play (adventure library, solo/shared), Create (workshop, import/export, rules/world drafts), Collect (creative library, miniatures, field inbox). Settings/About accessible; search within large catalogs. Host/Join cross-cutting, not a required campaign. Avoid duplicate records or different implementations across destinations; cross-links retain scope. No forced profile/account/tutorial, permissions asked only when relevant. No empty resume button pretending a save exists. First launch shows usable tools and optional sample adventure. Quick capture: take/select image, confirm save to private inbox, optional notes/tags later; preserve draft on interruption, distinguish saved vs temporary, camera denial leaves picker. Camera quick action should not trigger permission until selected.

## Interaction and visual direction
Fantasy identity through warm leather/parchment, restrained botanical/metal accents and thematic icons; readable plain-text labels, neutral high-contrast alternatives, avoid elaborate textures behind body text. Optional themes do not change semantics. Use compact cards, tabs or pages where appropriate, purposeful scrolling for journals and dense inventories; no forced wheel or gesture-only controls. Logical Back/Home/Close/Resume, preserve pending action when opening tools. Explicit current scope (private, character, campaign, shared session), role and automation mode. Distinguish draft/committed/sync pending/offline/error; status text rather than color only. Confirm genuinely destructive actions and exports; reversible editing where feasible. Separate GM workspace (encounter, party, hidden notes, map controls), player workspace (own character, current turn, permitted scene/actions), public display (minimal read-only view). A person may switch authorized roles; never expose secrets through previews or recents.

## Accessibility and interruption
Readable scalable text, semantic labels and focus order, screen reader announcements for rolls/turn changes/errors without excessive chatter, sufficient contrast, non-color cues, keyboard and non-drag alternatives where supported, comfortable touch targets, reduced motion, independent music/SFX/mute, optional haptics, captions/text equivalents for gameplay-relevant audio. Do not make essential instructions image-only. Reflow on portrait/landscape and large text; avoid clipping and forced timing. User content can be inaccessible: allow alt text/captions, text-only fallbacks and identify limits. Preserve durable committed outcomes plus pending decisions; transient scroll/filter/selection restored when safe, never replay action on UI restoration. Show spoiler-safe recap and one clear resume action. Distinguish local saved state from shared host acknowledgment. For solo no mandatory timer or journaling; optional concise coach with skip/reopen; short starter introduces one mechanic at a time, practice then combination and challenge. No fixed adventure duration claim.

## Formative acceptance hypotheses (not results)
U1 first launch roll D20 without setup, target <=2 deliberate taps from home after launch; compare direct roll vs dice tray.
U2 quick capture offline, save to inbox without mandatory tagging, deny permission and import alternative.
U3 resume after background, rotation and process death with exact committed progress, pending choice and no duplicate effects.
U4 navigate from scene to character/dice and back; no lost progress or incorrect shared scope.
U5 novice plays prepared original one-shot with contextual coach; experienced user skips; record comprehension and enjoyment.
U6 host shared counters without campaign; guest understands connection/permissions and recovery.
U7 GM reveals map to public display; no private data in public payload, UI or recents.
U8 large text, screen reader, keyboard, reduced motion, contrast, touch and orientation checks on actual supported targets.
U9 import invalid campaign, understand repair instructions, retain existing save.
U10 find field photo by tags, attach to two records, preview selected export and exclude private metadata.
Measure task completion, taps/time, errors, help use, perceived difficulty, recovery and enjoyment with voluntary diverse participants; no production telemetry authorized. Targets provisional; small samples not generalizable. No accessibility certification.

Next ES-R12 technology and reuse assessment. Compare native, web/hybrid and engine candidates against actual workflows, licensing, offline persistence, LAN hosting, camera/media, projector and accessibility; do not choose solely by familiarity. Remaining applicable hub review, exhaustive legacy inventory, exact licensing and trademark clearance outstanding. Owner review required before implementation.
