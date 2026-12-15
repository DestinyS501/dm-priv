# Changelog

## 0.32.0 — Feature Library and HUD placement

- Replace the settings list with a native Feature Library: violet/cyan panels, original cached icons, full-card activation, independent toggles, global search and responsive scrolling.
- Remove HUDs and Other mods navigation and duplicated entries. Keep all HUD editors, image options, chat controls and optional Ionic Slayer settings in their feature sections. No stars/favourites.
- Add a prominent Move & resize action, full-screen grid, smooth scroll sizing and centre buttons. Return to the originating feature page; keep Spotify’s Apply/Revert workflow.
- Preserve horizontal/vertical centre locks when dragging along the other axis. Support manual centre snaps for HUDs without a persistent centre setting.
- Fix Spotify’s full-size editor being laid out as a miniature. Guard very small preview areas against an inverted transform.
- Preserve existing settings and use only simple drawing while menus are open. No new gameplay scans or postprocessing.

Validation: build, 23,759 headless behavior assertions (including layout, click routing, search and placement regressions), mixin packaging and portable dependency checks. No Minecraft window or live Hypixel/FPS test has been run for this UI. Matching 26.2/26.3 release builds pass the same checks; local installation remains slayyyy only.

## 0.31.0 — Party song requests, drop audio and Eman titles

- Accept `!cl` from any party member, retaining opt-in sharing, duplicate suppression and the shared reply queue.
- Add local custom audio for SkyHanni tracker rare-drop titles, with drag/drop, path import, preview and independent volume. Follow SkyHanni’s title/value filter and leave NoPo untouched.
- Enlarge Eman action titles with red defaults and selected BDcraft lettering; display them over open menus. Keep action scheduling independent of Rag signals while retaining the separately confirmed banner.
- Preserve the existing RNG 70% image and settings.

Validation: 7,659 headless behavior checks and jar/dependency packaging checks pass. The optional hook signature matches installed SkyHanni 9.8.0. No Minecraft client was launched; new rendering, audio playback and live Hypixel behavior remain unverified. This local update targets 26.3 slayyyy only.

## 0.30.0 — RNG milestones and island keybinds

- Add a multi-island selector to command bindings, matching Athen's empty-selection-means-any approach. Existing bindings stay unrestricted. Allow the same key on disjoint islands, reject overlapping scopes and remain inactive when a restricted island is unknown.

- Add a one-time selected-item70% alert for Slayer and Dungeon meters: existing surprised-cat meme, title above its face without a backing strip, and original bass-impact sound.
- Add independent volume, image/sound toggles, duration, preview and progress status under `/dm` → Tools/Slayer.
- Persist progress and per-item alert latches by profile and floor/boss. Handle small crossings, resets, profile changes, reopened menus and duplicate score tables.
- Track raw Slayer XP even when chat is hidden or the HUD selection cache is empty. Update known Dungeon meters after completed S/S+ runs; mark local/rounded totals as estimates.
- Refresh documentation and release packaging. Preserve all existing feature settings and keep DM-Sky separate.

Known limitation: a never-observed Dungeon meter needs one initial menu sync. Live Hypixel timing and FPS have not been measured.

## 0.29.6 — Rag confirmation over menus

- Add the menu-visible RAG CASTED / SWAP LOADOUT NOW banner, cyan-green edge pulse and separate chime controls.
- Keep loadout menus open and clickable during the notification.

## 0.29.5 — Confirmed Rag activation

- Use the server activation cue rather than estimating the Strength buff from elapsed cast time.
- Reject unrelated, cancelled, duplicate and stale confirmations.

## 0.29.3–0.29.4 — Brief Eman prompts

- Replace countdown displays with quick action titles.
- Remove the pre-Rag Duplex reminder and add a Rag completion prompt, subsequently changed to server-confirmed activation in0.29.5.

## 0.27–0.29 — Earlier improvements

- Recognize the fragged Atomsplit ID; retain BDcraft title lettering with refined bold/spacing.
- Add the optional Dark End palette and Voidgloom laser visibility settings.
- Add damage-tick reminders and boss-distance details to the double-skip helper.
