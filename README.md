# DM

DM 0.33.10+26.3 keeps the restored pre-tracker features with a compact settings interface.

The requested exceptions remain under `/dm` → Tools: Bazaar flipper, item-price breakdown and the scrollable tooltip module. Right-click copy remains under Chat. Item prices, upgrades and craft-material estimates use cached public data. Shift expands item details; the wheel scrolls and Ctrl/Command + wheel zooms tooltips.

The four profit trackers, profit dashboards, session/kill-history replacements, drop-luck menu, storage-value overlay and tracker-triggered drop alerts are absent. No loot-feed or profit-recording tick hook is initialized. Existing saved histories are left on disk. Retained item/flip settings migrate read-only from dm-profit-trackers.json to the separate dm-item-tools.json when needed.

The original Spotify, combat, Slayer, mining, fishing, inventory and other pre-tracker DM features remain. DM-Sky stays separate. `/currentsong` remains available. Keep the matching Java 25, Fabric API and Fabric Language Kotlin dependencies. Native appearance, live Hypixel behavior and FPS require an in-game check.

License notices are retained in THIRD-PARTY-NOTICES.md and META-INF/licenses; LICENSE-AUDIT.md records the outstanding redistribution gaps. No publication is performed by this rollback.

The Item price breakdown module switch controls both tooltip prices and the side panel. Under Display, Show side breakdown panel and Show tooltip estimates can be set independently. A disabled side panel is also hidden in its editor preview. Existing Off states from 0.33.3 are migrated without moving or resizing the panel.



## Mob nametags (0.33.12, Minecraft 26.3)

