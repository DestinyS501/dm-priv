# Changelog

## 0.37.2+26.3 — Slayer tracker areas

- Fixed: the Revenant, Tarantula, Sven, Inferno and Riftstalker profit trackers now show (and count drops) anywhere on their slayer's island: the Hub (Graveyard still follows its setting), Spider's Den plus the Burning Desert, the Park plus the Hub Ruins, Crimson Isle, and the Rift. The old area lists used names that aren't on the scoreboard. When the island isn't known, the scoreboard area is used as a fallback. Voidgloom is unchanged.
- New General → **Scrollable tooltips** module (`/dm scrolltooltips gui`), replacing the old "Scroll long tooltips" option: in inventories and menus the wheel scrolls item tooltips taller than the screen, stopping at their top and bottom (Shift held or not), and Ctrl/⌘ + wheel zooms while keeping them on screen. Tooltips that fit never move, and the wheel goes to the menu whenever the tooltip has nothing left to scroll; Tooltip scale, Scroll speed and Scale speed settings; resets on a new tooltip. Idea from NoammAddons (CC0), own implementation. Works with Athen's custom tooltips too. Pauses itself while NoammAddons' Scrollable Tooltips or Athen's Scrollable Tooltip is on, so they never fight over the wheel. Settings in `config/dm-tooltip-scroll.json`.
- Fixed: Chat highlights now match your name in any case (Match case applies to keywords only), so party mentions like "yourname" or "YOURNAME" highlight.
- New Chat → **Right-click copy** (`/dm chatcopy gui`, on by default): with chat open, right-click a message to copy it as plain text; wrapped messages copy whole, without DM's repeat counter.
- Library cards no longer show a hover box repeating their title and description.

## 0.37.1 — No cursor reset (26.3)

- New General → No cursor reset (`/dm nocursorreset gui`), on by default: when a menu opens within 150 ms (adjustable 0–1000 ms) of the previous one closing, the cursor stays where it was instead of jumping to the centre. Optionally limited to container menus (default). Settings in `config/dm-cursor.json`.
- Independent implementation of the idea behind Odin's No Cursor Reset (BSD-3-Clause, credited in THIRD-PARTY-NOTICES). One `MouseHandler` mixin: remembers the position as the mouse is captured and restores it after release; no tick hook.

## 0.37.0 — Library reorganised, /dm <name> gui (26.3)

- Eight sections: Slayer, Mining (now including Hollows), Fishing, Economy, Combat, Chat, Spotify and General (Tools is split up). 31 cards instead of 52.
- Combined cards for closely related features: Boss spawn, Boss highlights, Voidgloom, Progress and RNG, Corpses, Mining reminders, Hollows landmarks, Item and storage value, Ability timers, Groups and compacting, GIFs and emoji, Spotify account. A combined card opens a small page with each feature's switch and a link to its menu.
- Dark End moved to Slayer.
- Command-only: Trevor rarity title (`/dm trevortitle gui`), Copy coordinates (`/dm coords` copies, `/dm coords gui`), Personal reminders (`/dm reminders gui`) and Edit all HUDs (`/dm gui`, `/dm huds`, plus a HUDs button in the library header).
- `/dm <name> gui` opens one feature's menu on its own (no library tabs; Escape closes it). Every feature and combined card has a name; tab completion lists them.

## 0.36.1 — Flip competition, recipe cache, command-only slayer menus (26.3)

- Craft flips show weekly sales and a Low/Medium/High competition rating from the sell-offer side (number of offers, offers within 0.1% of the best price, and days of stock already listed). Optional "Hide crowded flips".
- Craft flip recipes are kept in one index (`dm-skydata/flip-recipes.json`) and load in a single step on later starts; week-old entries refresh quietly in the background, failed fetches retry daily instead of every session.
- The forge toggle now recomputes the list straight away.
- `/dm slayer profit` and `/dm slayer luck` are command-only menus: no library cards or cross-links, no category tabs, and Back/Escape close them. New switches: "Record slayer sessions" and "Drop luck in tracker hovers" (Slayer profit tracker settings; each menu also has its own).
- Fixed the profit/hour graph drawing one session as a full-width block under the "top" label.

