# DM maintainer handoff

Current source: DM **0.37.1+26.3**, Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3. Mod ID stays `spotify_dm`; entrypoint is `dev.dm.spotify.SpotifyMod`.

## Scope and preferences

Enderman black-body investigation resolved 2026-12-18: user isolated Fat Cat pack. Its indexed Enderman eye overlay has alpha=255 for all 2048 pixels, including 2043 opaque black pixels. Pitchblack provides the white body but no eye override, so the lower Fat Cat pack supplies the separate eyes layer, masking body colour and hurt/death overlay. Runtime audit confirmed resolved body source Pitchblack, correct white pixels/hash, normal entity_cutout/useOverlay render type, white model tint and normal flash atlas values. Added a corrected `assets/minecraft/textures/entity/enderman/enderman_eyes.png` to slayyyy's Pitchblack: only black-pixel alpha becomes 0; all RGB, five purple eye pixels, 64x32 size and every existing pack file remain unchanged. Fat Cat ZIP and pack order untouched. Restored stable 0.33.1 renderer/source and removed temporary HurtFlashAudit and its hooks. Rebuild passed 70,769 checks and standard/portable packaging; all source/build inputs match the pre-audit snapshot. Installed stable jar matches original SHA256 e1b2828c29cd62ee0ea6ce587bdfce605dc6c4d0c56929b48113d108ea03df73. Diagnostic jar and marker archived outside mods; no diagnostic marker remains. Current running client still uses diagnostic until next restart, but F3+T can apply the eyes fix immediately. Private evidence/backup pointers: DM-Releases/work/enderman-eye-fix-current.txt and enderman-render-audit-current.txt. Live resource reload still needed to confirm the fix; do not claim it was visually tested. Keep the flash enabled, hot pink at 80%, and both death-hider settings false.

- Current targets for recent 26.3 updates are **slayyyy** and **26.2 Mining** (now running 26.3). Do not deploy to another instance without a request.
- Keep DM-Sky separate. Preserve Spotify credentials, NoPo behavior and saved HUD positions.
- Commands remain `/dm` and `/currentsong`; `/dmsky` belongs to DM-Sky.
- Do not reintroduce the Slayer notebook or copyable recap.
- Original local source is not a Git checkout; the publishing checkout is the user's dm-priv repository. Keep build outputs and configs out of Git.

## Profit trackers and item value (0.34.0)

- Classes: `SkyData` (feeds, cache, price lookup, name→ID), `SkyText`, `SkyItems`, `ItemGainFeed`, `ProfitTracker` (engine/HUD), `ProfitTrackers` (settings, save, tick, chat routing), `SlayerProfit`, `FishingProfit`, `CorpseProfit`, `ExcavatorProfit`, `SkyHanniImport`, `BigDropAlert`, `ItemValue`, `ItemValueTooltip`, `ProfitPages`. Checks: `ProfitChecks`.
- Chat comes from `SpotifyMod.systemMessage` (non-overlay, before chat mods); trackers match plain text per line. Corpse buckets use counters `looted:<TYPE>`/`saved:<TYPE>`; slayer uses `kills`/`spawnCost` (positive); fishing `catches`; excavator `excavations`/`glacitePowder`/`fossilDust`.
- Import verified on a copy of the user's SkyHanni data: Voidgloom IV 3,373 kills and 398,708 Null Spheres, 79,277 catches, 425 corpses, 1,166 excavations. Some legacy IDs (old attribute shards, trophy fish, a few crystals) have no price in any public feed and count as 0.
- SkyHanni removal is a separate step after in-game comparison: move its jar to `dm-backups/`, leave `config/skyhanni/` alone, check NoPo loads (its SkyHanni totem mixin is `@Pseudo`), and confirm `SlayerBridge`/island lookups fall back to skyblock-api/Athen.

## Slayer scan performance (0.33.2)

Spark profile of slayyyy (2026-12-19, Temurin 25.0.2, 5 min on Hypixel) put DM at ~2.8% and DM-Sky at ~1% of render-thread busy time; SkyHanni, NoammAddons and vanilla text/entity rendering dominate. The largest avoidable DM cost was `SlayerTargets.add` calling `Class.forName` for `foo.starred.<mod>.ducks.entity.generic.EntityDuck` on every read. Current Athen/Ionic moved it to `api.skyblock.entity.duck.EntityDuck`, so the lookup always failed and fell back to `nearbyLines`. 0.33.2 resolves it once per source at initialize and precompiles the timer pattern; behaviour is unchanged (still the fallback). Switching to the new API path would change boss HUD lines and was not done. Build passed 70,773 checks; not installed or tested in game at time of writing. Pre-edit source and 0.33.1 jars: path in DM-Releases/work/slayer-scan-perf-current.txt.

