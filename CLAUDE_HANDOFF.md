# Latest candidate — 0.33.12+26.3 nametags

User confirmed F5 and authorized disabling Essential's own-name setting in slayyyy, and requested ordinary mob names hidden outside Dungeons while preserving Slayer bosses. Added original MobNames/MobNameRules and MobNamesMixin at EntityRenderer's final five-argument extractNameTags tail. Only standard [Lv...] labels on Mob/ArmorStand render states are eligible; all six supported Slayer names plus Atoned/Packmaster Soul, minibosses, Blaze demons and cocoons are exempt. No-Lv timers/ownership labels, players, pets and NPC prompts are not hidden. The existing cached SkyBlock/island context gates it outside Catacombs; unknown location leaves names visible. Bounded 128-name cache, no entity/terrain scans, no server/entity mutations or extra draws. One Tools → Mob nametags switch; default Off, enable only for slayyyy.

Build/checkFriendJar passed 514,892 behavior assertions and packaging checks. Native visuals/Hypixel/FPS are untested. Installed only slayyyy's normal 0.33.12+26.3 jar with Minecraft closed. Essential own-name setting is false; new dm-mob-names.json is enabled. All other existing config/mod bytes and all three other instances matched pre-install hashes. Previous jar and Essential TOML are backed up outside mods. See installation-report.json. Installed SHA-256: 9dee4b591d6fec461e7d736afb00a7b446453244e24b68f68c574eead66b460a. Audit/starting source backup: /Users/sachinsoporie/DM-Research/nametag-filter-20261229-141335. Essential/Noamm investigation evidence: /Users/sachinsoporie/DM-Research/nametags-20261229. Claude request is drafted but Send has not responded; manual Send requested, no independent review result yet. Preserve completed 0.33.11 words work/private imported settings and all unrelated features/instances. No GitHub publication requested. Earlier headers below are historical.

# Latest source candidate — 0.33.11+26.3 visual words

User requested DM word replacement/recolouring, local slayyyy /shwords import, easier colour/rainbow controls and /dmwords, with Claude's help. Original implementation is in WordRule/WordEngine/WordTag/WordImport/Words/WordsPages and render/edit-input mixins. One Chat catalogue entry; named swatches, custom RGB mixer/hex, animated rainbow speed, live draft preview, Apply/Cancel and explicit removal. First-run local SkyHanni import only; private rules must never be bundled. No new dependencies or copied upstream implementation.

Claude's actual desktop independent review is in /Users/sachinsoporie/DM-Research/dmwords-20261229-120321/CLAUDE_WORDS_REVIEW.md; its snapshots predate final fixes. ChatGPT reproduced and fixed sequence continuation cascades/rainbow cache churn, added a negative matcher prefilter, sign/book input scopes, word-page exclusions, longest-phrase precedence, robust per-row import, unreadable-settings backup and literal-section-sign handling. Removed the broad Athen bridge: its nickname changer shares its word replacer. SkyHanni rendering is paused only when DM's Word replacements feature is enabled; intentionally keep that ownership with zero enabled rules so turning individual rules off does not revive old SkyHanni rules. Global Off restores SkyHanni. SkyHanni/Athen source configs are never edited.

Built and installed only in slayyyy after verifying Minecraft was closed. Full build/checkFriendJar passed 514,857 behavior assertions plus source/dependency/mixin packaging checks; actual word-page controls passed 14 additional headless checks. Four exact live /shwords rules were imported into the new dm-words.json. Every pre-existing config, other mod, and the other three instances matched its pre-install hash; one active DM remains. Previous jar is backed up outside mods. Installation report and final build log are in the audit folder. Installed normal-jar SHA-256: bb26952defca3c2f6726f3f3ca1d37c18a1da11b8323928b524c201ad324fa39. No GitHub commit, push or publication was performed. Preserve all other instances, Spotify/HUD/NoPo preferences, retired tracker removal and separate DM-Sky. No native, Hypixel or FPS testing. Audit and starting source backup: /Users/sachinsoporie/DM-Research/dmwords-20261229-120321. Earlier headers below are historical.

