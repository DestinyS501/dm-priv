# DM

A Hypixel SkyBlock client mod with one settings menu: **`/dm`**.

**DM 0.32.0** has matching builds for Minecraft **26.2** and **26.3**. Both require **Java 25+**.

| Minecraft | Minimum Fabric Loader | Release file |
| --- | --- | --- |
| 26.2 | 0.19.5 | `dm-0.32.0+26.2.jar` |
| 26.3 | 0.20.1 | `dm-0.32.0+26.3.jar` |

## Install

1. Download the jar matching your Minecraft version from [Releases](https://github.com/DestinyS501/dm-priv/releases).
2. Close Minecraft, remove the old DM jar from `mods`, and add the new jar.
3. Restart and open `/dm`.

Release jars bundle Fabric API, Fabric Language Kotlin and Parallax. Install only one DM jar. Existing settings and Spotify credentials stay in your instance; they are never included in a release. **DM-Sky stays separate**, with `/dmsky`. `/currentsong` remains available.

If you use NoammAddons, **1.3.7 for your Minecraft version is recommended**. Noamm 1.3.5 has a known incompatibility with DM's title-font hook.

## Feature Library

Click anywhere on a card to open its settings. The on/off switch works independently. Search finds features across sections.

Scrollable categories and settings panels show a bright cyan scrollbar and **Scroll for more ↓**. At the bottom, the hint changes to **Scroll back ↑**. The hint stays clear of settings and fixed Apply/Revert buttons.

The local 26.3 Feature Library scrolls continuously, showing partial cards at the top and bottom. Use the wheel/trackpad or drag the cyan scrollbar. Card switches stay independent; clipped portions cannot receive clicks.

| Section | Features |
| --- | --- |
| Slayer | Boss/cocoon titles, spawn markers, progress HUD, highlights, T5 Sven, Voidgloom laser colour/thickness and countdown, held-katana controls, RNG goals, 70% meter alert and rare-drop audio. |
| Mining | Corpse labels, Trevor rarity title, Will-o'-wisp and Rogue Sword reminders, Dark End controls. |
| Hollows | Structure detection, landmark visibility, label choices and survey records. |
| Fishing | Fishing helper and rare sea-creature effects. |
| Spotify | Song display, fonts, gradients, background, optional synced lyric line, party sharing and account controls. |
| Chat | Channel groups, compacting, highlights, emoji and GIF tools. |
| Tools | Mob damage-flash colour/strength, loadout-change title, inventory HUD/image, Ragnarok cooldown, Fire Veil display, player scaling, island command keybinds, reminders, coordinates and M7 arrow summaries. |

The duplicate **HUDs** and **Other mods** sections are removed. Each HUD stays with its feature. There are no UI stars or favourites. The optional Dark End palette needs its separate resource overlay.

**Mob damage flash** is under Tools. Toggle it, choose a colour and adjust strength from 0–100%. It changes the normal hurt/death flash for mobs; players and armour stands retain their normal overlay. Turning it off restores vanilla red. The feature is off by default for new installations.

## Move a HUD

Open its feature and choose **Move & resize**. Drag the HUD on the full-screen grid, scroll to resize, and use **Centre X / Centre Y** to align it. **Done** returns to the feature settings. Spotify keeps its **Apply/Revert** workflow. Existing positions and appearance settings are retained.

## Song requests and custom drop sounds

Anyone in Hypixel party chat can type `!cl`. Each DM user with Spotify linked and **Party song sharing** enabled replies with their own song. The outgoing queue and request cooldown remain active. `/currentsong` shows the song locally.

In the local 26.3 build, **Spotify → Song display → Style → Lyrics** adds one lyric line below the song, with karaoke highlighting. Choose **Apply** to save. Matching timed lyrics come from [LRCLIB](https://lrclib.net/docs); songs without them keep the normal display. Adjust **Lyric timing offset** if needed. The existing Spotify poll observes manual skips/seeks, normally within about 5 seconds; word timings are used when available. **Karaoke highlighting** keeps upcoming words neutral and fills sung words with the HUD accent. **Estimate missing word timing** adds an approximate sweep to line-only songs, marked `~`; turn it off to keep those words neutral. There is no audio recognition.

For custom audio, open `/dm` → **Slayer** → **Rare drop sounds**. Drop an audio file onto the page or import its path, choose it, and preview. WAV, OGG and AIFF work across systems; MP3/M4A import is available on macOS. Imports keep up to five seconds from a source smaller than 20 MB. Files stay local and are not bundled in exported jars.

Rare-drop playback follows SkyHanni's **tracker rare-drop titles** and minimum-value setting. It preserves NoPo's animation. Hook signatures were checked against SkyHanni 9.5.0 for 26.2 and 9.8.0 for 26.3; other versions may need an updated hook.

## RNG 70% alert

The existing cat, title and boom trigger once for a selected Slayer or Dungeon meter at **69.9–70.1%**, or a small observed crossing up to 70.5%. Duplicate updates and reopened menus do not repeat it. A genuine reset re-arms it.

Slayer progress is read before chat filters. A Dungeon meter needs **one initial RNG-menu sync** before DM can accumulate completed-run progress. Locally accumulated values are estimates until corrected by a fresh menu reading. DM does not open menus automatically.

## Build and validation

The main source targets 26.3. See [26.2 build instructions](compat/README.md) for the matching port. With a Java 25 JDK:

```sh
./gradlew build checkFriendJar
```

The normal jar is in `build/libs`. The `friendJar` task creates the self-contained export, which is renamed to the ordinary release filename above. Exact dependency jars are in `libs/`; private settings, imported media and build outputs are ignored by Git.

Both builds passed **23,759 headless behavior assertions**, mixin packaging and portable-dependency checks. These include small-window layouts, whole-card/toggle routing, search, scrolling, HUD centering and the earlier feature regressions. **This release's native UI, live Hypixel behavior and FPS have not been tested.**

The library caches visible-card layout, wrapped text and small icon textures. It uses simple fills, with no blur pass or additional gameplay scans. This is not an FPS measurement.

## Sources and notices

Each release jar includes corresponding DM/Sven source and third-party license notices under `META-INF/`. RNG image attribution and goal-data sources are in [DM-RNG-Assets.txt](src/main/resources/META-INF/DM-RNG-Assets.txt). Custom user audio and personal configs are excluded.

The [third-party inventory](THIRD-PARTY-NOTICES.md) distinguishes adapted code/data, bundled libraries and optional integrations. **The current bundle is not fully cleared for redistribution:** DM's own source/relink terms and permissions for the Apple font, cat photograph and 33 custom emoji images remain unresolved. See the [license audit](LICENSE-AUDIT.md) before preparing another release. Notice/source packaging checks do not constitute permission clearance.