## No cursor reset (0.37.1)

`CursorKeep` + `CursorKeepMixin` (MouseHandler: field PUTFIELD `mouseGrabbed` in `grabMouse` records the position; `releaseMouse` TAIL restores it when `CursorKeep.restore` allows). Gui.setScreen assigns the screen before releaseMouse, so the new screen type is known. Odin credited (idea only).

## Library reorganisation (0.37.0)

`DmHome.parts()` lists every individual feature (`Part`, with `cmd()` from `COMMANDS` and `HOME` category overrides); `groups()` defines the library cards; `catalog()` builds cards from groups (multi-part groups open `openHub`). `COMMAND_ONLY` parts have no card. `registerCommands` adds `/dm <cmd>` and `/dm <cmd> gui` for every part and multi-part group, through `openOnly`, which calls `DmStudio.nextStandalone()` so the next page built is standalone. Categories are SLAYER, MINING, FISHING, ECONOMY, COMBAT, CHAT, SPOTIFY and GENERAL (HOLLOWS/TOOLS removed). `LibraryChecks` and `CommandChecks` cover uniqueness and placement.

## Flips and slayer menus (0.36.1)

`SkyData.Bazaar` carries the sell-offer book (`offers`=quick_status.buyOrders, `listed`=buyVolume, `nearTop` from buy_summary). `CraftFlips.competition` thresholds were tuned on a real snapshot. The recipe index is `dm-skydata/flip-recipes.json` (`readIndex`/`writeIndex`/`plan`). `FormPage.standalone()` marks command-only pages. Settings `slayerSessions`/`luckTooltip` gate `SlayerSessions.touch/kill` and `SlayerProfit.itemExtra`.

## Compact window (0.36.0)

`DmLibraryLayout.window(sw,sh)` gives the centred frame (78% x 80%, clamped 512..760 x 292..460, nearly full screen at <=520 x <=300 scaled). `DmHome` and `DmStudio` lay out inside `win`; `DmLibraryLayout.tabs(left,width,…)`, `cards(Rect,…)` and `studio(…)` are the frame-aware geometry, covered by `LibraryChecks`. `DmUi.window` dims the screen in one fill and draws the frame; both screens override `extractBackground` (no vanilla blur). `DmStudio.windowed()` is false for `HudStudio`/`SpotifyStudio`, so HUD placement keeps the whole game area; `HudEditor` (/dm gui) is unchanged. Screen `width`/`height` are still the real scaled screen size (HUD maths relies on that). Not yet viewed in Minecraft.

## Native Feature Library (0.32.0)

0.33.1 adds Tools → Mob damage flash (`HurtFlash`, `HurtFlashStyle`, `HurtFlashState`; three narrow Minecraft mixins). Defaults are off / hot pink `#FF2EB2` / strength 0.5. Personal configuration is enabled separately in current target instances. `HurtFlashTextureMixin` captures vanilla's existing 16×16 DynamicTexture before its constructor upload and writes only unused row 1; close releases the reference. Appearance edits/init re-upload once, never during normal rendering. `HurtFlashRendererMixin` captures `entity instanceof Mob` into each extracted `LivingEntityRenderState`; the static overlay-coordinate return hook redirects only row 3 to row 1 for mobs while enabled. Players, armour stands, white flash rows, overlay U/progress and draw count are preserved. Alpha is inverse strength because vanilla mixes overlay RGB toward base texture RGB by overlay alpha. Disabling restores original coordinates without changing vanilla red rows. Settings: `dm-hurt-flash.json`. Headless checks cover blend endpoints/monotonicity, all 256 packed atlas addresses with disabled/non-mob isolation, config defaults/sanitization and actual compile-target bytecode/shader signatures. No Minecraft client was launched; actual visual compatibility/FPS remain unmeasured.

