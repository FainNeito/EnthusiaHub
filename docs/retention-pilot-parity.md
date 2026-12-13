# Start Survival pilot: production-parity correction

This is a local fork candidate, not a deployment artifact. Production, parent repositories, Tags, and Teleport were not changed.

The November handoff was pinned to `340181b043d992e9df1c5bafd6720322389d352c`. Its build did not retain Hub's deployed container and item-wear protection, self build-mode permission handling, or mixed legacy/MiniMessage rendering. Those paths were recovered from the local Hub maintenance source and checked against the archived production JAR after confirming that its SHA-256 still matched the installed file.

The reconciled build matches the installed build's existing classes byte-for-byte except for the intentional Start Survival registration in `HotbarManager`. Two Start Survival classes are new. No JAR entries were removed. Parsed configuration defaults are unchanged except for the new disabled Start Survival block. The separately developed PvP sword implementation is not part of this pilot.

Validation: Gradle 8.13 with JDK 23; 13 local unit tests. The isolated Java protocol fixture runs matching Leaf builds via loopback Velocity, with an ordinary synthetic player, an empty whitelist except for that fixture identity, no production data, and temporary test settings. Native Java and Bedrock visuals/input still require player acceptance. The exact rollout must be reviewed and rebuilt from the fork's merged release branch; recheck installed/staged artifact and configuration parity before any rollout.

Read-only configuration check: saved Hub selector slot 0, sword slot 2, hider slot 8; Start Survival slot 4 (fifth hotbar position) is free in the saved config. Proxy has the case-sensitive `SMP` target and starts with `HUB`. Both Start Survival and its welcome remain disabled by default. The copy and activation choice still need owner approval. Keep the existing selector and generic join text/title in any future release.
