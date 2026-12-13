# Start Survival pilot: production-parity correction

## Two-line first-use copy

- `[ ᴇɴᴛʜᴜsɪᴀ ] Welcome to the network.`
- `Use Start Survival to join the SMP.`

The small-caps badge follows the selector's existing lowercase-s convention without using a custom glyph or font. Warm amber, gray brackets and off-white instructions distinguish this from the lavender selector. The action retains its ordinary spelling. Only the optional welcome defaults and omitted-list fallback change; tests exercise the real TextUtil serializer and require both sources to agree. An explicit list remains authoritative, including an empty one. The original title, generic chat, direct item, selector, joinslot, delay and eligibility controls stay unchanged.

## Follow-up: preserve the existing selector and make first-use guidance visible

The reconciled 210bd70 baseline retained the real Hub selector, but its new welcome arrived before the normal join burst. An isolated ordinary Java 26.3 protocol session with the saved selector/menu fields and a sanitized join-action sequence observed all three pilot messages **before** nine other chat packets. Shortening a message alone cannot prevent the following packets from scrolling it off the screen.

Only the optional first-time chat now waits 90 server ticks (about 4.5 seconds at 20 TPS). This is tuned to the current generic greeting at tick 3 and the 20/40/20-tick title, not a universal title detector. Slot choice, selector, generic actions and both routes remain immediate. No new command or permission. The scheduler cancels on use of the new entry, quit, world change and module unload. At delivery it rechecks session, world, online status, first-join status, build permission state, item ownership, live entry settings and nonblank welcome copy. A canceled tip is not replayed.

The approved selector fixture is an amethyst shard in the first slot with the existing small-cap gradient, lore, menu action and marker; no model override was declared. Its 27-slot Java menu has 26 gray fillers and a center Totem leading to SMP. The default hotbar selection is already human slot 5. Bow and hider stay in slots 7 and 9, respectively. Do not replace deployed settings or menus with test defaults. Both pilot switches remain off by default.

Before release, check exact merged source, installed and staged JARs, effective slot reservations (including other plugins), title timing, live pack, native Java and Bedrock behavior. On any mismatch leave the pilot off. No production mutation, activation, parent update or upstream merge is implied by this local work.

## Baseline verification (210bd70)

This is a local fork candidate, not a deployment artifact. Production, parent repositories, Tags, and Teleport were not changed.

The November handoff was pinned to `340181b043d992e9df1c5bafd6720322389d352c`. Its build did not retain Hub's deployed container and item-wear protection, self build-mode permission handling, or mixed legacy/MiniMessage rendering. Those paths were recovered from the local Hub maintenance source and checked against the archived production JAR after confirming that its SHA-256 still matched the installed file.

The reconciled build matches the installed build's existing classes byte-for-byte except for the intentional Start Survival registration in `HotbarManager`. Two Start Survival classes are new. No JAR entries were removed. Parsed configuration defaults are unchanged except for the new disabled Start Survival block. The separately developed PvP sword implementation is not part of this pilot.

Validation: Gradle 8.13 with JDK 23; 13 local unit tests. The isolated Java protocol fixture runs matching Leaf builds via loopback Velocity, with an ordinary synthetic player, an empty whitelist except for that fixture identity, no production data, and temporary test settings. Native Java and Bedrock visuals/input still require player acceptance. The exact rollout must be reviewed and rebuilt from the fork's merged release branch; recheck installed/staged artifact and configuration parity before any rollout.

Read-only configuration check: saved Hub selector slot 0, sword slot 2, hider slot 8; Start Survival slot 4 (fifth hotbar position) is free in the saved config. Proxy has the case-sensitive `SMP` target and starts with `HUB`. Both Start Survival and its welcome remain disabled by default. The copy and activation choice still need owner approval. Keep the existing selector and generic join text/title in any future release.