0.33.1 validation: offline build, 70,769 behavior checks, mixin selector/package checks and portable dependency checks passed. Standard jar installed and hash-verified in slayyyy and Mining (both 26.3), with hot pink enabled at 50% strength. Previous jars and full pre-edit source snapshot are in the private DM-Releases/work/hurt-flash backup; its install report records hashes/configuration. Restart is required; do not claim live testing. No other instance, existing config or resource pack was changed.

0.33.0 replaces the library's row-index scroll with pixel offsets. `DmLibraryLayout.Grid` reports content height, intersecting rows and absolute card geometry; cards may extend outside the viewport. `DmScrollMotion` keeps fractional wheel/trackpad targets with bounded exponential interpolation. `DmHome` caches the filtered category's widgets and wrapped text, moving their integer-pixel positions only while scrolling. Offscreen drawing is culled; feature cards and their `FeatureToggle` subclass clip drawing and mouse input to the grid. The shared Toggle is now extendable without changing its normal behavior. Keyboard focus reveals the selected item, wheel/scrollbar interaction clears stale feature focus, and opening a feature freezes the return position. The cyan scrollbar supports track clicks/dragging. No new gameplay polling, effects or world work. Rendering/FPS remains untested in Minecraft; headless geometry/input-model checks and packaging are used.

0.32.9 makes overflow visible: `DmStudio.Form` reserves a 14px cue area when content exceeds a sufficiently tall viewport, draws a four-pixel cyan thumb over a track, and shows Scroll for more / Scroll back. The cue is outside clipped rows and above any fixed inspector footer. Tiny viewports keep valid bounds without reserving space for unreadable hints. No-overflow forms remain unchanged. `DmHome` uses its existing footer for the directional scroll hint and row range, keeping all card geometry. Slayyyy's laser timer was explicitly enabled at the user's request; preserve that preference.

`DmHome.catalog()` is the single feature registry, with unique IDs/titles and seven categories: Slayer, Mining, Hollows, Fishing, Spotify, Chat and Tools. HUDs/Other mods and duplicated feature entries are removed. HUDs remain in their feature pages, DM-Sky stays separate, and Ionic Slayer settings stay under Slayer. No stars/favourites were implemented.

Each native card is keyboard accessible. `FeatureCard.isMouseOver` excludes its independent toggle rectangle; `DmLibraryLayout.hit` defines the same routing. Cards/text are rebuilt only on layout/search/scroll changes, not per frame. `DmIcons` references original small 24px textures. `DmUi` supplies the charcoal/violet/cyan palette and bounded rounded fills; legacy PINK names are aliases used by old feature controls, never a replacement for saved HUD colours. DmStudio feature pages share wrapped category tabs and a cached breadcrumb.

`DmFeatureMenus` groups settings previously exposed directly on the old home (Hollows options/records, Spotify account/sharing, title lettering and small utility actions). Spotify unlink still requires two clicks. Survey refresh runs only on its open page at 2 Hz. Existing feature classes, settings paths and commands are retained.

`HudStudio` exposes Move & resize in the workspace even if its inspector is hidden. Direct form links use `HudStudio.placement` so Done/Escape returns to the originating feature page. `HudPlacement` preserves existing centre locks during axis-aligned dragging and provides centre snaps even when the HUD has no persistent centre flag. The placement-only grid is a bounded set of lines. Spotify editing remains a draft until Apply; its full-size path now lays out the stage at 1:1 before considering comparison mode.

Validation: both the canonical 26.3 build and isolated 26.2 port passed 23,759 headless behavior assertions plus packaging/dependency checks. New UI was not displayed in Minecraft or tested live on Hypixel; no FPS measurement. Backup/install/build records are private under `research/ui-0.32/`. Do not launch Minecraft tests without a new request. Keep deployment to slayyyy only.

## RNG milestone alert

`RngMilestoneAlerts` integrates the existing pre-filter server-message channel and the shared SlayerHud profile/selection snapshot. `RngMilestoneState` holds per-profile/floor-or-boss/item latches; `RngMeterReading` parses actual selected-item menu lore, excluding player inventory. `RngMeterGoals` contains fallback goals from NEU. `RngMilestoneSound` uses an independent cached audio clip or game fallback.

Band 69.9–70.1%; measured crossing up to70.5%; no initial catch-up outside the band. Genuine drops/resets re-arm; jitter, reopen and restart do not. Name/UUID aliases preserve latches during initial profile resolution. Cached values cannot overwrite an existing saved live reading.

