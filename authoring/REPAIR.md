# Repair prompt

Given the original adventure JSON and Satchel diagnostic code/path, return one complete corrected v1 JSON object. Preserve the user's premise, intended choices and existing IDs wherever possible. Do not add unsupported mechanics. Do not claim validation success without actual execution. If repairing a previously installed definition with changed content, increment revision; if never installed, retain its intended revision. Do not alter personal journey records.

Typical diagnostics:
- E_JSON / E_JSON_DUPLICATE / E_JSON_INTEGER / E_JSON_UNICODE / E_IMPORT_UTF8: fix syntax, duplicate keys, integer tokens, Unicode or file encoding.
- E_IMPORT_FIELD / E_IMPORT_REQUIRED / E_IMPORT_TYPE / E_IMPORT_OPERATION: remove unsupported fields, supply required fields and arrays, correct types and use only documented operations.
- E_IMPORT_SIZE / E_JSON_LIMIT / E_IMPORT_LIMIT / E_LIMIT: reduce content within contract bounds; never silently truncate a scene or leave dangling references.
- E_ID / E_DUPLICATE / E_REF: repair identifiers, uniqueness and every reference consistently.
- E_FORMAT / E_REVISION / E_TEXT / E_QUANTITY: correct the corresponding field within documented bounds.
- E_ENDING_CHOICES / E_NO_CHOICES / E_NO_REACHABLE_END: repair terminal rules and graph connectivity.
- W_UNREACHABLE / W_CONDITIONAL_DEAD_END: inspect intended paths; add meaningful alternatives or remove accidental unreachable content. Warnings are not errors but can indicate design problems.
- Conflicting installed revision: use a new revision for changed content; don't delete or overwrite older journeys.
- Registry unavailable/full: this is a storage state, not a JSON repair; preserve existing files and use app recovery guidance.

Retest after every repair. For conditional paths, trace inventory and flags before each action. Return only JSON.
