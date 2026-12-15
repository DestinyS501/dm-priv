# DM 0.30.0 — Minecraft 26.2 & 26.3

## New
- Added island-specific command keybinds. Select one or more islands per binding and reuse keys on different islands. Existing bindings stay on Any island.
- Added a one-time 70% RNG-meter meme alert for selected Slayer and Dungeon items: surprised-cat image, title above the face without a backing strip, and boom sound.
- Added image/sound controls, volume, duration, preview and saved per-profile progress. Duplicate updates and reopened menus do not repeat alerts.
- Includes recent Eman improvements: quick action prompts and confirmed Rag activation alerts visible over loadout menus.
- Cleaned the settings documentation, README and release files.

## Setup
- Island bindings: `/dm → Tools → Command keybinds → Add/Edit → Islands`.
- RNG alert: `/dm → Tools → RNG 70% meme alert → Options`.

## Downloads
- `dm-0.30.0+26.2.jar` — Minecraft 26.2, Fabric Loader 0.19.5+.
- `dm-0.30.0+26.3.jar` — Minecraft 26.3, Fabric Loader 0.20.1+.

Both need Java 25+. Fabric API, Fabric Language Kotlin and Parallax are bundled. Install only the jar for your Minecraft version, replace the old DM jar and restart. Existing settings stay intact; DM-Sky remains separate. Personal configs and Spotify credentials are excluded.

## Notes
The RNG alert accepts 69.9–70.1% and small observed crossings up to 70.5%. A never-observed Dungeon meter needs one initial menu sync; it then tracks automatically. Locally accumulated totals are estimates between live menu readings.

Both builds passed 7,571 behavior checks and local Minecraft checks. Live Hypixel behavior and FPS have not been measured. Corresponding source and license notices are bundled.