Raw Slayer stored-XP updates work with saved selections even if the HUD selection cache is absent. Dungeon score increments once per completed result table, with S/S+ rank gating and duplicate protection. It requires a known initial reading and is an estimate between authoritative menu reads. No hidden queries or automatic menu opening.

Config: `dm-rng-alert.json`; progress/latches: `dm-rng-progress.json`. Saves are batched/atomic on a worker. No additional scans, mixins, runtime network calls or gameplay actions. Rendering is one cached image plus text/fills, only while alerting; it draws above menus without input hooks. Text sits above the cat's face, with no title backing strip. Existing web meme is used unedited; generated image was discarded. Asset attribution is bundled.

## Island command bindings

CommandBinding adds an immutable `islands` set; missing/null means Any for legacy JSON. CommandIsland has 24 server IDs and pure scope/overlap helpers. CommandIslandContext performs a cached input-time lookup using observed locraw, optional SkyBlockAPI/Athen/SkyHanni location, then unambiguous known sidebar areas. No queries, polling or scans. Unknown scope remains restricted. Existing keyboard/mouse engine and typing/hold guards remain. Same key allowed on disjoint islands only; overlapping scopes rejected. Editor uses a multi-select child page; changes remain a draft until Save binding. Module defaults and live keybind configs remain unchanged.

## Loadout title and shared Voidgloom identity

0.32.8 corrects the laser timer default to 8.2s for the complete mounted phase including wind-up. Installed SkyHanni 9.9.0 bytecode uses `8.2 seconds - vehicle.tickCount` for its laser timer; DM retains its server clock rather than using client-age progression after the initial observation. The old 6.5s default explains an early zero of 1.7 server seconds, around 2.3 real seconds at 15 TPS. `timingVersion` makes the legacy-default migration one-time, preserving enabled state and other appearance fields; custom durations are retained. Do not restore the old 6.5s baseline from the partial video segment. The tilde still denotes an estimate and actual dismount hides the timer. Live phase timing and FPS remain untested.

0.32.5 adds a separate `VoidgloomLaserTimer`/`VoidgloomLaserPhase`, not the removed skip helper. The existing personal-boss tick observes the mount ID and fresh age against `VoidgloomClock`. The 6.5s default is an adjustable video-derived estimate; actual dismount hides it. Zero estimate leaves an ending label until exit. Old mounts seen midway through a phase have unknown timing and show active. Repeated mount observations never restart the timer; later mount IDs and new bosses rearm it. Death, quest cancellation, clock reset, world change and disconnect clear it. Settings `dm-voidgloom-laser-timer.json`; small background-free selected-font text, move/resize, colour and duration controls under Slayer, including rendering over menus.

Laser thickness is stored in `dm-eman-lasers.json`, default 2×, range 1–4×. `GuardianLaserMixin` captures both tint and width into render state; `LaserTint` scopes both at beam submission. ModifyConstant adjusts only the .2f and .282f radii before vanilla captures deferred geometry. It does not scale the beam axis/length or add geometry. RGB tint remains scoped as before. The headless suite inspects the actual compile-target Minecraft beam constants and checks nested/thread scope restoration. Native rendering and Hypixel timing still need live verification.

The user requested removal of the entire double-skip helper in 0.32.3. All EmanSkip/EmanRag classes, sequence tests, the Rag confirmation chime asset and the helper's catalog entry are removed. Do not restore phase advice or confirmation banners. Separate katana ability, Voidgloom laser colour and Ragnarok cooldown features remain. `VoidgloomBoss` preserves the existing ownership discovery/lifecycle for katana and laser colour; `VoidgloomClock` is the former bounded server clock used by katana. Neither runs a skip schedule or overlay. RNG volume/duration sanitizers no longer depend on the removed helper.

`LoadoutTitle` is under Tools (`loadout-title`) with `dm-loadout-title.json`. It observes only raw system chat on Hypixel SkyBlock, before filtering, and displays the actual name from an anchored `You equipped NAME!` confirmation. It never sends commands or guesses a change from opening a menu. `LoadoutNotice` limits names to 64 characters, rejects multiline/player-prefixed messages, suppresses identical delivery within 250ms, and uses a real-time bounded fade. HUD and ScreenEvents paths are mutually exclusive; titles appear above menus without input capture. Disconnect/world changes clear the notification. The title uses the selected font, supports position/scale/colour/duration settings, and draws no background. Keep the 0.32.1 SkyHanni selector fix.