# Latest deployment and prepared release — 0.33.10, all four instances

User requested installation and 26.2/26.3 release preparation. Installed normal DM 0.33.10+26.3 in slayyyy, Mining, fih and fun, and dungeons; all four games are 26.3. Minecraft was closed. Old jars backed up outside mods; configs and all other mod files verified unchanged, with one active DM in each instance. No Spotify/HUD/NoPo/DM-Sky changes. Both target builds pass 514,695 behavior assertions and portable/source/mixin/renderer packaging checks. No game launch, live Hypixel or FPS testing.

Portable release files, title, tag v0.33.10, notes, metadata and SHA256SUMS.txt: /Users/sachinsoporie/DM-Releases/0.33.10. Not pushed/published to GitHub. Exact source compatibility delta, build logs and deployment report: /Users/sachinsoporie/DM-Releases/work/release-0.33.10-20261223-132643. Earlier source-only/live-version statements below are historical.

# Latest reviewed source candidate — 0.33.10+26.3

Performance/reliability audit with Claude, followed by independent review and reproduced failure checks. Current candidate has validated atomic price/recipe caches, independent-source stale-data fallback, no failed-refresh version bump, bounded per-key retry backoff, exact flip/tooltip cache keys, explicit item metadata epoch, slimmer item info, immutable CustomData memo with flat/ExtraAttributes support, Unicode-safe text fitting and Dark End false-gap hysteresis. No new gameplay features. Boss cue packet timing, RNG tracking/ranges/latches, Spotify auth/settings, NoPo, removed trackers and separate DM-Sky remain unchanged.

Candidate only: do not assume installation or publication. Live slayyyy remains 0.33.9; other three instances remain 0.33.7. Audit files/backups: /Users/sachinsoporie/DM-Research/performance-reliability-20261223-060855. Final review/check results are in CHATGPT_REVIEW.md there. Earlier sections below are historical.

# Latest deployment — 0.33.9+26.3, slayyyy only

The universal RNG switch-off reminder is installed in slayyyy. Full build/portable checks pass with 514,636 assertions. All config files, other mods and RNG cat/boom bytes were verified unchanged. Extra families rely on observed menu/named server readings, not guessed task XP. Live verification is still needed. Candidate, hash and installation report: /Users/sachinsoporie/DM-Releases/candidates/0.33.9-rng-goal. Prior 0.33.8 is backed up at /Users/sachinsoporie/Library/Application Support/PrismLauncher/instances/slayyyy/minecraft/dm-backups/dm-0.33.9-rng-goal-20261223-060046. Other instances remain unchanged.

# Current source — 0.33.9+26.3 RNG goal correction

The user clarified RNG goal is a switch-OFF reminder at a configurable progress range, and must allow any RNG meter. One RNG goal card now owns the existing configurable range/image/boom; the generic duplicate alert card is removed, and the old 100% Slayer calculator is an optional Full-meter progress link. The title is TURN OFF RNG METER, with the selected item and actual percentage. Existing config files, custom range values and persisted once-per-item latches are retained.

Supports all six Slayers, fourteen Dungeon floors, Experimentation Table RNG, Crystal Nucleus, Frozen Corpses and other named RNG-meter menus. Other meters default on. The generic path reads selected-item XP ratios from real RNG menus and explicitly named server totals; it never guesses hidden progress, drop costs or boosts. Unknown selections need an observed baseline/target. No added menu automation or new background polling. Corrections to a goal now compare the previous percentage against its previous denominator. Additional families need live verification; fixture checks do not establish live-server formatting.

Work/backups: /Users/sachinsoporie/DM-Releases/work/rng-goal-current.txt. Keep DM-Sky, UI redesign, Spotify/preferences and unrelated gameplay unchanged.

# Latest deployment — slayyyy only, 2026-12-23

