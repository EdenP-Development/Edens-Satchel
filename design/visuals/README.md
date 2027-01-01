# Satchel visual development

## `satchel-home-concept.webp`

Candidate generated for Eden’s Satchel, not shipped or approved for a release. Original AI-generated fantasy still life: dark leather satchel, parchment map, journal, dice, amber light and muted olive/gold. No text or third-party characters or logos requested. Source PNG 1536×1024 SHA256 `addfca8304f5e6b3251f0289b977d37968593d5f5cbfa12ae2e59b40499c88c5`; converted (no resizing) to WebP quality 86, 175632 bytes, SHA256 `3798520d3c7b0a0310dd4bf7f041f448cace6c0941e29e90e8f7a0aceca43c37`. Git blob `5397dde9c9b6b96e567d0477bbb910e5f24faf90`. Visual review confirmed intended foreground composition and dark negative space. This is an art candidate; not a claim of product screenshot, final logo, or user acceptance.

Integration criteria: native accessible title, no text baked into artwork, responsive crop or alternative stacked layout for large text, contrast checks at actual phone/tablet sizes, optional decorative image semantics, no extra scrolling for essential controls when feasible, no internet dependency. Preserve current route tags and test coverage. Do not use a visual-only mockup as functional proof.

## `lantern-road-crossroads.webp`

Original generated artwork for the first built-in Lantern Road scene, The Crossroads: dusk, branching road, traveler with lantern, scattered supplies. Grounded painterly fantasy, olive/amber/brown, text-free. Reviewed the actual artwork against current built-in scene wording; candidate only, not yet in app. Source PNG 1672×941 SHA256 `a3f4cba8bbbadb27e542f521bd1537b991e85781e6900ff19641cfc8a9ff61a0`; converted without resizing to WebP quality 84, 303228 bytes, SHA256 `09b6f8a54b236857e8eccafa634094ae652b7d7c759b32b4b780a19eeb2db205`, Git blob `3b46ca86a55dc05bafbf859dba990c99d0b06f23`. Future binding must be exact built-in definition and scene, not title matching; no narrative/progression changes; native readable text and accessible choices, no image requirement for external content. Review actual crops and device size before acceptance.

## `lantern-road-bridge.webp`

Original generated illustration for The Old Bridge in The Lantern Road. Main road crosses an old stone bridge at dusk, with a dark passage at the left approach (illustrative, not an exact spatial map). No player or lantern shown, so it is compatible with either route/inventory state. Source PNG 1672×941 SHA256 `73f605952b1049ff1efbb492818f76d629098fa213f0025b4b0fe64b2b7ac615`; WebP quality 84, no resize, 338462 bytes, SHA256 `83895d475571cbaf60b30bf36b9e28bb57dcaeae5fa18ff27dbda1f36a5e5348`, Git blob `582e121f2e1a8cca55ffd6d9064444baaca1e91d`. Manually reviewed illustration candidate. Bind with exact BuiltInAdventures.lanternKey and `bridge` scene ID, leave conditions and text untouched; no use for imported definitions matching only title. Not yet in app.

## Runtime candidate

ES-PLAYTEST-04C copies both exact scene WebP blobs into `android/app/src/main/res/drawable-nodpi/` with underscore resource names. Exact built-in key and scene ID binding; 156dp decorative crop above native text. Await rendered screenshots and functional regression; no art for unmapped endings or unrelated adventures.