## 0.36.0 — Compact DM window (26.3)

- `/dm`, every feature settings page, Slayer profit, Drop luck and Craft flips now open in a centred window (about 78% x 80% of the screen, at most 760x460 GUI pixels) over a lightly dimmed game, instead of covering the whole screen. Small GUIs (high GUI scale or a small game window) use nearly the whole screen.
- Vanilla's menu background is skipped for these pages; a single translucent fill dims the game (no blur).
- Library cards keep a partly visible next row when there is more to scroll, without shrinking below the size that shows a description line.
- HUD placement editors (Move and resize, Song display, `/dm gui`) still use the whole game area.
- New layout checks cover 10 game window sizes at GUI scales 1-6: window on screen, centred and capped; tabs, cards, workspace and sidebar inside it and never overlapping.

## 0.35.2 — Drop luck fixes (26.3)

- Match wiki drop names that differ from item names: runes ("Endersnake Rune" → ENDERSNAKE_RUNE;1), dyes and pet skins (Void Conqueror Enderman Skin), so they appear in Drop luck and tracker hovers.
- Drops the slayer tracker never records are left out, and a drop expected 5+ times but never recorded is marked "not recorded" and kept out of the overall luck (runes often go straight to a sack).

## 0.35.1 — Drop luck menu (26.3)

- Drop luck has its own menu: `/dm slayer luck` (also "Drop luck" in the Slayer section). A tab per slayer and a tier picker; every rare drop rarest first with its base chance, your odds with magic find ("1 in N"), price, drops against expected and luck. Overall luck and coin-weighted luck at the top. Magic find settings in the side panel.
- Slayer profit (`/dm slayer profit`) is now profit, sessions and kill times only, with a link to Drop luck.

## 0.35.0 — Slayer stats, luck, sessions, flips and storage value (26.3)

- Revamped Slayer HUD: boss and tier with this launch's kill count, slayer XP (with the last gain), kill time (spawn → kill, from the sidebar's "Slay the boss!"), average and best kill, average quest time, bosses per hour, XP per hour, and the RNG meter target with progress and ETA. Same position, editor and toggle as before.
- Drop luck: hovering a rare slayer drop in the tracker shows your drops against the expected count, using the wiki's base drop chance per tier × (1 + magic find/100). Magic find is read from the tab list's Stats widget, or set by hand.
- `/dm slayer profit` (also "Slayer profit history" in the DM menu): a section per slayer with all-time totals per tier, kill times, a profit/hour graph of recent sessions, the session list and a rare-drop luck table. Sessions are saved from now on (config/dm-slayer-sessions.json); one session per sitting at a boss tier, ending after 10 minutes without a kill.
- Craft flips: bazaar items worth more than their bazaar ingredients (instant buy in, sell offer out, minus tax), filtered by weekly sales. Listed beside the bazaar menu (hover for the recipe, click to search it) and on the new Craft flips page. Recipes load slowly in the background the first time and are cached for a week.
- Storage value: total value and top items beside chests, backpacks, ender chest and vault. Settings on the Item value page.

## 0.34.4 — Price each on hover (26.3)

- Hovering an item in a profit tracker shows its price each in small text when you have more than one, e.g. "Judgement Core x11 1.1B (100M each)".
- Profit trackers hide while Tab (player list) is held, so they don't cover the list.

## 0.34.3 — Right-click to copy (26.3)

- Profit trackers hide while you hover an item that has a value, so the tooltip and breakdown panel aren't covered; they return when you move off it.
- Plain bazaar items (raw materials like Toxic Arrow Poison, books) show only the buy / sell / spread / npc line: no Shift breakdown, craft cost or side panel.
- Tracker lines are copied with right-click; left-click on an item hides or shows it, as before 0.34.2.

## 0.34.2 — Copy one tracker line (26.3)

