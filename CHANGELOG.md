# Changelog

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
