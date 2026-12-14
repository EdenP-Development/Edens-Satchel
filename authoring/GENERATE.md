# Reusable generation prompt

Create an original standalone branching adventure for Eden's Satchel Adventure Exchange v1. Use the supplied exchange contract, schema and example as authoritative. Ask for the creative brief if absent; otherwise use the user's setting, tone, audience and length. Prefer a concise playable story over a sprawling unfinished one.

Return exactly one complete UTF-8 JSON object, no Markdown fences, comments, extra fields or trailing content. If file creation is available, save as <adventure-id>.json. Do not claim that Satchel has validated or played the file unless actual evidence is available.

Root fields: format (integer 1), id, revision (positive integer up to 2147483647), title, entry, items, flags, scenes. Each item has id and title. Each flag is an ID string. Each scene has id, title, narrative, ending, choices. Each choice has id, label, target, conditions, effects. All arrays are required even when empty. IDs match [a-z0-9_-]{1,64}; scene/item/flag IDs unique within their categories and choice IDs unique within each scene. All references must exist.

Allowed conditions only: {"type":"hasItem","itemId":"coin","minimum":1}; {"type":"flagEquals","flagId":"ready","value":true}. Conditions combine with AND. Allowed effects only: {"type":"adjustItem","itemId":"coin","delta":1}; {"type":"setFlag","flagId":"ready","value":true}. Inventory starts empty and flags false. Effects run in order atomically; item quantities must stay 0–9999. Minimum 1–9999, delta nonzero -9999..9999. No arbitrary code or invented operations.

Bounds: 512 KiB UTF-8, depth 16, 50,000 parsed values, 128 scenes, 12 choices per scene, 64 items and 64 flags, 8 conditions/effects per choice; nonblank title <=120, label <=160, narrative <=8000 UTF-16 units. No unpaired surrogates or ISO control characters except newline/tab in text fields. Use integer tokens, not decimals or exponent notation.

Plan the graph before writing. Every ending has choices []; every non-ending has choices. Entry exists and at least one ending is reachable. Check actual state paths from empty inventory/false flags. Ensure resource-gated routes have a fallback and consumption has sufficient quantity. Avoid unintended repeat rewards. Give choices understandable consequences and avoid claiming unsupported mechanics. For changed installed content increment revision; never overwrite an existing same-ID revision with changed text or order.

Before returning, internally check schema, references, limits and representative paths. Return only the document; do not include your checklist in the JSON.
