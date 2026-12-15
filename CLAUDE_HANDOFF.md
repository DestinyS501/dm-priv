# DM maintainer handoff

Current source: DM **0.32.0+26.3**, Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3. Mod ID stays `spotify_dm`; entrypoint is `dev.dm.spotify.SpotifyMod`.

## Scope and preferences

- Latest installation is **slayyyy only**. Do not deploy to another instance without a request.
- Keep DM-Sky separate. Preserve Spotify credentials, NoPo behavior and saved HUD positions.
- Commands remain `/dm` and `/currentsong`; `/dmsky` belongs to DM-Sky.
- Do not reintroduce the Slayer notebook or copyable recap.
- Original local source is not a Git checkout; the publishing checkout is the user's dm-priv repository. Keep build outputs and configs out of Git.

## Native Feature Library (0.32.0)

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

## Eman helper

Only the independent Rag confirmation banner keeps 0.29.5 activation gating: wolf-death server sound at the recognized pitch, near the player, main-hand Rag, own active T4 first laser, linked to a charge or recent manual use. No timer success fallback or raw hidden Strength-stat claim; 0.29.6 adds a menu-visible banner/edge pulse/chime; all action prompts remain brief, use larger red defaults and selected BDcraft lettering, and draw over menus. The main sequence follows the laser clock regardless of missing, delayed or cancelled Rag signals. No automated swapping or shooting.

## Party Spotify and rare-drop audio

`ChatLogic.partyTrigger` accepts any sender in anchored raw party chat; no guild/public triggers. Each local DM installation replies with its own song only when sharing is enabled. Existing 5-second cooldown, pending guard and PartyReplyQueue stay intact. No credential changes.

`SkyHanniRareDropMixin` optionally injects AFTER the actual title call inside the exact `SkyHanniItemTracker.handlePossibleRareDrop-0mM9I0c(String,int,boolean)` descriptor. This follows SkyHanni's title enable/value threshold, the same source NoPo observes. `@Pseudo`, `require=0`, no external-mod types in the handler; missing/changed hooks should do nothing. Verified against installed SkyHanni 9.8.0 bytecode, not a runtime transformation. Do not substitute broad wildcard injections or raw generic RARE DROP chat matches.

`RareDropSounds` settings: `config/dm-drop-sounds.json`; media: `config/dm-drop-sounds/`. `RareDropGate` suppresses duplicate tracker alerts for one item for 750 ms (bounded to 32 entries). `RareDropAudio` has its own worker/cached Clip, never interrupts lantern/Rag audio. `WispAudioFiles` now accepts an optional destination folder; existing lantern paths and behavior are unchanged. Imported media is capped at 5 s / source size 20 MB. No custom audio is bundled or selected by default.

Local validation: 7,659 headless behavior checks, build, mixin packaging and portable dependency checks. The new UI/menu rendering, device playback and Hypixel events have NOT been run. No Minecraft client was launched. Research, backup path and install verification: `research/title-audio-0.31/`. Noamm font hook was intentionally not changed; the earlier friend's crash was the known Noamm 1.3.5 signature mismatch, and the local instance uses 1.3.7.

## Dual-version release preparation

0.32.0 release assets include matching portable 26.2 and 26.3 jars plus SHA256SUMS.txt. The port is built in a separate source copy using compat/minecraft-26.2.patch and matching 26.2 dependencies; no 26.2 instance was changed. The SkyHanni rare-drop hook descriptor also matches installed 9.5.0 for 26.2. Noamm 1.3.5's old incompatibility was not changed; recommend matching 1.3.7. Keep local deployment to slayyyy unless requested otherwise.

## Build and release

`./gradlew build checkFriendJar` runs behavior and packaging checks. `friendJar` is the portable export; release assets are renamed to `dm-VERSION.jar`. Preserve nested library licenses and `META-INF/dm-source.zip`; the adapted Sven implementation has corresponding upstream source in `research/caribou-sven/upstream`.

Local verification artifacts and backups are excluded from publishing. Latest private verification is `research/rng70/`; it includes source/jar backup location, build/native logs, screenshots and install report. Do not claim live Hypixel testing or measured FPS from local tests.
