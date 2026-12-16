# ES-D01 — Consolidated acceptance checkpoint

Status: conditional; do not close D01 or publish an APK yet.

## Evidence reconciliation
Pinned candidate cfb8bbf91fa40c5d2cbcbab0d8a030629f40ec39, branch feature/es-d01-dice-audio. Hub d37958848dd8c30e99eaff4b1d2aa7333cd3f4da unchanged. Reviewed ES-D00, ES-R15, ES-R05 and ES-R06. Complete recursive candidate tree not truncated; all five legacy root blobs match original 66d377a68a336beeb9bd46f5147fb744373b05a7. Android subtree 44 blobs. No runtime permissions in inspected manifest; OS backup disabled; portable user export intentional. No open PR at observation.

| Gate | Evidence | Status |
|---|---|---|
| Foundation, dice, named counters | Combined durable tools run 49179077192 | CI passed |
| Storage fault regression | 49179551862 | CI passed |
| Cold restart | 49179822991 | CI passed; preference bytes, not switch positions |
| Portable codec | 49180013335 | CI passed |
| Journal recovery and invalid journal | 49181296974 | CI passed |
| Export implementation | 49182237104 | CI passed; external picker not yet proven |
| Import preview | 49197095639 | CI passed; external picker not yet proven |
| Confirmed restore | 49198987708 | Build passed; emulator pending at observation |
| Actual document picker round trip | 49199325348 | Pending at observation |
| D20 two taps | Native default D20 test; physical timing unverified | Partial |
| Accessibility, large font, tablet | Responsive width cap and semantic labels; no full product acceptance | Open |
| Audible, tactile and motion quality | Exact packaged assets verified; emulator disables animation/audio | Open |
| Starter mapping, attribution, signed upgrade, archive | Historical source receipts; no persistent signer or APK distribution | Open |

Minimum configured 51 core + 5 app JVM + 17 native tests; cold restart and packaged audio additional. No claim that current exact candidate passed until latest run resolves. Prior source passes do not establish newest source acceptance. Original demo progress intentionally remains excluded from backup; remove or clearly distinguish before player release.

## D02 preparation (not runtime activation)
First text-only adventure slice uses original authored content, no required external ruleset, no AI provider or network. Candidate Breakfast War premise remains proposed rather than owner-approved. Build immutable revisioned definitions and independent run state; stable scene/choice/item IDs; typed allowlisted effects; bounded conditions and graph validation; action revision/idempotency; commit outcome and state together; save/resume, portable roundtrip. Keep presentation independent of engine. Import schema/repair diagnostics and external generation experiment follow core playable slice. Do not add campaign data to existing v1 tools-only backup silently; version and preserve existing tool transfers. Evaluate one atomic run snapshot before adding database dependency. D02 runtime activation follows D01 integrated gate or explicit scope decision. Physical acceptance remains separate and no distribution authorized.