- Add `/dm gui` (also "Edit all HUDs" in the DM menu): every DM HUD on one screen, including the profit trackers and the item value panel. Drag to move, scroll to resize, R resets, X / Y centres the one under the mouse; disabled HUDs are marked "(off)".
- Item value gets its own page from its DM card (it used to open Profit tracker settings): tooltip options plus Move & resize for the breakdown panel. Dragging pins the panel in place; "Beside the inventory" or Reset returns it to following the inventory.
- Items with no current bazaar order or BIN listing now use their most recent sale price (Coflnet sale history, looked up in the background and cached for 3 hours). Tooltips mark these "(sold 3h ago)".
- Clicking a tracker line now copies only that line: items as "Judgement Core x11 1B", other lines as shown ("Total Profit: +1.52M"). The copy-everything button is gone; right-click an item to hide or show it. The chat confirmation shows what was copied.

## 0.34.1 — Interactive trackers and value panel (26.3)

- With an inventory or chat open, each profit tracker becomes interactive: hover an item for its session and all-time amounts, drops, price each and share of value; hover the profit lines for session versus all-time profit, profit per hour, uptime and counters. Session / All-time / Copy buttons switch the view and copy a plain-text summary; click an item to hide or show it, right-click to copy its line. Hidden items stay listed (struck through) in this view so they can be shown again.
- Add a breakdown panel beside inventories for the hovered item: DM value, bazaar buy/sell/spread, NPC price, every upgrade with the total it adds up to, and every craft material with materials + upgrades = craft total. Placed on the side clear of a tracker HUD, scaled down to fit. Toggle in Profit tracker settings.
- SkyHanni removed from slayyyy (jar kept in `dm-backups/skyhanni-removed-*`, `config/skyhanni` untouched).

## 0.34.0 — Profit trackers, item value and big-drop alerts (26.3)

- Add Slayer, Fishing, Mineshaft Corpse and Fossil Excavator profit trackers (Slayer, Fishing and Mining sections), reimplemented from SkyHanni's public behaviour without its code. Same public price sources: Hypixel bazaar, Elite lowest BIN, Hypixel item list, SkyHanni-REPO slayer/fishing drop lists and NEU reforge stones. Data is fetched on one low-priority background thread and cached in `config/dm-skydata/`.
- Each tracker keeps all-time and session totals, active uptime with an AFK timeout, profit per hour, hidden items and a movable HUD. HUD text is rebuilt only when data or prices change (uptime once a second); totals are saved to `dm-profit-trackers.json`.
- One shared item-gain feed ([Sacks] hover details plus an inventory diff that ignores menus, sack withdrawals and re-picked drops).
- Read-only import of SkyHanni's tracker history from `config/skyhanni/config.json` (Tools → Profit tracker settings). SkyHanni's file is never written; importing replaces DM's all-time totals and can be repeated.
- Big-drop alerts at 5M+ by default: "+Tracker Drop" chat line, title, totem-of-undying animation with the item (off by default while NoPo and SkyHanni are both installed) and the custom rare-drop sound (played by DM only when SkyHanni is absent). Preview button included. Corpse loot never alerts, as in SkyHanni.
- Add DM's item value strip on SkyBlock tooltips: "◆ DM value │ craft │ npc", with buy, sell and spread for bazaar items (enchanted books included; mixed books add up each enchant). Shift expands a tree of base price, upgrades (recombobulator, potato books, enchantments, reforge stone, gemstones and unlocks, stars and master stars, drill parts, scrolls, dyes, skins, runes, pet items) and craft materials. Craft-up cost uses the NEU repo's crafting and Forge recipes, fetched on first hover, cached for a week and priced live, up to three ingredient levels deep.
- Long tooltips taller than the screen scroll with the mouse wheel (`TooltipScrollMixin` on the tooltip position); other tooltips keep vanilla behaviour.
- Headless checks cover parsing, prices, the engine, the import shape and item value. Live Hypixel behaviour, matching SkyHanni's numbers in game and FPS still need an in-game check.

## 0.33.2 — Slayer scan performance (26.3)

