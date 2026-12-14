# DM 0.30.0 · Minecraft 26.3

## New
- Island-specific command bindings: choose one or more islands per binding. Reuse a key on disjoint islands; existing bindings remain Any island. Find it under `/dm` → Tools → Command keybinds → Add/Edit → Islands.
- Selected Slayer/Dungeon RNG meters get a one-time 70% meme alert: existing surprised-cat image, title centred above the face without a backing strip, and an original boom sound.
- Separate image/sound controls, volume, duration and preview under `/dm` → Tools or Slayer → RNG 70% meme alert.
- Saved progress and per-profile/item alert latches; reset/reopen/duplicate protection. Slayer tracking works behind chat filters and with a saved selection. Known Dungeon totals update once per completed S/S+ run.
- Includes recent Eman improvements: short action prompts and server-confirmed Rag activation with a menu-visible banner, edge pulse and chime.
- Cleaned README, changelog and build/publishing files.

## Install
For Minecraft 26.3 / Fabric Loader 0.20.1+ / Java 25+. Replace your old DM jar with `dm-0.30.0+26.3.jar` and restart. Fabric API, Fabric Language Kotlin and Parallax are bundled. Use one DM jar. Existing settings stay intact; DM-Sky remains separate. No personal configs or Spotify credentials are shipped.

## Limits and validation
Triggers at 69.9–70.1% or a small observed crossing up to 70.5%; not a catch-up alarm for meters already well past 70%. A never-observed Dungeon meter needs one initial RNG-menu sync; totals then update automatically and are marked as estimates between live readings.

7,571 behavior checks and 29 isolated Minecraft client checks passed. Live Hypixel timing, independent audio hardware playback and FPS have not been measured. Corresponding source and license notices are bundled in the jar; personal configs and local test artifacts are excluded from Git.
