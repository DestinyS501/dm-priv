# DM

A client mod for Hypixel SkyBlock, with one settings menu: **`/dm`**.

Current release: **0.30.0**, with separate builds for **Minecraft 26.2 and 26.3**. Both require **Java 25+**.

| Minecraft | Minimum Fabric Loader | Release file |
| --- | --- | --- |
|26.2|0.19.5|`dm-0.30.0+26.2.jar`|
|26.3|0.20.1|`dm-0.30.0+26.3.jar`|

## Install

1. Download the jar matching your Minecraft version from the [latest release](https://github.com/DestinyS501/dm-priv/releases/latest).
2. Close Minecraft, remove the previous DM jar from `mods`, and put the new jar there.
3. Restart and open `/dm`.

The release jar bundles Fabric API, Fabric Language Kotlin and Parallax. Install only one DM jar. Existing configuration files are retained; personal settings and Spotify credentials are never included in a release. DM-Sky is a separate mod and keeps its own `/dmsky` command. `/currentsong` remains available.

## Features

| Area | Tools |
| --- | --- |
| Slayer | Progress HUD, boss/cocoon titles, spawn markers, highlights, T5 Sven and Eman double-skip helpers, held-katana ability controls. |
| RNG meters | One-time 70% meme alert for selected Slayer and Dungeon drops, with a fullscreen image, title, boom and saved progress. |
| Fishing | Rare sea-creature effects and fishing helper settings. |
| Mining | Corpse labels, Crystal Hollows landmarks, Will-o'-wisp expiry and Rogue Sword reminders. |
| HUDs | Inventory overlay, Spotify display, Ragnarok Axe cooldown, Fire Veil timer and local player scaling. |
| Chat and tools | Chat groups, compacting, highlights, emoji/GIF tools, command keybinds and reminders. |

Everything is configured in `/dm`. Feature editors contain the relevant size, position, colour and preview controls. Features that use another installed mod explain that dependency in their settings. The optional Dark End palette requires its separate resource overlay.

## Local update 0.31.0 (Minecraft 26.3)

- **Party song requests:** anyone in party chat can type `!cl`. Each DM user with Spotify linked and **Share in party** enabled replies with their own song. The existing cooldown and outgoing-message queue remain active. `/currentsong` stays local.
- **Custom rare-drop sounds:** `/dm` → **Tools** → **Rare drop sounds**. Drop a local audio file onto the page or import its path, choose it, and preview. WAV/OGG/AIFF work across systems; MP3/M4A import is available on macOS. Imports retain up to five seconds. Volume can be independent of Minecraft while respecting system volume/mute. Sound files remain local.
- **Eman action titles:** larger red defaults using the selected BDcraft/resource-pack lettering, also visible over menus. FT, Duplex and Crimson prompts follow the laser clock even when Rag confirmation is missing, late or cancelled. The optional Rag confirmation banner still requires actual server evidence and never controls the action sequence.

Rare-drop playback follows **SkyHanni tracker rare-drop titles** and their minimum-value setting, matching the alert source NoPo uses. NoPo's animation and the RNG 70% cat image are unchanged. The optional hook was checked against SkyHanni 9.8.0 for 26.3; another SkyHanni version may need an updated hook. This update has headless behavior/build checks only; the new UI, sound device and live Hypixel events still need in-game verification.

## New in 0.30.0

**Island-specific command bindings:** `/dm` → **Tools** → **Command keybinds** → Add/Edit → **Islands**. Select one or more islands, return and Save binding. Empty means **Any island**, which preserves old bindings. Reuse a key across different islands; overlapping assignments are rejected. Unknown islands keep restricted bindings inactive. Dwarven Mines includes Base Camp/Glacite Tunnels; Mineshaft, Dungeon Hub and Catacombs are separate. Location reads reuse installed APIs or known sidebar areas; DM sends no location queries.


**RNG 70% meme alert:** `/dm` → **Tools** or **Slayer** → **RNG 70% meme alert** → **Options**.

- Triggers once at **69.9–70.1%**, or on a small progress update crossing 70% (up to 70.5%). A first reading well above the target stays quiet.
- Shows the existing surprised-cat meme with the title centred above its face, without a title backing strip. It also appears over open menus and does not intercept clicks.
- Includes a short original bass-impact sound, separate volume, duration and preview settings. Independent sound follows system volume/mute; a game-sound fallback is available.
- Reads Slayer XP before chat filters. Remembers selections and alerts across restarts, separately for each profile, boss/floor and selected item. Reopening the same meter or switching away/back does not repeat the alert. A genuine reset re-arms it.
- Dungeon totals update automatically from completed S/S+ runs after one known starting reading. **A Dungeon meter never observed by DM needs one initial RNG-menu sync.** DM does not automatically open menus. `~` marks a locally accumulated or rounded value; a fresh menu reading corrects it.

Recent Eman improvements are included: brief action prompts and a **menu-visible Rag confirmation** banner, edge pulse and chime. Rag confirmation uses the server activation cue rather than an estimated cast timer.

See [CHANGELOG.md](CHANGELOG.md) for release details.

## Build

The default source target is Minecraft 26.3. For 26.2, see [compat/README.md](compat/README.md), or extract the matching source bundled in its release jar. Use a Java 25 JDK:

```sh
./gradlew build checkFriendJar
```

The normal jar is in `build/libs`. The `friendJar` task produces the self-contained release jar with the three runtime libraries nested; the public release uses the ordinary `dm-VERSION.jar` name.

The exact library jars used by the build are in `libs/`. `check` runs the behavior harness and mixin/source packaging checks; `checkFriendJar` verifies the portable dependencies and excludes configs/test fixtures. Runtime files, build outputs and private local test artifacts are ignored by Git.

## Validation and sources

Behavior and isolated Minecraft client checks cover meter boundaries, selected-item parsing, duplicate messages, saved latches, profile separation, resets, menu rendering, island filters, old keybind settings and same-key routing. These are **local tests**, not live Hypixel or FPS measurements. Playing elsewhere without the tracker, unknown initial totals or an unobserved reset can require a fresh meter-menu reading.

Third-party notices are in `src/main/resources/META-INF/`. The jar includes corresponding DM source and the adapted Sven source/license notices. The RNG cat image attribution and goal-data source are in [DM-RNG-Assets.txt](src/main/resources/META-INF/DM-RNG-Assets.txt). The new impact sound is original CC0 audio.