- Resolve the Athen/Ionic attached-name lookup once instead of searching for the classes on every slayer scan (every 2 ticks per tracked target). A spark profile showed this failed class lookup was most of DM's Slayer tick cost.
- Precompile the boss timer label pattern used by the nearby-label fallback.
- No behaviour change: the attached-name classes moved in current Athen/Ionic, so DM keeps using the existing nearby-label fallback, now without the repeated failed lookups.

## 0.33.1 — Custom mob damage flash (26.3)

- Add Tools → Mob damage flash with a toggle, colour picker, hot-pink preset and smooth 0–100% strength control. New installations default to off.
- Reuse an unused row of Minecraft's existing overlay texture, changing only the normal hurt/death flash coordinates for mobs. Preserve players, armour stands, white overlays, timing, texture packs and existing geometry; no extra scans, tick hooks or rendering passes.
- Refresh the small texture only on creation or appearance edits and release its reference on close. Keep settings in `dm-hurt-flash.json`.
- Validate scope isolation, blend direction, settings and actual Minecraft hook targets. Native appearance, custom renderers and FPS still need an in-game check.

## 0.33.0 — Continuous Feature Library scrolling (26.3)

- Replace whole-row jumps with pixel scrolling and a short time-based ease. Preserve fractional trackpad input and show partially visible rows at both viewport edges.
- Move cached cards, switches and wrapped text rather than rebuilding them for every scroll frame. Cull offscreen rendering, clip all card/switch drawing and mouse hitboxes to the content area, and keep the heading/footer fixed.
- Make the cyan scrollbar draggable and clickable. Keyboard focus reveals the selected card or switch; scrolling clears old card focus so hidden controls cannot accidentally activate. Back returns to the position where a feature was opened.
- Preserve existing settings, HUD locations, timer defaults and all gameplay features. Existing scroll hints remain.
- Validate partial-row geometry, clipped hitboxes, complete feature reachability, fractional scrolling, limits and focus visibility. Build/package checks pass; native appearance and FPS still need an in-game check.

## 0.32.9 — Clearer scrolling cues (26.3)

- Add a persistent cyan Scroll for more hint and a brighter four-pixel scrollbar/track when settings overflow. Reserve space below the controls so the hint cannot cover rows or Spotify Apply/Revert buttons. Change the hint to Scroll back at the end; hide it when everything fits.
- Add the same clear scrollbar and directional footer to overflowing Feature Library categories, with visible row position on wider screens.
- Enable the existing corrected 8.2s laser timer in slayyyy as requested. Keep all other timer settings and HUD positions. No additional gameplay work or effects are introduced.
- Validate scroll reachability, resizing, small viewports and existing package checks. Native menu rendering still needs an in-game check.

## 0.32.8 — Correct Voidgloom laser timer duration (26.3)

- Correct the full mounted-phase default from 6.5s to 8.2s, matching the installed SkyHanni 9.9.0 reference. The old value omitted part of the phase and reached zero around 1.7 server seconds early, longer in real time at reduced TPS.
- Migrate the untouched legacy 6.5s value once; preserve custom durations, enabled state, placement, scale and colour. Later intentional 6.5s adjustments remain valid.
- Retain the server-time clock, fresh mount-age compensation and observed dismount as the authoritative end. Add regression checks for the full duration, later phases and 10/15/20 TPS.
- No change to laser colour/thickness, Spotify karaoke, loadout titles or other features. The correction still needs a live Hypixel timing check.

## 0.32.7 — Karaoke lyric highlighting (26.3)

- Highlight sung words in the selected Spotify accent colour over a stable, neutral lyric line. Stop fading/sliding the entire line while karaoke is enabled; retain that appearance when karaoke is off.
- Prefer real Lyricsfile word timestamps, with enhanced LRC support. Honour explicit word/line ends and gaps, preserve whitespace and Unicode, and follow seeks using the existing playback clock.
- Add Karaoke highlighting and Estimate missing word timing controls in Song display → Style → Lyrics. Line-only songs may use an approximate sweep marked `~`; disable estimation to keep those words neutral. Existing lyrics settings, offset, font, colours, size and position are retained.
- Bundle a bounded, safe YAML parser and its license in both standard and portable jars. Preserve Loom-added nested dependencies when generating portable metadata. No extra network calls per word, audio capture or Spotify polling.
- Headless timing/migration checks, package checks and a public word-timed record integration check cover this update. Native appearance, connected Spotify playback and FPS still require an in-game check.

