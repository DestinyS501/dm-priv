# DM 0.25.3+26.3

On a fresh install, optional DM modules are off. Turn on the features you want in `/dm`. Action buttons such as Copy coordinates and Current song run when you select them. DM keeps saved settings, including the previous Spotify HUD and party sharing behavior for accounts linked before this update.

DM bundles Parallax for world overlays. Install Fabric Language Kotlin alongside Fabric API. Athen and Ionic remain optional for target integration. The Parallax license is included in the jar.

Client-only Fabric mod for **Minecraft 26.3**, Java 25, Fabric Loader 0.20.1+ and Fabric API. Installed into Fishing only. The 26.2 project and other instances remain separate. DM-Sky remains an independent mod.

## Start here

`/dm` opens one settings screen: a category sidebar (Mining, Hollows, Slayer, Fishing, HUDs, Spotify, Chat, Tools, Other mods) with search, one row per setting, and a live miniature preview for HUD elements. Every deeper page (feature settings, HUD editors, colour pickers, reminders, RNG goal, M7 target, Spotify connection) opens inside the same "docked studio": category navigation on the left, Back and a breadcrumb at the top, a workspace in the middle and contextual controls on the right. Back or Escape returns to the exact page you came from with its category, scroll and selection kept. HUD editors draw the real HUD on a preview of the game screen (DM's own grassy-mountain backdrop, vanilla hotbar and crosshair); drag it to move, scroll to resize, or use **Full size** to edit at 1:1. Narrow windows and high GUI scales collapse the navigation into a menu (≡) and let the controls panel hide. The interface accent is hot pink (#FF2EB2); HUD colours and gradients always stay your own. DM registers only `/dm` and `/currentsong`. All settings and actions are available in the menu; `/dmsky` remains owned by the separate sky mod. HUD positions, colours, Spotify credentials and other mods' settings remain intact.

| Tool | Menu | Behavior |
|---|---|---|
| Will-o'-wisp reminder | `DM → Mining → Will-o'-wisp reminder` | One background-free expiry title for the last in-range wisp. Reads server ArmorStand countdown labels and server age, including the mineshaft-wide buff. Replacement, range changes, early chunk unloads and world changes are handled without an expiry warning. Default size matches SCT medium at Mining's GUI scale 2; move, smooth resize, colour, subtitle, duration and preview controls. Optional loud original bonk on expiry, with independent volume, mute and preview controls. No automatic placement. |
| T5 Sven solver | `DM → Slayer → T5 Sven solver` | Optional CaribouStonks-derived possessed Alpha Chief guidance. Highlights visible Sven, then follows the floating boss tag and SOUL packet evidence during possession, excluding stunned chiefs. Model outline, centre tracer, colour and width controls. Your own T5 quest only; no automatic actions. Named-entity discovery and bounded retries; no recurring full-world scan. |
| Fishing helper | `DM → Fishing → Fishing helper` | Own-bobber bite pull, auto recast, bounded missing-bobber recovery and optional Hyperion/Wither Blade, Fire Veil, Soul Whip or Flaming Flay use after your catch. Restores rod/view on completion or failure; respects manual control, menus, focus and the normal Minecraft/NoPo right-click path. Imports Ionic settings and disables Ionic Auto fish when DM takes over. |
| Rare sea-creature pulse | `DM → Fishing → Rare sea-creature pulse` | Optional narrow, vibrant screen-edge pulse following RFU's actual rare-title display. Cyan for water, orange for lava. Adjustable duration, brightness and width, with water/lava previews. Preserves RFU's title, subtitle, timing and sound. No extra title, sound, chat messages or world scans. |
| Chat groups | `DM → Chat → Chat groups` | Optional All, Global, Party, Guild, Private, Co-op and System tabs above the chat input, with unread counts. Toggle tabs individually. Hidden groups remain in the shared vanilla history. All is always available. Optional Hypixel-only routing sends normal typed text to the selected Party/Guild/Co-op/Private channel; private uses the latest known conversation for this connection and shows its recipient on the tab. Slash commands retain their destination. No recipient or excess length blocks sending and keeps the draft. |
| Chat compacting | `DM → Chat → Chat compacting` | Optional exact repeated-message stacks with grey counters, consecutive-only or nonconsecutive matching, and a 5–600 s repeat window. Bounded by vanilla history. Different links, hovers, styles, sources or tags are kept separate. Already-counted messages and signed player messages are untouched. |
| Chat highlights | `DM → Chat → Chat highlights` | Optional coloured backing for your username and up to 32 literal words/phrases. Colour, opacity, case, whole-word matching and a rate-limited local ping. Sender headers and outgoing private messages do not create name alerts. Original chat text, hover cards and links are preserved. |
| Fire Veil display | `DM → Tools → Fire Veil display` | Optional IQ-style 3.5-block circle or one-block-high wireframe wall, colour/opacity/line width, optional through-wall rendering and nearby matching-flame cleanup. A small plain-text five-second timer has no background and can be moved/scaled under HUDs. |
| Ragnarok Axe cooldown | `DM → HUDs → Ragnarok Axe cooldown` | Optional 20-second countdown with progress bar and READY state. Starts on your server casting/ability cue, ignores duplicate casting lines and keeps counting after cancellation. Drag/scroll in Edit; background and READY visibility are optional. No world scans or tick polling. Hidden until the first confirmed use this connection. |
| Command keybinds | `DM → Tools → Command keybinds` | Empty, off by default. Add named commands, capture a keyboard/mouse key with optional Shift/Ctrl/Alt/Cmd modifiers, choose game/inventory contexts and save. One command per physical press; no repeat while held. |
| Scale Me | `DM → Tools → Scale Me` | Optional local-player visual size from 25–300%, with a smooth 1% slider, 100% reset and third-person own-name option. The name anchor follows the resized model and crouching pose while its font remains readable. The inventory portrait uses its normal fitted scale and omits the forced world nametag; the world behind the menu keeps your selected scale. Other players, entity attributes, hitbox, eye height, reach and movement are unchanged. Saved in `dm-scale-me.json`; off by default. |
| Personal reminders | `DM → Tools → Personal reminders` | Add/cancel up to six reminders, with duration and label fields and quick presets. |
| Quick reminder | `DM → Tools → Personal reminders` | Durations accept seconds, `30s`, `5m`, `1h30m`, up to 24h. |
| Copy current coordinates | `DM → Tools → Copy coordinates` | Copies block coordinates locally. Sends no server/party message. |
| Trevor rarity title | `DM → Mining → Trevor rarity title` | Shows the uppercase rarity with a half-sized location subtitle below it, using each part’s original chat colour for two seconds, with the enlarged Focus lock animation. Closing corner brackets fade out, the title holds, then lifts and fades. Drag/scroll to position and size it; the editor has an enabled toggle and Replay Focus lock. |
| Mineshaft corpse labels | `DM → Mining → Corpse labels` | Bold coloured Lapis, Tungsten, Umber and Vanguard tags with a dark background and a matching corpse outline and light fill. Visible through walls by default. Settings include label size, background, outline, fill opacity, wall visibility and optional distance. Only server-loaded corpse entities can be shown. |
| Crystal Hollows landmarks | `DM → Hollows` | Loaded terrain patterns with NPC and visited-area backup. Bold, dark-backed, coloured labels and outlines visible through terrain. Scan and through-wall toggles, rescan, individual landmark toggles, size and range. |

The current jar is named `dm-0.24.2+26.2.jar`. All of the main DM tools share that one mod. DM-Sky remains separate. Older DM jars are archived outside `mods` under the instance's `dm-backups` folder.

### Crystal Hollows landmarks

Enable the feature in /dm for use in Crystal Hollows. `DM → Hollows` opens **Hollows** in `/dm`. The page includes Loaded terrain scan and Through walls toggles, a Rescan button, scan progress, records, visited regions and a Clear button. Settings save in `dm-structures.json`; records stay in memory and clear on world changes, leaving Crystal Hollows or a changed lobby identifier.

Records combine received terrain with in-person observations:

- **(scan)**: vertical block signatures in already received chunks identify King, Queen, Divan, Precursor City, Jungle Temple, Khazad-dûm, Dragon's Lair and two Corleone room variants. Jasper clusters outside the Nucleus create Fairy Grotto points. Corleone scan labels say **(room)**; they do not confirm a living boss. Offsets are based on observed patterns and still need live validation.
- **NPC seen in person**: a landmark NPC's name tag (King Yolkar, Kalhuiki Door Guardian, Professor Robot, Keepers, Bal, Queen's Guard, Boss Corleone, Golden Dragon) within 64 blocks with a clear line of sight. Its own position is recorded.
- **(area)**: the sidebar names a landmark area you are standing in. This is where you stood, not a measured entrance.
- **(heard)**: personal `[NPC] Name:` dialogue. Recorded without coordinates, because dialogue can arrive from a distance. A later in-person sighting adds the position.
- **Fixed**: the Crystal Nucleus at its publicly known 513, 106, 513.
- **Regions** (Jungle, Mithril Deposits, Goblin Holdout, Precursor Remnants, Magma Fields) are listed as visited and never get a point marker.

Use **Through walls** in `/dm` → Hollows to show labels and outlines through terrain. Existing saved depth and scanning preferences are respected. NPC sightings refine matching scan waypoints instead of creating duplicates; scanning never replaces a confirmed NPC position. Visited areas and heard-only dialogue remain available if a pattern is absent or changes.

Scanning starts once the Crystal Hollows island is recognized, including terrain that arrived before recognition. New received chunks are queued automatically; completed chunks are not polled repeatedly. A world/lobby change clears discoveries and queued work. **Rescan** checks currently loaded terrain again without erasing stronger NPC sightings; **Clear** resets the survey and restarts scanning. The queue is bounded, skips sections without rare anchor blocks, and uses up to 2,048 block reads, eight chunk jobs and a soft 0.35 ms target per client tick. It yields on the client thread and does not read mutable chunks from worker threads. There are no chunk requests, extra server packets or distance readouts. It cannot find structures in terrain the server has not sent. Client-side execution does not establish Hypixel approval or undetectability.

Nine signature variants were checked against the supplied Nebulune 0.3.5 jar, while matching, scheduling and evidence fusion were implemented independently. See `research/hollows-hybrid-0.21.3/`. The older two-detector implementation remains archived in `research/crystal-structures/retired-block-scan`.


`DM → Spotify → Song HUD` includes a dark background behind the tag and song title, enabled at 75% opacity. Its toggle and opacity slider are above the font settings. The background follows the title's width, position and scale while keeping the existing centring behaviour.

### Spotify HUD presets

DM → Spotify → Song HUD (or HUDs → Spotify song → Edit) opens the Spotify editor.

- **Classic** is the original `[Spotify] title` line and remains the default; existing saved HUDs load as Classic with the same position, size, font, background and tag colours.
- **Compact** and **Detailed** are opt-in cards with square album artwork, separate song and artist lines and a slim progress bar (Detailed also shows elapsed/total time). The progress fill uses your tag colours/gradient.
- Edits are a draft until **Apply**; **Revert** returns to the saved HUD, and leaving with unsaved changes asks first. **Compare** shows the saved HUD (Before) and the edit (After) side by side.
- Fonts: Apple Chancery (DM's bundled font) or Minecraft.
- Data comes from the same currently-playing response DM already polls every 5 s; no new Spotify permission is requested. Progress is estimated between polls while playing and clamped to the track length, so seeks show up within about 5 s. Artwork is downloaded only from Spotify's image CDN (`i.scdn.co`, HTTPS, no credentials), off the game thread, kept as one 64×64 texture and replaced when the track changes; without artwork a plain tile in your tag colour is shown. Nothing is shown when paused or when Spotify plays something other than a song, as before. Playback controls are not included.

Party `!cl` identifies your own sender using your live, UUID-matched server player profile. This handles a renamed account whose Prism session still contains its previous username. Other players' triggers, overlays and other servers remain ignored. The existing Spotify HUD visibility, credentials and positions are preserved.

The song reply waits for a two-second gap after your trigger and any later outgoing chat/command. There is only one pending reply; it is removed before sending and is cancelled on a connection/server change or after 12 seconds. Repeated triggers do not create additional queued replies, and server rejections do not trigger an automatic resend. This spaces the original `!cl` message and its reply; it does not bypass server chat restrictions.

Personal reminders use **real elapsed time**, continue across menus/world changes and reset when Minecraft closes. They are manual reminders, not server-aware ability cooldowns. When ready, they show a short native Minecraft notification; simultaneous completions are combined. No reminder history is stored.


## Inventory HUD

`DM → Tools → Inventory HUD` or **Tools → Inventory HUD…** opens the settings. Once enabled, the live, read-only grid shows the main 27 slots in their normal order. The vanilla hotbar is omitted by default; **Hotbar: Shown** appends it as an optional separate row (or three rows in vertical layout).

- Horizontal (9 columns) or vertical (3 columns), normal or compact spacing.
- Minecraft-rendered items with optional native stack counts, durability bars and cooldown details. Resource-pack item appearances continue to use the normal renderer.
- Smooth rounded panel with anti-aliased corners and a subtle dark gradient, with subtle rounded outlines marking every slot, including empty slots. Adjustable background opacity includes a completely clear background.
- **Move & resize…** / `DM → HUDs → Inventory → Edit`: drag the grid, scroll with fractional movement, use the size slider or enter an exact percentage (50–300%). A centre button and position/size reset are available. Oversized grids fit within the screen.
- `DM → Tools → Inventory HUD` and `DM → Tools → Inventory HUD` toggle it. Position, size and options save separately in `dm-inventory-hud.json`.

It hides with F1, while spectating and while other screens are open. Its own editor previews the inventory; if no items are present it labels the sample items explicitly. Drawing reads only the selected 27/36 inventory slots and uses the existing item renderer; it adds no tick handler, packet listener, entity/world scan or item action. The rounded panel uses a small static native nine-slice sprite, with no runtime rasterization, blur pass or new rendering dependency. A visible item HUD adds rendering work; live FPS impact has not been measured.

### Image overlay

Use `DM → Tools → Inventory image` or **Inventory HUD → Image overlay…**. Drop PNG/JPG/JPEG files into `config/dm-inventory/images` (open it with `DM → Tools → Inventory image → Open image folder`), click **Reload files**, and choose with Previous/Next. The filename can be anything. Source PNG transparency is preserved; the image layer has its own opacity slider, separate from the panel background. **Whole image** keeps the full artwork centred; **Crop to fill** fills the panel without stretching it. The layer is clipped to the rounded panel and stays behind item icons, counts and grid lines. **Preview on HUD…** opens the existing move/size editor. Overlay On/Off and Clear image are separate controls.

`DM → Tools → Inventory image → Reload files` rereads a replaced file. Images load only at startup or on explicit selection/reload or layout changes; there is no folder polling. Decode, resize and rounded clipping run on a background worker with at most one pending request; one cached, smoothly filtered texture is uploaded on the client thread. Opacity changes do not rebake the image. Invalid input keeps the previous valid image and shows a status. Files are limited to 32 MB / 40 million source pixels, decoded down to a maximum 2048-pixel side and baked to four pixels per HUD unit. Source files are never modified. DM-Sky's folders, selection and settings are independent.

The previous inventory-space warning and temporary return spot remain removed. This HUD does not alert about space or track locations.

## Slayer

The Slayer tab links the existing Columns progress HUD, RNG goal page, spawn/cocoon title, highlights, spawn marker and installed Ionic Slayer settings.

- `DM → Slayer → Progress HUD`: movable, continuously resizable background-free XP/RNG/kills-per-hour/ETA columns and the existing chat filter. NoPo and rare-drop messages are preserved.
- `DM → Slayer → RNG goal`: remaining selected-item XP, estimated bosses left and meter ETA. Estimates use observed stored-XP gains and confirmed kills, require three readings, and become unavailable after reset/inactivity. They estimate meter completion, not random-drop timing. `DM → Slayer → RNG goal → RNG ready notice` controls a one-time observed meter-ready notice.
- `DM → Slayer → Boss title`: move/resize Minecraft Bold **BOSS SPAWNED** and **COCOON**. Cocoon colour has its own picker. Titles have no boss-name subtitle. Early detection uses your observed quest progress/phase transition; personal chat is the fallback. A late confirmation does not prolong an earlier title.
- `DM → Slayer → Highlights`: boss/miniboss/demon outlines, optional translucent fill, centre tracer, colours/opacity/width and an optional boss HUD. Uses installed Athen/Ionic target information and Parallax. Existing highlights can be explicitly switched to DM via the existing **Use DM highlights** action; installing an update does not invoke that action.
- `DM → Slayer → Spawn ring and beacon`: automatic spawn ring and short beacon; style/colour/opacity/size/depth controls. The Try the spawn marker action previews it; the Enabled control toggles it.
- Boss title and spawn marker each have their own display time (defaults 1.5 s and 3 s, adjustable 0.5–10 s in `/dm` → Slayer). Every new boss gets a fresh, full-length display; duplicate spawn confirmations never restart or extend it. Identifying the boss entity confirms the marker instead of fading it. The marker is still removed when the boss dies, the quest ends, you cocoon it, or you change world.
- `DM → Slayer → Ionic Slayer helpers`: controls the installed Ionic Slayer modules through their own saved settings. No automatic item-use helper is enabled by installing DM.

Spawn-location inference conservatively combines your own quest transition, nearby recent mob-death evidence, multiple incoming particle families and installed owned-boss confirmation. Hidden particle rendering does not by itself prevent packet detection. Ambiguous/crowded spawns may delay or suppress the marker; particles do not directly identify ownership. Markers expire and clear on completion, failure, cocoon and world/profile changes.

During Blaze splits, the invisible or distant parked main boss has no DM highlight/tracer. Split demons retain theirs; the returning main boss snaps to its current location instead of drawing through its old parking position. Invalid/oversized bounds are rejected.

**Slayer notebook, session history, personal-best notebook, rare-drop notes and copyable recap remain removed.** No replacement session recorder is included.

## Spotify and reminders

- `DM → Spotify → Link Spotify`, `DM → Spotify → Connection status`, `DM → Spotify → Unlink Spotify`: Spotify connection management. The Link screen accepts your developer app Client ID; existing saved credentials are reused.
- `/currentsong`: local song; your own `!cl` in party chat shares it. The trigger accepts rank/colour formatting and cosmetic symbols after your exact username (including the logged `●` badge). It reads the original incoming party packet on the client thread before display filtering/rewriting, so hidden/collapsed chat cannot swallow the trigger. Only your own exact `!cl` command on Hypixel is accepted; other senders, channels, quoted messages, extra body text and action-bar packets are ignored. A five-second share cooldown and pending-request gate prevent duplicate replies. Spotify requests still run off the game thread and reuse the existing cache/connection checks. Updating does not require relinking.
- `DM → Spotify → Song HUD`: song-name HUD with draggable position, axis centre locks, crisp size adjustment, font choice and tag colour/gradient editor.
- `DM → Tools → Rogue Sword status`: current Rogue Sword detection/expiry estimate. Existing reminder in The End uses received ability evidence and the server-tick estimate; the new manual reminders do not replace it.

The Spotify and HUDs categories open the song editor; Other mods opens the separate `/dmsky` settings. DM has no sky mixin. The resource pack retains its block textures. All DM cat/Maxwell mob overrides and the fishbone Halberd override remain removed.

## Retained dungeon behavior

M7 P5 arrow-hit summaries retain total arrows, one-second splits and first-hit delay. The qualifying arrow-hit-player sound does not identify shooter or victim: the first event selects the live dragon nearest your aim within 40 degrees, then locks it. `DM → Tools → M7 arrow target` overrides one target; Automatic aim selection restores aim-based targeting. Timing starts at received dragon entity spawn, the existing damageability proxy. Entity health/death stops counting; unload alone does not fabricate a death summary. World changes clear tracking. Noamm's detector is optional, with the existing arena-position fallback.

Previously removed dungeon priority boxes/timers/alerts, party HUD, estimated run HUD, Storm summary, split HUD, recap/PB and diagnostic recording remain absent.

## Performance and compatibility

The cleanup shares one sidebar snapshot per client tick/incoming sidebar change and shares target snapshots among consumers. With the installed ownership APIs, DM avoids its old redundant full-world armour-stand fallback scan. HUD text formatting is capped at 10Hz and formatting patterns are cached.

Personal reminders add no world-entity scan, network poll, inventory check, renderer or permanent overlay. At most six reminder deadlines are checked per client tick. Reminder-screen strings refresh twice per second only while open. The inventory-space warning and return-spot feature, including their menus and commands, have been removed at the user’s request.

Configuration files are separate: `dm-inventory-hud.json`, `dm-goals.json`, `dm-slayer.json`, `dm-slayer-title.json`, `dm-slayer-visuals.json`, `dm-slayer-spawn-marker.json`, `spotify-dm.json`, `spotify-dm-hud.json`, `spotify-dm-tag.json`. The old `dm-tools.json` is no longer read or written. NoPo and other mods' preferences are not changed.

## Build and verification

With Java 25, run `./gradlew --offline clean build`. The build runs the standalone behavior checks and verifies that only declared mixins occupy the mixin package. The release is `build/libs/dm-0.21.3+26.2.jar`.

Current behavior checks cover retained Spotify/chat/arrow/Slayer behavior plus reminder parsing/cancellation/expiry/capacity/clock wrap and inventory-grid slot order/bounds across layouts, scales and resolutions. The prior local Minecraft fixture exercised reminders, menus, commands and the existing HUD/standalone sky links. The removed inventory and return-spot features are present only in historical verification artifacts. Fixtures are archived under `previews/` and excluded from release jars.

Research and installation verification are in `research/general-qol/`. These are **local tests**, not live Hypixel encounter or FPS benchmarks. Live server timing, crowded fights, busy dungeon rendering and real FPS/frame-time effects still require in-game observation. No zero-FPS-impact guarantee is claimed.

### Chat emoji

Open **/dm → Tools → Chat emoji** and turn on **Show emoji** to render shortcodes. Use the picker to copy a shortcode such as `:heart:`, then paste it into chat. DM shows matching symbols locally in supported game chat. The picker includes a display toggle. When NoPo is installed, it handles emoji display.

### Chat GIFs

Turn on **/dm → Tools → Chat GIFs**, then open Minecraft chat and click **GIF**. Favorites show still thumbnails as they come into view and animate on hover when the source provides a readable GIF. Clicking a tile inserts the link into the current chat draft. Right-click removes it from Favorites.

Use **Import** to add links copied to the clipboard, or put a list in `config/dm-gifs/import.txt` and use **Import file**. **Export** copies your Favorites and writes `config/dm-gifs/favorites-export.txt`. Supported game chat also shows a **[GIF]** hover chip next to recognized URLs. Server link filters, expired Discord attachments, and media hosts still determine what is available. Some provider pages expose only a still image. GIFs are opt-in and DM contacts supported media hosts to fetch previews.

### Spotify playback

Use **/dm → Spotify → Next song → Skip** to advance playback on your active Spotify device. Spotify Premium is required. Reconnect through Link Spotify once to grant playback permission if you linked before 0.22.5.

To skip from gameplay, assign **Next Spotify Song** under **Options → Controls → Key Binds → DM Spotify**. It starts unassigned.

### Standalone Mineshaft detection (0.22.9)

Corpse labels use the optional installed Hypixel Mod API location event first, with BlackAddons/sidebar fallback. Singular/plural Mineshaft names and different sidebar icons are accepted. BlackAddons, Athen and Ionic are not required for corpse labels; Parallax remains bundled. The settings page shows current Mineshaft recognition and detected corpse count. Location events are scoped to the play connection and current world, with a five-second handoff allowance for events arriving before the world. Disconnects and stale-world records clear the cache. Existing settings and Scale Me are unchanged.

### Command keybinds (0.22.10)

Restart the instance, open `/dm` → Tools → Command keybinds, enable its title switch, then Add binding. Enter one command (slash optional), choose a key or mouse button, and Save binding. Hold a modifier while capturing to save that combination. Each entry can be enabled, edited or deleted. State is stored separately in each instance's `config/dm-command-keybinds.json`. No NoFrills/Athen bindings are automatically imported or changed.

Contexts are In game, Inventories, or In game + inventories. Chat, other menus and focused vanilla text fields are excluded. Hypixel only is an explicit per-binding option, on by default. Plain keys can also match while a modifier is held; the most specific enabled combination wins. Overlapping duplicate combinations are rejected during editing; at most one command is dispatched even if the file contains duplicates. DM consumes input when a binding runs, so the key's normal action is not performed. Disable old command-keybind features when you finish recreating their bindings.

Commands use the normal game/Fabric command path, including client commands. Holding a key, OS repeat events and duplicate press events cannot repeat a command; there is no delayed queue or multi-command sequence. Input is indexed by key and settings are cached. No world scan, additional render pass or per-frame binding scan is added.

## Single-file friend export (0.24.2)

Build with `./gradlew build checkFriendJar`. The export is `build/libs/dm-0.24.2+26.2-friend.jar`: DM plus nested Fabric API 0.161.0+26.2, Fabric Language Kotlin 1.14.2+Kotlin 2.4.21 and Parallax. Their original nested jars and licenses are preserved. It contains no settings, Spotify credentials, personal images, bindings or test helpers. DM-Sky stays separate.

Your friend needs Minecraft 26.2, Java 25 and Fabric Loader 0.19.5 or newer. Put the friend jar in that instance's `mods` folder, replacing any older DM jar. Existing API/Kotlin installations can remain; Fabric selects compatible nested versions. Do not install both regular DM and the friend export together. Open `/dm` and enable the desired features; the Ragnarok Axe timer is under HUDs and Tools. Click Edit to position/resize it.

The timer is a monotonic 20-second estimate, following the installed SkyHanni base cooldown and server action-bar casting signals. It also accepts named ability confirmations and corrects an own recent, still-held Ragnarok attempt from a server cooldown-denial message. It does not infer success from right-click alone. It is not a measurement of server TPS; live Hypixel behavior remains to be verified.

### Chat implementation and compatibility

The chat tools use Minecraft's renderer, native message wrapping, click/hover handling and a shared 100-message history. Only the display queue is filtered, so changing groups does not discard messages received in hidden groups. A small metadata cache follows the same history limit. Matching/classification occurs on message arrival or a settings change; no world scans or per-tick polling. All three features and channel sending are off by default, saved in `dm-chat.json`. They add no commands.

NoPo configurations are not modified. Already-counted incoming lines are left alone. Avoid enabling two mods' compactors or channel filters simultaneously; BlackAddons is optional and none of its rendering dependencies or backend services are copied into DM. DM's own local notices remain visible in every tab. Disabling tabs restores the entire retained chat display. No private conversation partner or chat archive is saved by this feature.

### Fire Veil (0.23.1)

Enable in `/dm` → Tools → Fire Veil display. Options choose Circle, Wireframe wall or Timer only, timer visibility, colour, opacity, line width and through-wall visibility (off by default). `/dm` → HUDs → Fire Veil timer opens the drag/scroll editor. The timer is plain text with no panel or background option, starts small (80%), changes colour as expiry approaches and disappears at expiry. Preview for 5 seconds displays the shapes and timer without activating the ability or altering actual tracking.

A named own server ability/mana cue confirms a cast. Nearby FLAME packets with speed 0.55 can confirm a recent FIRE_VEIL_WAND use when a new particle burst begins; modern and legacy SkyBlock IDs are supported. Input alone does not start the clock. Repeated named cues or continued particles do not extend it; confirmed manual recasts can refresh it, while failed attempts preserve any already-running effect. The particle fallback deliberately cannot prove an early refresh during a continuous particle stream. World changes/disconnects reset it. The five-second clock is an elapsed-time estimate, not a measurement of server TPS. Matching flames are hidden only near you during a tracked effect when a custom shape is selected; other particles stay untouched.

World geometry uses the existing bundled Parallax renderer, without world scans, automatic casts or a new framebuffer stack. Circle is the lightweight default; the optional wall has 60 wireframe segments like IQ. Presentation references: [IQ FireVeilOverlayFeature](https://github.com/iqaddons/IQ/blob/ver/26.2/src/client/java/net/iqaddons/mod/features/kuudra/miscellaneous/FireVeilOverlayFeature.java), [five-second manager](https://github.com/iqaddons/IQ/blob/ver/26.2/src/client/java/net/iqaddons/mod/manager/FireVeilOverlayManager.java). Attribution and the upstream Apache-2.0 license are packaged under META-INF/licenses/. IQ itself is not required. Saved in `dm-fire-veil.json`; off by default. No existing settings are changed.

### Rare sea-creature pulse (0.23.2)

Part of DM, not a separate mod. Enable `/dm` → Fishing → Rare sea-creature pulse. RFU must have its rare sea-creature titles enabled. Default one-second smooth pulse, bright cyan for water and orange for lava, with a clear centre. Duration (0.4–2.5 seconds), brightness and edge width are adjustable; two local previews work even when the module is disabled. Without RFU, the previews show only the pulse.

The optional RFU adapter tags only its rare-title queue entries and starts the pulse at actual display time, after RFU checks its condition. It reads the original creature placeholder and RFU's public liquid metadata, so custom title templates need not contain a creature name. Unknown creatures use cyan. Title identity is consumed once, other RFU alerts are ignored, pending entries are bounded/expired, and a world/connection reset discards stale pulses. RFU's text, subtitle, timing, sound, volume and settings are untouched. The one-second pulse runs independently of RFU's shorter title lifetime.

Eight cached 256-pixel strips (8 KiB of RGBA pixels) draw the four edges with four textured rectangles and four thin core strips, only while a pulse is active. No world scans, tick polling, blur, extra sound or chat output. Saved in `dm-rare-sea-pulse.json`; off by default. This is not an FPS guarantee; live Hypixel and full-pack performance still need an in-game check.

### Fishing helper (0.24.0)

DM reimplements the active Ionic helpers: auto pull, auto recast, missing-bobber recovery and ability swapping. It does not add Frozen Blaze movement. Fresh installs are off. Enable `/dm` → Fishing → Fishing helper, optionally import Ionic settings, then cast manually once. Only your own bobber can arm a session. Turning DM on disables Ionic Auto fish through its public config API; DM refuses to perform actions if Ionic Auto fish is re-enabled. Other Ionic features remain available.

A strict !!! name marker within two blocks of your owned bobber schedules one pull. Exact server catch lines can request ability use only within your active rod session; duplicate lines for one hook cannot create overlapping sequences. One controller owns the hotbar swap, short downward Hyperion aim, ability attempts, restoration and recast. The rod and ability are revalidated by SkyBlock ID/UUID. A three-second monotonic watchdog restores the rod after stalled ability work; cooldown/mana failure and exceptions clean up as well. Manual slot changes retain your choice. Manual aim changes stop the helper without overwriting your new view. Menus, focus loss, disconnect/world change and disabling clear pending work. Cast manually again after a pause.

Ability attempts invoke Minecraft's regular right-click handler, preserving Fabric/NoPo protections, client right-click delays and item cooldowns. A normal return is not proof of server activation. There is no attempt to bypass a blocked ability or guarantee success when mana/server conditions prevent it. Missing cast acknowledgements allow two normal attempts plus one delayed backup when enabled, then pause. Recasting requires the saved rod and a water/lava target.

The settings importer preserves your pull delay/variation, recast settings, ability choice/click count and post-ability delay. Ionic adds an internal two ticks to its displayed recast delay; DM imports the effective total. Random aim spread is not imported (your setting was zero), and the view is restored exactly. Config is `dm-fishing-helper.json`. Existing loaded item metadata and the shared sidebar cache are reused; no periodic entity/world scans, external scheduler, render layer or held-key manipulation. Main-thread work is limited to the client API and small state updates. Catch-message data was checked against the installed RFU repository and Ionic's known Hypixel messages. Live Hypixel activation, full-pack behavior and FPS are not verified by local tests.

### Interrupted casts and cocoons (0.24.1)

Cocoon announcements do not pause the fishing session or reel in a live/new bobber. Exact server `CAUGHT! You cocooned a/an …!` lines clear a pending attack; an in-progress ability swap returns to the rod and continues normal recasting. A short correlation window ignores a late normal catch line for the same cocooned catch. Party/player chat cannot trigger this path.

`DM → Fishing → Fishing helper` includes **Delayed backup recast**, on by default, and **Backup recast delay**, default 3 seconds (1–10 adjustable). During an already-started session, a missing bobber can schedule a delayed recast independently of the ordinary recovery interval. A reappearing bobber cancels it; a manual slot/aim override, GUI/focus loss, disable or world reset still cancels the session. If two normal casts receive no hook acknowledgement, one final backup waits the configured wall-clock delay before trying; it cannot repeat indefinitely. Normal successful pulls keep their existing short recast delay. Existing saved user settings are preserved; missing new fields load their defaults.

### Fire Eel cocoon emergence (0.24.2)

A cocoon is a temporary five-second delay, not a permanently removed creature. The helper keeps pulling/casting normally during that countdown. For your own Fire Eel cocoon, it queues one cleanup that becomes eligible after five seconds and requires a hooked live creature or a nearby server-loaded Fire Eel health/name update. This evidence can arrive later during server lag; a cocoon timer label alone is insufficient. This is a countdown plus observed evidence, not a precise TPS measurement or kill confirmation.

The existing enabled ability setting controls cleanup. Once eligible, DM can use the selected ability even when a live/stuck bobber is still present, restore the rod/view, clear any remaining hook once and recast. No normal-catch message is needed for the emerging eel. Duplicate cocoon lines are coalesced; concurrent mature cocoons can share one cleanup. Pending work is bounded to eight entries, expires after 30 seconds without release evidence, and clears with the existing manual-control, GUI/focus, disable and world/session resets. Other cocoon species retain normal uninterrupted fishing without this Fire Eel-specific delayed attack. The three-second missing-bobber fallback from 0.24.1 is retained; saved settings are unchanged.

Lantern audio: /dm → Mining → Will-o'-wisp reminder → Edit → Choose / import audio. Drop a music file onto that page, or paste its path and click Import file. WAV/OGG/AIFF work across systems; MP3/M4A are converted on macOS. Imports retain the first 5 seconds, with a 20 MB source limit. Files stay local in config/dm-lantern-sounds and are excluded from friend exports.
