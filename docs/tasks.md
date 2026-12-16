# Start Survival tasks

- [x] HUB-RET-005 SPEC/PROVE: document the website-theme scope and pin the visible copy and colors in renderer tests.
- [x] HUB-RET-005 ENGINE: align the two default welcome lines and that item's default name/lore; keep YAML and missing-section fallbacks in parity. Do not rewrite saved overrides.
- [ ] HUB-RET-005 RELEASE: read back any explicit retained copy first. Applying revised defaults to an existing installation is separately approved configuration work; this PR does not deploy, activate or reload anything.

- [x] HUB-RET-004 PROVE: previous stock copy failed the compact two-line regression (3 actual, 2 expected).
- [x] HUB-RET-004 ENGINE: compact amber badge and gold action; existing join actions and selector untouched. Stock, missing, custom and explicitly empty lists are tested separately. Neither opt-in flag changes.
- [ ] HUB-RET-004 RELEASE: do not overwrite local administrator text or activate on a live network as part of this change. Prior explicit lists remain as written; the new defaults apply only where absent or expressly chosen.

- [x] HUB-RET-003 PROVE: on the reconciled candidate, all three first-use lines preceded the generic burst. The no-immediate-send regression failed before the timing change. Three subsequent negative tests reproduced stale dispatch after route, entry-enable and slot-reservation changes.
- [x] HUB-RET-003 ENGINE/REFINE: the optional first-join message runs once after the greeting, cancels on departure or unload, and checks the actual session, item and current entry settings again. All 30 unit cases passed locally, including the 17 delayed-dispatch negatives. The generic actions and both immediate entry points stay independent.
- [ ] HUB-RET-003 RELEASE: exact merged artifact review, live/staged and configuration recheck, opt-in approval, native Java and Bedrock acceptance required. Local or synthetic evidence is not activation approval.

- [x] HUB-RET-002 SPEC: first-time welcome is opt-in and conditional on the actual usable owned entry; generic join actions/title untouched.
- [x] HUB-RET-002 PROVE: actual join-handler test failed with WantedButNotInvoked for the expected welcome before implementation; four focused tests ran, one failed. Existing wrapper JAR is absent; use installed Gradle8.13/JDK23, as in prior validation.
- [x] HUB-RET-002 ENGINE/ARCH: configurable chat is sent only by first-join handler after item grant; no persistent state, command execution, title override, transfer or reward grant.
- [x] HUB-RET-002 REFINE-local: Gradle8.13/JDK23 clean test shadowJar passed seven tests; strengthened independent guard coverage then test/shadowJar passed again; git diff --check passed. Hosted exact-head checks/source review and fresh Java/Bedrock acceptance remain pending.

- [x] SPEC: fresh isolated branch from canonical BadgersMC/EnthusiaHub master 641891bccf946867dec722acd64cd3afb6177d1c. Existing dirty builder checkout preserved. No local AGENTS, requirements, SPEAR validator/state helper found. Existing SPEAR brownfield skill read.
- [x] PROVE: current source has only generic configurable selector, no dedicated direct survival entry. Read-only production selector hotbar occupies slot 0; proposed direct item uses separate slot 4. Source absence evidence, not historical red tests.
- [x] ENGINE: optional direct entry using existing proxy/hotbar adapter; default disabled, invalid/empty target fail closed.
- [x] ARCH: inventory/slot/build/world boundaries verified locally; production `[PROXY] SMP` target read-only verified. Existing numeric version parser retained. Production-only patches require reconciliation before release.
- [x] REFINE-local: five focused tests and Gradle clean test/shadowJar pass; git diff --check passed. See verification.md.
- [ ] REVIEW: publish PR and inspect exact-head checks/actionable findings; hosted CI and source review still pending.
- [ ] RUNTIME: merged-source release/monorepo ownership, authorized staging/activation and Java/Bedrock fresh-player journey acceptance.