The user requested installation of reviewed DM 0.33.8+26.3 in slayyyy. Installed candidate SHA-256: 882eb06f568924c4d3418205069c886b3ef4707b9ec9bd8e0a36d8b68eb53e6c. Minecraft was closed. Prior 0.33.7 jar is retained under slayyyy/minecraft/dm-backups/dm-0.33.8-ui-20261223-052741. All 2,975 config files and 31 other active mod jars matched their pre-install hashes; DM-Sky is unchanged. Mining, fih and fun and dungeons remain on 0.33.7. No Minecraft launch or in-game testing was performed. Earlier statements below saying all four are on 0.33.7 describe the pre-install state.

# Latest reviewed source candidate — 0.33.8+26.3

Claude implemented the compact centred settings UI; ChatGPT independently reviewed all changed files and tested real headless form input. The catalogue has 45 entries, not the 39 stated in Claude's original report. Source now uses the new sidebar/list library, responsive settings columns and explicit Move & resize. Spotify keeps draft Apply/Revert and optional Compare. Review fixes handle short-window subtitles, bold title width, colour preview bounds, linked slider synchronisation and hidden library row focus after manual scrolling.

Bundled Parallax is updated from 2026.12.1 to official 2026.12.3 for Minecraft 26.3. Cascade 2026.12.2 is already the latest published compatible version; no Cascade bytes changed. Public API signatures used by DM are unchanged, and the Parallax render-queue test passes. Full local build/portable checks pass with 514,461 behavior assertions; independent real-widget/input probe passes 14 checks. No native window, Hypixel or FPS testing.

All four LIVE instances still have normal production 0.33.7; this UI candidate has NOT been installed or published. Preserve Spotify auth/positions, per-instance settings, NoPo and separate DM-Sky. The pre-tracker rollback is intentional; do not restore retired trackers or private DRT. Review/report, baseline backups and candidate are in /Users/sachinsoporie/DM-Research/claude-ui-implementation-20261223-002306. Earlier sections below are historical.

# Current handoff —0.33.7+26.3

All four instances (Mining, slayyyy, fih and fun, dungeons) use normal production DM; earlier paragraphs saying slayyyy has the full private DRT integration are stale. Preserve settings/Spotify auth/DM-Sky and removed tracker features. Current fixes: stable tooltip SkyBlock identity through lore updates, immediate zoom reversal at width fit, shared thread-safe ArtworkRequestState with upload-failure retry, and configurable RNG min/max/crossing tolerance with draft Apply. Prior milestone latches do not re-arm on range edits. Default range retains prior behaviour; custom0 tolerance is strict. The UI overhaul is only a separate requested prompt, not implemented by this change. No live game/FPS testing.

# Latest Spotify refinement — 0.33.6+26.3

Mining deployment requested. Album palette now excludes neutral pixels from hue voting, derives single-hue shadows from the same hue, and keeps neutral covers neutral. Extraction remains on the artwork worker. Lyric selection keeps at most 350 ms after provider end/blank timestamps; actual new lines take priority. Original karaoke end remains unchanged, offsets are preserved. No Spotify polling/auth changes. Native behaviour/FPS remain untested.

# Latest music HUD update — 0.33.5+26.3

The customizable Glass music card is additive to the restored-base source.
Files: SpotifyGlass, SpotifyGlassStyle, SpotifyGlassLayout, SpotifyArtworkPalette;
SpotifyLook persists the immutable material alongside the existing layout.
SpotifyStudio uses direct Layout/Style/Lyrics tabs for Glass. Artwork selection
is now >=256px where available, with one worker-uploaded 256x256 texture and
worker-only colour extraction. No Spotify authentication/polling changes.

Cascade is a shared nested dependency; exact jar bytes match the copy in Athen
0.4.5/Ionic0.0.5. BSD and the supplied OFL font notice are bundled.
The active slayyyy build has full DRT; install a matching updated test build
from DM-Experiments rather than dropping the test feature during this update.
Keep nametag showName=false, size0.49, Spotify credentials, lyric settings and
all unrelated config/mods intact. Do not claim live/FPS testing.

# DM restored-base handoff

