# Eden's Satchel — external adventure generation kit v1 (draft)

For human authors and any external AI tool. No special provider, API key, subscription, account or live connection is required by Satchel's file format. External tools may have their own terms or costs. This is an authoring kit, not an integrated AI GM.

## Start here
1. Describe a setting, desired tone, audience, play duration, premise and meaningful decisions. Use original or properly licensed content. Do not provide private player records to external services.
2. Supply the [exchange contract](../docs/ADVENTURE_EXCHANGE_V1.md), [structural schema](adventure-v1.schema.json), [generation instructions](GENERATE.md) and [example](../examples/adventures/lost-coin.json) to the author or AI.
3. Save the resulting single JSON document as UTF-8, without Markdown fences.
4. In a compatible Satchel build, open My Adventures / Import adventure, review diagnostics and explicitly install. Native exchange acceptance remains a development gate; this kit is not a release announcement.
5. Play each important path, test conditions, item consumption and endings. A successful structural validation is not a playability or content-quality guarantee.
6. If rejected, use [repair instructions](REPAIR.md). For changed content already installed, use a new positive revision, preserving the previous definition and journeys.

## Scope
v1 supports branching narrative, boolean flags, bounded inventory, conditional choices and atomic typed effects. No automatic dice checks, character-sheet integration, executable scripts, embedded media, maps, live AI, multiplayer or saved-journey transfer in this exchange format. Do not invent fields for future features. The schema is a structural aid only; importer rules prevail, including strict integer tokens, UTF-16 lengths, duplicate keys, graph references, reachability and aggregate limits.

Start with 6–12 scenes and two or three endings for a short adventure; this is design advice, not a format requirement. Make consequences meaningful and provide an available alternative to conditional choices. Avoid infinite resource farming unless deliberately bounded by flags.

## Files
- GENERATE.md: reusable prompt.
- REPAIR.md: diagnostic-driven repair.
- adventure-v1.schema.json: draft JSON Schema 2020-12.
- ../examples/adventures/lost-coin.json: small reference.
- ../examples/adventures/bridge-bell.json: conditional puzzle reference.