## 0.32.6 — Animated Spotify lyric line (26.3)

- Add one current timed lyric line below Classic, Compact and Detailed Spotify displays, with a short fade/slide and the HUD's selected font and accent colour. Keep the original song/artwork width and position, and snap lyric sizing to physical pixels.
- Add Synced lyrics, animation and ±3s timing-offset controls in Song display → Style. Preserve the Apply/Revert workflow. Lyrics are optional for existing configurations and enabled in the two local target instances.
- Use public LRCLIB metadata lookups on a separate bounded worker, with a 32-recording cache, response limits, timeouts and rate-limit backoff. Never send Spotify credentials. Retain existing Spotify polling and party-response handling.
- Hide the line during timestamped breaks or when matching timed lyrics are unavailable. Interpolate the reported Spotify position; a manual seek/skip is observed at the next existing poll, normally within about 5s. Timing quality depends on the recording's lyric timestamps.
- Build, 21,974 headless behavior checks and both packaging checks pass. Public-provider example lookup succeeded. Native rendering, connected Spotify playback and FPS have not been measured in Minecraft.

## 0.32.5 — Voidgloom laser countdown and thickness (26.3)

- Add a small text-only, movable/resizable laser countdown under Slayer. Observe the personal T4 boss's mount lifecycle through the shared tracker, use bounded server time for lag handling, and clear on phase exit, encounter reset, death or disconnect.
- The default 6.5s is an adjustable estimate from the user's clip. Keep an ending label if the observed phase outlasts the estimate; show active instead of inventing timing when enabled midway through an old phase. No skip instructions are restored.
- Add a 1–4× laser-thickness slider, default 2×. Scale only the vanilla beam's two radii before its deferred geometry is captured. Preserve beam direction, length, UV, lighting, timing, culling path and geometry count; scope colour/width to the verified own-boss beams.
- Validate phase lifecycle, later phases, lag, render-scope restoration and the actual Minecraft beam radius constants. Build, 21,921 behavior checks and packaging checks passed; native appearance and live Hypixel timing remain untested.

## 0.32.4 — Loadout name only (26.3)

- Remove the LOADOUT CHANGED heading and its toggle. Show only the equipped loadout name, retaining its existing baseline, font, colour, size and duration.

## 0.32.3 — Loadout change title (26.3)

- Remove the double-skip helper, phase schedules, Rag confirmation banner/chime and their settings page.
- Add an event-driven title showing the actual loadout name from Hypixel's confirmed `You equipped NAME!` message. It appears over menus and supports move/resize, selected title font, colour and duration settings under Tools.
- Preserve the separate katana ability and Voidgloom laser colour features by extracting their shared personal-boss identity and server clock. The Ragnarok cooldown HUD remains separate.

## 0.32.2 — Video-based Eman action timing (26.3)

- Add an adjustable timing preset based on the December 15 reference clip: first laser → Rag; +4.2s → FT; +4.9s → Duplex; +6.05s → Crimson + Gdrag, with a 6.5s estimated laser duration and a Thermo + Tiger preparation cue at +3.2s.
- Keep brief red titles, menu visibility, server-clock lag handling and the observed exit/shield checks. Rag confirmation remains independent of the action sequence.
- Migrate unchanged legacy timing defaults; preserve custom schedules, toggles and HUD appearance. Add an Apply video timing button and expose the shorter timing range.
- Add regression coverage for the reference timeline, delayed server updates, Rag independence and settings migration. The preset is approximate; new live Hypixel timings have not been tested.

## 0.32.1 — SkyHanni startup fix

- Replace literal Kotlin method selectors with valid regex selectors for the optional rare-drop sound hook. Validate injector selectors with Mixin's parser during the build.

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
