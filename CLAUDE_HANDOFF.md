# DM maintainer handoff

Current source: DM **0.30.0+26.3**, Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3. Mod ID stays `spotify_dm`; entrypoint is `dev.dm.spotify.SpotifyMod`.

## Scope and preferences

- Latest installation is **slayyyy only**. Do not deploy to another instance without a request.
- Keep DM-Sky separate. Preserve Spotify credentials, NoPo behavior and saved HUD positions.
- Commands remain `/dm` and `/currentsong`; `/dmsky` belongs to DM-Sky.
- Do not reintroduce the Slayer notebook or copyable recap.
- Original local source is not a Git checkout; the publishing checkout is the user's dm-priv repository. Keep build outputs and configs out of Git.

## RNG milestone alert

`RngMilestoneAlerts` integrates the existing pre-filter server-message channel and the shared SlayerHud profile/selection snapshot. `RngMilestoneState` holds per-profile/floor-or-boss/item latches; `RngMeterReading` parses actual selected-item menu lore, excluding player inventory. `RngMeterGoals` contains fallback goals from NEU. `RngMilestoneSound` uses an independent cached audio clip or game fallback.

Band 69.9–70.1%; measured crossing up to70.5%; no initial catch-up outside the band. Genuine drops/resets re-arm; jitter, reopen and restart do not. Name/UUID aliases preserve latches during initial profile resolution. Cached values cannot overwrite an existing saved live reading.

Raw Slayer stored-XP updates work with saved selections even if the HUD selection cache is absent. Dungeon score increments once per completed result table, with S/S+ rank gating and duplicate protection. It requires a known initial reading and is an estimate between authoritative menu reads. No hidden queries or automatic menu opening.

Config: `dm-rng-alert.json`; progress/latches: `dm-rng-progress.json`. Saves are batched/atomic on a worker. No additional scans, mixins, runtime network calls or gameplay actions. Rendering is one cached image plus text/fills, only while alerting; it draws above menus without input hooks. Text sits above the cat's face, with no title backing strip. Existing web meme is used unedited; generated image was discarded. Asset attribution is bundled.

## Island command bindings

CommandBinding adds an immutable `islands` set; missing/null means Any for legacy JSON. CommandIsland has 24 server IDs and pure scope/overlap helpers. CommandIslandContext performs a cached input-time lookup using observed locraw, optional SkyBlockAPI/Athen/SkyHanni location, then unambiguous known sidebar areas. No queries, polling or scans. Unknown scope remains restricted. Existing keyboard/mouse engine and typing/hold guards remain. Same key allowed on disjoint islands only; overlapping scopes rejected. Editor uses a multi-select child page; changes remain a draft until Save binding. Module defaults and live keybind configs remain unchanged.

## Eman helper

Preserve 0.29.5 activation gating: wolf-death server sound at the recognized pitch, near the player, main-hand Rag, own active T4 first laser, linked to a charge or recent manual use. No timer success fallback or raw hidden Strength-stat claim; 0.29.6 adds a menu-visible banner/edge pulse/chime; all other prompts remain brief. No automated swapping or shooting.

## Build and release

`./gradlew build checkFriendJar` runs behavior and packaging checks. `friendJar` is the portable export; release assets are renamed to `dm-VERSION.jar`. Preserve nested library licenses and `META-INF/dm-source.zip`; the adapted Sven implementation has corresponding upstream source in `research/caribou-sven/upstream`.

Local verification artifacts and backups are excluded from publishing. Latest private verification is `research/rng70/`; it includes source/jar backup location, build/native logs, screenshots and install report. Do not claim live Hypixel testing or measured FPS from local tests.