`/dm` → Tools → Mob nametags → Hide outside Dungeons hides standard `[Lv...]` mob name/health labels on known SkyBlock islands. It preserves all supported Slayer bosses (including other players' bosses), minibosses, Blaze demons, cocoons, timer and ownership labels. Players, NPC prompts, pets and unrelated holograms stay visible. Noamm's Dungeon filters remain independent. Default Off; existing settings are not changed by installing elsewhere.

This filters only name render data, with bounded cached classification and the existing location snapshot. It does not scan entities/terrain or alter entity names, models or hit/death flashes. Unknown locations fail open (labels stay visible). Native cross-mod visuals require an in-game check.

## Word replacements (0.33.11, Minecraft 26.3)

Open `/dmwords`, or `/dm` → Chat → Word replacements, to rename or recolour displayed words. Add/edit a rule, choose a named colour, Original colours, animated Rainbow or Mix a custom colour, then Apply rule. The preview uses the current resource-pack font. Rainbow speed, case sensitivity and whole-word matching are optional. Empty replacement keeps the matched wording; Remove matched text explicitly hides it. Back/Cancel discards the editor draft.

On first use, DM imports this instance's `config/skyhanni/visual_words.json` if present. Import /shwords can be used again without duplicating existing phrases or overwriting local edits. Unsupported colour-qualified finds and invalid entries are reported as skipped. Personal rules stay in `config/dm-words.json`; none are bundled in DM.

Rules run on displayed text only: item data, incoming messages, commands, clipboard copies and server traffic keep their original text. Longer phrases win at the same position, and replacements are not applied recursively. Editable fields, sign/book inputs and the word editor keep their original text for correct typing and cursor positions. While this feature is enabled, SkyHanni's visual-word rendering filter is paused, including when every DM rule is off; its saved file is untouched. Disable DM Word replacements to restore SkyHanni's filter. Athen's nickname changer remains untouched.

Caches and rule/input lengths are bounded; settings are saved off the render thread. Local tests cover vanilla text wrapping, repeated rendering, animated cached text, rich styles, import and input-context handling. Native appearance, live Hypixel behavior, other mod interactions and FPS still need an in-game check.

## Performance and reliability (0.33.10)

Public price responses are validated before replacing caches; failed sources keep their last valid data. Recipe and last-sale failures back off rather than retrying on every hover. Small tax/filter edits now recompute craft flips, and tooltip caches track each setting and metadata refresh without arithmetic collisions. Item metadata retains only the arrays needed for gemstone/star costs. Hovered immutable item data is copied once for both tooltip and side panel. Text fitting and chat-copy previews preserve complete Unicode characters. Dark End ignores brief sidebar gaps before disabling its palette.

Builds for Minecraft 26.2 and 26.3 are checked separately; use the jar matching your game version. No new gameplay features were added. Existing RNG ranges/latches, boss-cue timing, Spotify settings and separate DM-Sky are unchanged. In-game appearance, live Hypixel behavior and FPS remain unmeasured.

## Glass music card (0.33.5, Minecraft 26.3)

Song display now offers a Glass preset inspired by the supplied music-player
reference. Its appearance is DM's own layout using Cascade's shared renderer:
rounded translucent gradient, bounded optional backdrop blur and shadow, rounded
cover art, clean sans font, artist, smooth progress/knob, independent time labels
and a cover-corner status dot. Layout stays fixed when the track name changes.
Move/resize and centre locks work as before, with smooth scaling in Glass.

Open /dm → Spotify → Song display. Glass uses Layout, Style and Lyrics tabs.
Width, typography, colours, album-derived/custom gradients, tint, radius, border,
blur, opacity, shadow and detail visibility can be adjusted. Changes remain a
draft until Apply; Revert restores the saved look. Classic/Compact/Detailed and
all saved appearance, position and lyric settings still load without conversion.

Artwork uses the smallest available Spotify cover at least 256 px (falling back
to the largest smaller cover), one 256×256 texture and the existing bounded
worker/CDN guard. Cover colours are sampled once on that worker, not per frame.
No new Spotify scopes/polls or lyrics requests are added. Lyrics retain their
existing timing, word highlighting, offset and approximation indicator.

Cascade 2026.12.2+26.3 is nested once as a shared Fabric dependency; Athen/Ionic
can supply the same library. BSD-3-Clause and the bundled font's OFL attribution
are included. Thumbnails skip blur/shadow. Blur strength 0 disables its GPU pass;
turning off shadow disables that pass too. Native visuals and FPS require a game
check; headless tests do not measure either. DM-Sky stays separate.

0.33.6 refines cover-derived gradients without adding a foreign blue tint to single-colour/neutral covers. Lyrics retain a bounded 350 ms tail across supplied ends and blanks; new lyrics always take priority, and offsets keep their existing sign (positive advances, negative delays).

## 0.33.7 — Tooltip, artwork and RNG controls

Tooltip scrolling and zoom survive lore/countdown updates on the same SkyBlock item; changed items still reset. Width-limited zoom reverses immediately. Album artwork upload/download failures share a bounded retry gate, preserve newer cover requests, and stop cleanly on shutdown.

Open `/dm` → Slayer → **RNG goal** for the switch-off reminder. Minimum/maximum progress and crossing tolerance are editable drafts; press Apply range. Tolerance 0 makes the range strict. Defaults remain 69.9–70.1% with +0.4 percentage-point tolerance for a small observed crossing. Above-range initial readings never catch up; prior once-per-item latches persist through edits and restarts. A confirmed reset roughly10 percentage points below the lower bound or an explicit drop/reset re-arms. The title/preview use actual progress. Existing image, audio, duration and selected-item tracking remain.

Only Minecraft 26.3 has been rebuilt for 0.33.8. Headless checks do not verify native rendering, live events or FPS.

## 0.33.8 — Compact settings

Open `/dm` for a centred settings window with a category sidebar, global search and one row per feature. Click a row to open its settings; the switch changes its enabled state directly. Back returns to your search, category and scroll position. Narrow windows use an icon rail and stack related controls.

Settings scroll smoothly with a wheel or trackpad, with a visible scrollbar and keyboard navigation. HUD pages show settings first: choose **Move & resize** to display and position a HUD. Scroll to resize continuously, use arrow keys to nudge, and use Exact size for a precise percentage. Existing HUD positions and centre locks are preserved. Spotify appearance stays a draft until Apply; Compare preview is optional.

Parallax is updated to 2026.12.3+26.3. Cascade 2026.12.2+26.3 is already the latest compatible published version. Gameplay, tooltip identity/zoom, artwork retries, RNG range/latches, commands and DM-Sky separation remain unchanged. This candidate passed local headless checks; native rendering, feel and FPS remain unmeasured.

## 0.33.9 — RNG goal reminder

RNG goal reminds you to **TURN OFF RNG METER** when a selected item in any observed RNG meter reaches your chosen percentage range. Set Minimum progress, Maximum progress and optional Crossing tolerance, then **Apply range**. The default remains approximately 70%; existing custom ranges, cat image, boom and once-per-item progress are preserved. DM only reminds you; selection changes are manual. Full-meter progress and ETA are available through the optional link and are separate from your cutoff.

RNG goal also reads Experimentation Table RNG, Crystal Nucleus, Frozen Corpses, and other named RNG-meter menus. Menu targets and XP ratios are read live rather than restricted to the bundled drop list. Other RNG meters is enabled by default; existing Slayer/Dungeon switches are preserved. Selections/totals must first be observed; additional meter families use menu readings and explicitly named server totals, without guessing hidden progress or boosts.