Current source: **0.33.4+26.3**, based on the verified original 0.33.2 backup,
not the mislabeled concurrent license-audit rebuild (that rebuild contains early
profit classes despite its version number). The user explicitly requested a
complete pre-tracker rollback, with ONLY these later additions retained:
Bazaar/craft flipper; item-price estimate/breakdown/panel; tooltip functionality
(including current wheel/zoom/pinned headers); right-click chat copy.

The original pre-tracker gameplay/UI source is restored. Price/flip tools are
standalone EconomyTools, ItemValueScreens, ItemValue/ItemValueTooltip, SkyData,
LastSold, CraftCost/CraftFlips/CraftFlipsPage and shared item/text helpers.
EconomyTools has no loot feed, profit HUD, tick recorder or session history.
Settings migrate read-only from dm-profit-trackers.json to dm-item-tools.json;
the old history file is left untouched. Unused Slayer/fishing drop-list fetches
are removed. No ProfitTrackers, four tracker classes, dashboard/DRT runtime,
ItemGainFeed, SlayerTimer/Sessions/Luck, ChestValue or tracker alert code remains.

The latest TooltipScroll/TooltipScrollState and tooltip mixin are retained.
Chat copy adds only its original-component/plain-text helper, read-only wrapped
chat-line accessor and right-click mixin to the baseline chat implementation.
The original seven-category UI and /dm + /currentsong command root are back.
Retained tools live under Tools, with chat copy under Chat. DM-Sky stays separate.

Current 0.37.7 source and jar are backed up, and all promotion/install reports
will be under /Users/sachinsoporie/DM-Releases/work/rollback-skyhanni-replacements-20261219-232808.
Use the original SkyHanni 9.9.0+26.3 from slayyyy's external dm-backups folder
when restoring the pre-replacement instance state; preserve its existing config.
The user's personal configs, Spotify connection, HUD positions and old histories
must remain untouched. Do not launch Minecraft or claim native/Hypixel/FPS tests.

Retain the audit notices/checks, but do not claim redistribution is fully cleared.
The 26.2 port is not prepared for this restored release; do not ship an older
compatibility patch without checking/rebuilding it. No GitHub push/publication.

# DM maintainer handoff

Current source: DM **0.33.2+26.3**, Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3. Mod ID stays `spotify_dm`; entrypoint is `dev.dm.spotify.SpotifyMod`.

## Scope and preferences

Enderman black-body investigation resolved 2026-12-18: user isolated Fat Cat pack. Its indexed Enderman eye overlay has alpha=255 for all 2048 pixels, including 2043 opaque black pixels. Pitchblack provides the white body but no eye override, so the lower Fat Cat pack supplies the separate eyes layer, masking body colour and hurt/death overlay. Runtime audit confirmed resolved body source Pitchblack, correct white pixels/hash, normal entity_cutout/useOverlay render type, white model tint and normal flash atlas values. Added a corrected `assets/minecraft/textures/entity/enderman/enderman_eyes.png` to slayyyy's Pitchblack: only black-pixel alpha becomes 0; all RGB, five purple eye pixels, 64x32 size and every existing pack file remain unchanged. Fat Cat ZIP and pack order untouched. Restored stable 0.33.1 renderer/source and removed temporary HurtFlashAudit and its hooks. Rebuild passed 70,769 checks and standard/portable packaging; all source/build inputs match the pre-audit snapshot. Installed stable jar matches original SHA256 e1b2828c29cd62ee0ea6ce587bdfce605dc6c4d0c56929b48113d108ea03df73. Diagnostic jar and marker archived outside mods; no diagnostic marker remains. Current running client still uses diagnostic until next restart, but F3+T can apply the eyes fix immediately. Private evidence/backup pointers: DM-Releases/work/enderman-eye-fix-current.txt and enderman-render-audit-current.txt. Live resource reload still needed to confirm the fix; do not claim it was visually tested. Keep the flash enabled, hot pink at 80%, and both death-hider settings false.

- Current targets for recent 26.3 updates are **slayyyy** and **26.2 Mining** (now running 26.3). Do not deploy to another instance without a request.
- Keep DM-Sky separate. Preserve Spotify credentials, NoPo behavior and saved HUD positions.
- Commands remain `/dm` and `/currentsong`; `/dmsky` belongs to DM-Sky.
- Do not reintroduce the Slayer notebook or copyable recap.
- Original local source is not a Git checkout; the publishing checkout is the user's dm-priv repository. Keep build outputs and configs out of Git.