0.32.4 removes the heading and its toggle entirely; only the name renders at its existing baseline. Old heading fields in saved JSON are ignored.

0.32.3 validation: clean build, 21,884 behavior checks, mixin packaging and portable dependency checks passed. No Minecraft client was launched for this change; the native overlay and live loadout swaps still need an in-game check. Installation scope remains slayyyy only.

## Party Spotify and rare-drop audio

0.32.6 adds a single timed lyric line via `SpotifyLyrics` and the pure `LyricsTimeline` parser. Spotify's existing response now retains recording ID, album and primary artist; display artist names remain unchanged. No extra Spotify polls/scopes are requested. LRCLIB receives title/artist/album/duration over HTTPS, with exact normalized title/artist and ±2s recording-length checks. Lyrics run on a separate single worker with one pending job, a 32-song LRU/negative cache, 256 KiB HTTP cap, 10s request timeout and 429/503 backoff. Late results cannot display on a different song. No lyrics, credentials or caches are bundled/saved to disk.

New optional layout fields in `spotify-dm-hud.json`: `showLyrics` (legacy default false), `animateLyrics` (true), `lyricOffsetMs` (0, clamped ±3000). Controls are in Song display → Style → Lyrics, preserving draft/Apply/Revert semantics. A smaller pixel-snapped line uses the selected font/gradient with a 180ms entrance; timestamped blanks and missing results draw nothing. Keep the original base card/artwork geometry; reserve line height while enabled to avoid position jumps. Editor sample lines are never used in live gameplay. Manual Spotify seek/pause/skip changes arrive on the existing ~5s polling interval. 0.32.6 used line sync only; 0.32.7 adds word timing as described below. No audio recognition is used. Enabled locally in slayyyy and 26.2 Mining (both 26.3); do not touch OAuth settings.

Lyrics validation: 21,974 behavior checks, packaging checks, and an independent public LRCLIB example lookup passed. No Minecraft launch, native renderer test, connected Spotify playback or FPS measurement was performed.

0.32.7 adds `LyricsFile` (bounded safe YAML 1.2 loading with SnakeYAML Engine 3.2), preserves enhanced LRC angle-tag timings, and stores immutable word character ranges/start/end times on `LyricsTimeline.Line`. YAML preflight rejects aliases, excessive depth and events; the loader rejects duplicate keys and custom tags. Validate draft version 1.0, recording metadata, duration, nonzero undefined offset, time order, word reconstruction and size/count limits. Prefer usable structured words, then enhanced LRC words, then line-only data. Explicit line ends hide vocal gaps. Missing word ends use the next word start or line end. No extra lyrics requests are made per word.

`LyricHighlight` finds the current word by timestamp and provides a prefix/current-word fraction. `SpotifyHud` draws one neutral line plus one clipped accent pass, with cached font advances. Karaoke disables the whole-line fade/slide. New optional fields: `karaokeLyrics` and `estimateWordTiming`, both default true when absent. Estimation is character-weighted between line timestamps (capped at 10s), labelled `~` in the HUD, and can be disabled independently. Song display → Style → Lyrics retains Apply/Revert and the existing manual offset. Standard and portable jars must declare the nested parser; portable metadata now starts from the finished jar, preserving Loom-generated dependencies. Its Apache license is at `META-INF/licenses/SnakeYAML-Engine-Apache-2.0.txt`.

Karaoke validation: build, 22,018 behavior checks, mixin/portable packaging checks and a public fixture with 47 lines / 278 timed segments pass. No Minecraft window, connected Spotify listening or FPS measurement was run. Deployment targets remain slayyyy and 26.2 Mining, both Minecraft 26.3.

`ChatLogic.partyTrigger` accepts any sender in anchored raw party chat; no guild/public triggers. Each local DM installation replies with its own song only when sharing is enabled. Existing 5-second cooldown, pending guard and PartyReplyQueue stay intact. No credential changes.

`SkyHanniRareDropMixin` optionally injects AFTER the actual title call inside the exact `SkyHanniItemTracker.handlePossibleRareDrop-0mM9I0c(String,int,boolean)` descriptor. This follows SkyHanni's title enable/value threshold, the same source NoPo observes. `@Pseudo`, `require=0`, no external-mod types in the handler; missing/changed hooks should do nothing. Verified against installed SkyHanni 9.8.0 bytecode, not a runtime transformation. Do not substitute broad wildcard injections or raw generic RARE DROP chat matches.

