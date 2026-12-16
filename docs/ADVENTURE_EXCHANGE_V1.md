# Eden's Satchel adventure exchange v1 (draft)

Scope: portable definitions only, not saved journeys, personal records, media, ZIP packages or executable code. No account, network or AI provider required by the exchange format.

Use UTF-8 JSON without a BOM, comments, trailing commas, duplicate keys or trailing documents. All fields listed below are required; unknown fields are rejected. Integers only, no fractions/exponents. Arrays preserve author order. Strings must contain valid Unicode; narrative is inert text. Use lower-case ASCII identifiers matching [a-z0-9_-]{1,64}.

## Required objects
- Root: format (1), id, revision (positive integer), title, entry (scene ID), items, flags, scenes.
- Item: id, title. Flags: array of string identifiers, initially false.
- Scene: id, title, narrative, ending (boolean), choices. Ending scenes have no choices; other scenes need at least one.
- Choice: id (unique within scene), label, target (existing scene ID), conditions, effects. Conditions are ANDed; empty means true. Effects execute in order against a candidate, all-or-nothing. Inventory starts empty.
- Condition: {"type":"hasItem","itemId":"coin","minimum":1} or {"type":"flagEquals","flagId":"ready","value":true}.
- Effect: {"type":"adjustItem","itemId":"coin","delta":1} or {"type":"setFlag","flagId":"ready","value":true}. Negative delta consumes items. Underflow/overflow rejects the entire choice.
- Quantity 0–9999; minimum 1–9999; delta nonzero within -9999..9999.

## Bounds
512 KiB UTF-8 input; depth 16 (root depth zero), 50,000 parsed values, 8,000 UTF-16 units per string. Titles 1–120, narrative 1–8000, labels 1–160 (nonblank). At most 128 scenes, 12 choices per scene, 64 items and 64 flags, 8 conditions and 8 effects per choice. Some otherwise valid in-memory definitions may exceed aggregate exchange limits. Export fails rather than truncates.

## Identity and authoring
The compact exporter uses fixed field order, JSON escaping, UTF-8, no extra whitespace, preserved array order. It validates its own round trip. This is Satchel's deterministic v1 exchange encoding, not RFC 8785. Run identity remains the existing SHA-256 binary v1 definition digest; raw JSON bytes are not that digest. Changing text, order or behavior changes identity. Increment revision for changed content, retain prior exact definitions for their journeys. A duplicate ID/revision with different content is a conflict, not an update.

See [Lost Coin](../examples/adventures/lost-coin.json) for a complete example. Validate all references, include a structurally reachable ending and manually play conditional paths. Warnings about unreachable scenes or conditional dead ends do not prove playability. Unknown operations, malformed input and unsupported versions fail closed. Preview and explicit installation are implemented in the development build; this contract alone installs nothing.