## Slayer scan performance (0.33.2)

Spark profile of slayyyy (2026-12-19, Temurin 25.0.2, 5 min on Hypixel) put DM at ~2.8% and DM-Sky at ~1% of render-thread busy time; SkyHanni, NoammAddons and vanilla text/entity rendering dominate. The largest avoidable DM cost was `SlayerTargets.add` calling `Class.forName` for `foo.starred.<mod>.ducks.entity.generic.EntityDuck` on every read. Current Athen/Ionic moved it to `api.skyblock.entity.duck.EntityDuck`, so the lookup always failed and fell back to `nearbyLines`. 0.33.2 resolves it once per source at initialize and precompiles the timer pattern; behaviour is unchanged (still the fallback). Switching to the new API path would change boss HUD lines and was not done. Build passed 70,773 checks; not installed or tested in game at time of writing. Pre-edit source and 0.33.1 jars: path in DM-Releases/work/slayer-scan-perf-current.txt.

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

## Completed restoration

Canonical source and the restored 26.3 jar are 0.33.3, based on 0.33.2 with
only the user's explicit later exceptions. Build passed 72,289 headless checks
and source/notice, mixin and portable packaging checks. Export:
/Users/sachinsoporie/DM-Releases/0.33.3/dm-0.33.3+26.3.jar
Installed in slayyyy with Minecraft closed. Original SkyHanni 9.9.0 restored
from the same-instance backup. Dependencies were checked including root
Hypixel Mod API 1.0.3 and Render Chest 2.0 bundled inside SkyHanni.
All 4,240 config files and 29 other mod jars were preserved unchanged. DM-Sky
and resource packs are untouched. Old tracker histories stay on disk and are
not loaded by DM. The 0.37.7 project source and installed jar are backed up
in the rollback work directory and the instance's dm-backups.
The optional whole build-directory archive rename stalled and was interrupted;
older ignored build outputs remain beside the new 0.33.3 jars. This did not
affect installed mods or source. No background cleanup operation remains.
No client launch/native/Hypixel/FPS test, GitHub push or publication occurred.

## Item price visibility fix (0.33.4)

The user turned the library's item-price module Off, but it controlled only
valueTooltip while valuePanel stayed true. The HUD editor's switch controlled
a different flag, and the sample preview ignored both. EconomyTools now has
itemValuesEnabled as the shared module master, with dynamic gates for tooltip
and side-panel rendering. Both library/editor bind the same enabled/toggle
methods. Display has distinct side-panel and tooltip switches. Preview draw
returns before accessing font/renderer when side-panel visibility is off.
Decode migrates older files lacking the master from their old valueTooltip
module state, preserving subordinate settings and placement/size. Explicit
new master values keep independent per-display preferences. Bazaar flips and
all removed tracker classes remain unaffected. Added visibility combinations,
actual library/editor supplier wiring, disabled-preview draw and migration
regressions. Installation and validation are recorded after the build.

0.33.4 validation: 72,315 behavior checks and source/notice, mixin and portable
packaging checks passed. Export ready at
/Users/sachinsoporie/DM-Releases/0.33.4/dm-0.33.4+26.3.jar
Installed and hash-verified in slayyyy after the user closed Minecraft.
Previous 0.33.3 is backed up at /Users/sachinsoporie/Library/Application Support/PrismLauncher/instances/slayyyy/minecraft/dm-backups/item-value-toggle-0.33.4-20261219-235925/dm-0.33.3+26.3.jar.
All 4,249 config files and 30 other mod jars are unchanged.
No other instance was modified; no client/native/Hypixel test was run.
The saved config currently has valueTooltip=false and valuePanel=true; the
new decode maps that old disabled module state to master Off automatically.
Private backup/build/verification reports: the directory pointed to by
/Users/sachinsoporie/DM-Releases/work/item-value-toggle-current.txt.
