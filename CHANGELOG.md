# Changelog

## 0.33.12 — Mob nametag filter

- Add one Tools switch to hide standard mob name/health labels outside Dungeons while preserving Slayer bosses, minibosses and support labels. Keep Dungeon name filtering independent.
- Use existing location snapshots and bounded name classification; no scans, entity mutation or extra rendering. Default Off outside the requested slayyyy setup.
- Native appearance and cross-mod interactions need an in-game check.

## 0.33.11 — Word replacements

- Add `/dmwords` and a single Chat settings entry for visual word replacement/recolouring, with named colours, a custom colour mixer, animated rainbow, live preview and Apply/Cancel.
- Import local SkyHanni `/shwords` rules without changing its file, duplicating phrases or replacing local edits. Keep Athen nickname preferences untouched.
- Preserve raw item/message/command data, rich text actions and editable inputs. Handle replacement lengths before vanilla wrapping; prevent repeated replacements on continuation lines and keep cached rainbows animated.
- Bound matcher/cache work and save preferences off the render thread. No new dependencies or copied external implementation code.
- Minecraft 26.3 candidate; local headless checks do not establish native rendering, live compatibility or FPS.

## 0.33.10 — Performance and reliability pass

- Validate market/recipe responses before replacing disk caches; retain valid snapshots when a source fails and avoid version bumps when both price sources fail.
- Back off failed recipe and last-sale requests; malformed history is an error, not a day-long never-sold result.
- Recompute craft flips for small tax/filter changes and full recipe versions. Use separate tooltip setting/data versions, preserving legacy item data.
- Retain only needed gemstone/star metadata; reuse immutable hovered-item data between the tooltip and side panel; parse refresh bodies once.
- Fit long labels and chat-copy previews without splitting emoji. Ignore brief Dark End sidebar gaps without delaying activation, disabling or world changes.
- No new gameplay features, installation, publication or live FPS claims.

## 0.33.9 — RNG switch-off reminder

- Support all six Slayers, all fourteen Dungeon floors, Experimentation Table RNG, Crystal Nucleus, Frozen Corpses and other named RNG-meter menus. Use selected-item live XP ratios and named server totals, with isolated per-meter latches; do not guess unknown progress or boosts.

- Make RNG goal the single entry for the selected-item switch-off reminder, for any observed RNG meter, with configurable minimum/maximum progress and crossing tolerance. Keep the existing image, boom, preferences, tracking and once-per-item latches.
- Show TURN OFF RNG METER with the item and actual percentage. Keep full-meter XP/boss/ETA estimates behind a clearly labelled optional link.

## 0.33.8 — Compact settings window

- Updated bundled Parallax to 2026.12.3 for Minecraft 26.3; Cascade 2026.12.2 remains the latest compatible published release.
- Review fixes: keep subtitles out of short-window controls, fit bold page headers to their actual glyph width, constrain colour samples while keeping the controls reachable, keep cached sliders in sync with linked range/size edits, and clear hidden library row focus after manual scrolling.

- `/dm` now opens a centred window (at most 500 × 316, smaller than the screen at every GUI scale) with a category sidebar, always-available search and one row per feature. Clicking a row opens its settings; its switch toggles without navigating. Arrow keys select, Enter opens, Space toggles, typing searches, Esc clears search then closes.
- Feature pages share the window: Back, breadcrumb, title and the feature's switch in the header; settings in one column, with details/position docked beside them when there is room or appended below when not. Back returns to the same category, search, scroll position and selected row.
- Smooth, clipped scrolling everywhere: fractional trackpad input, a visible draggable scrollbar, partly visible next rows, PageUp/PageDown/Home/End, and keyboard focus scrolls hidden controls into view. Controls scrolled out of view can no longer be clicked or show tooltips.
- HUD pages no longer draw the HUD automatically. "Move & resize" (full-screen, drag, continuous wheel/trackpad resize, arrow-key nudges, centre and reset) sits beside each HUD's settings; position, size, centring and saved layouts are unchanged. Exact size shows its allowed range.
- Spotify editor keeps its draft/Apply/Revert model with a permanent draft status; Compare (saved vs draft) is now an explicit toggle. Commands, gameplay features, saved settings and the tooltip, artwork and RNG fixes from 0.33.7 are unchanged; no settings files change format.

## 0.33.7 — Tooltip stability, artwork recovery and configurable RNG range

- Preserve tooltip position through same-item lore updates; distinguish changed UUID-less item data and reset on real replacements. Reverse width-capped zoom without a dead zone.
- Share failure/backoff state across Spotify artwork download, queue and texture-upload paths; prevent stale failures cancelling newer covers.
- Add draft minimum/maximum RNG percentages, crossing tolerance and Apply range. Keep original defaults/latches, image and sound; show actual progress in the alert.

## 0.33.6 — Album themes and lyric continuity

- Keep Glass gradients within the album artwork palette, including neutral covers and single-colour artwork. Extract colours only when artwork loads.
- Keep the last lyric for up to 350 ms after an end/blank timestamp; new lines, track ends, long breaks and seeks still clear correctly. Existing lyric offsets and word timings are preserved.

## 0.33.4 — Item-price visibility switch

- Use one module switch in the library and editor for both tooltip estimates and the side breakdown panel. Add explicit per-display options, and honour disabled state in the editor preview.
- Preserve existing disabled module states, saved positions/sizes and independent Bazaar settings when migrating old item-tool preferences.


## 0.33.3 — Restored pre-tracker base with selected tools

- Restore the complete 0.33.2 gameplay/UI baseline. Remove all four profit trackers, dashboards, loot-feed scanning, session/kill history, drop luck, storage value and tracker-triggered drop alerts.
- Keep the requested Bazaar/craft flipper, item-price breakdown/panel, scrollable tooltips and right-click chat copy. Price settings now live in dm-item-tools.json, with read-only migration from the old settings and no saved-history deletion.
- Preserve audited notices and packaging checks. DM-Sky remains separate; existing Spotify and other personal settings are preserved.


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