`RareDropSounds` settings: `config/dm-drop-sounds.json`; media: `config/dm-drop-sounds/`. `RareDropGate` suppresses duplicate tracker alerts for one item for 750 ms (bounded to 32 entries). `RareDropAudio` has its own worker/cached Clip, never interrupts lantern/Rag audio. `WispAudioFiles` now accepts an optional destination folder; existing lantern paths and behavior are unchanged. Imported media is capped at 5 s / source size 20 MB. No custom audio is bundled or selected by default.

Local validation: 7,659 headless behavior checks, build, mixin packaging and portable dependency checks. The new UI/menu rendering, device playback and Hypixel events have NOT been run. No Minecraft client was launched. Research, backup path and install verification: `research/title-audio-0.31/`. Noamm font hook was intentionally not changed; the earlier friend's crash was the known Noamm 1.3.5 signature mismatch, and the local instance uses 1.3.7.

## Dual-version release preparation

0.32.0 release assets include matching portable 26.2 and 26.3 jars plus SHA256SUMS.txt. The port is built in a separate source copy using compat/minecraft-26.2.patch and matching 26.2 dependencies; no 26.2 instance was changed. The SkyHanni rare-drop hook descriptor also matches installed 9.5.0 for 26.2. Noamm 1.3.5's old incompatibility was not changed; recommend matching 1.3.7. Keep local deployment to slayyyy unless requested otherwise.

## Build and release

`./gradlew build checkFriendJar` runs behavior and packaging checks. `friendJar` is the portable export; release assets are renamed to `dm-VERSION.jar`. Preserve nested library licenses and `META-INF/dm-source.zip`; the adapted Sven implementation has corresponding upstream source in `research/caribou-sven/upstream`.

Local verification artifacts and backups are excluded from publishing. Latest private verification is `research/rng70/`; it includes source/jar backup location, build/native logs, screenshots and install report. Do not claim live Hypixel testing or measured FPS from local tests.


## License audit — 2026-12-19

Read `LICENSE-AUDIT.md` and `THIRD-PARTY-NOTICES.md` before exporting another
release. Current status is **not fully cleared for redistribution**. The audit
preserved all pre-existing gameplay/UI work and personal instances, and did
not choose a project license, install, commit, push or publish anything.

Missing NEU MIT, Pixel Twemoji CC BY 4.0, reference-project BSD/CC0, and
Kotlin/Kotlinx license/notice coverage is now supplied in resources. All 3,534
standard emoji sprites were matched to Pixel Twemoji 18x's original sheets.
The 33 custom/meme sprites remain unverified. NoPo's LGPL metadata/text
mismatch is disclosed; actual supplied license text is preserved.

Remaining owner decisions/rights: DM original-code and LGPL recombination
terms, Apple Chancery font redistribution, surprised-cat photo, and 33 custom
emoji assets. No visual/media replacement has been authorized by this audit.
Do not silently label the whole project MIT/GPL or claim all permissions are
cleared. Earlier shared jars/history are not corrected by local notice edits.
Separate DM-Sky, patched third-party jars and personal resource packs are
outside this audit.

`prepareSvenSourceArchive` and its Python helper now include all main/test/
resource source, root notice/audit docs, build inputs and the original
CaribouStonks LICENSE. `checkThirdPartyPackaging` validates every corresponding
source byte and each manifest-listed notice, and runs under `check`;
`checkFriendJar` applies the same checks to portable exports. These checks
preserve notices/source; they do not assert legal clearance.

Validation: 70,785 behavior checks plus standard/portable packaging checks
pass. Extracting the newly bundled source to a separate empty directory and
rebuilding with documented dependencies also passes the full set. No client
launch, live testing, FPS measurement or new 26.2 port was done. Private backup
and evidence: `~/DM-Releases/work/license-audit-20261219-021545/`.

Concurrent profit-tracker edits were preserved. Runtime SkyHanni-REPO data has
MIT terms (Copyright 2022 hannibal2), now separately credited; NEU's reforge
table uses the existing NEU MIT notice. This does not license the SkyHanni
mod's implementation. Establish provenance for any adapted tracker code before
release; the audit does not certify those concurrent additions.
