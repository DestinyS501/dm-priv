# Third-party notices

This inventory identifies incorporated material, bundled dependencies and reference
implementations. It is not a project-wide license for DM and does not grant rights
that an upstream author has not granted. DM's release-clearance status is recorded
in [LICENSE-AUDIT.md](LICENSE-AUDIT.md) and `META-INF/third-party-components.json`.

Full third-party license texts are in `src/main/resources/META-INF/licenses/` in
the source checkout and `META-INF/licenses/` in each built jar. The included
`META-INF/dm-source.zip` contains corresponding DM source, the original Sven
reference files, license notices and build instructions. Those materials must
remain available to recipients when redistributing DM.

## Incorporated source and data

### CaribouStonks — LGPL-3.0-only

The Sven solver is adapted from Siroz555/CaribouStonks, commit
`1bb30d19c096c302ec8bb5b83d599d497c78079c`:
<https://github.com/Siroz555/CaribouStonks>.

Upstream files: `SvenBossFeature.java`, `AlphaChief.java`, `ChiefType.java`.
DM adaptations include `SvenEvidence.java`, `SvenSolver.java` and their integration
with DM's bounded discovery, ownership checks, rendering, settings and lifecycle.
These are modified implementations, not an official CaribouStonks release.
The adapted files retain their LGPL declarations. Original files are included
under `research/caribou-sven/upstream/` in the source archive.

License and modification notices: `CaribouStonks.txt`,
`CaribouStonks-LGPL-3.0.txt` and `CaribouStonks-GPL-3.0.txt`.

### NoPo and Pixel Twemoji — separate code/data and artwork terms

The emoji catalog, sprites and animation metadata were obtained from NoPo Mod
2.7.0 for Minecraft 26.2 by NopoTheGamer:
<https://github.com/NopoTheGamer/NopoMod>.
DM relocates the assets into its own namespace. NoPo's bundled license text is
LGPL 2.1, although the inspected jar metadata labels it `LGPL-2.0`. The supplied
text is retained verbatim; this inventory does not silently resolve that mismatch
into a different permission grant. See `NoPo-LGPL.txt` and
`NoPo-emoji-NOTICE.txt`.

The 3,534 standard 18x18 sprites were compared against the original Pixel
Twemoji 18x sheets, commit `614aaa5f93617723e4c794f6602466be230f15a8`:
<https://github.com/AmberWat/PixelTwemojiMC-18>.
Their visible RGBA pixels match exactly after normalizing transparent alpha 0/1.

Graphics based on Twemoji: Copyright (c) 2018 Twitter, Inc. and other
contributors, licensed under Creative Commons Attribution 4.0 International.
Pixel art and resource-pack adaptation: Copyright (c) 2020 AmberW, licensed
under Creative Commons Attribution 4.0 International.
License: <https://creativecommons.org/licenses/by/4.0/>.

DM uses NoPo's individual PNGs and shortcode mapping rather than the original
combined sheets. Namespace relocation and the upstream conversion from sheets
to individual sprites are the relevant format adaptations. No endorsement by
NoPo, AmberW or Twitter is implied. See `Pixel-Twemoji-NOTICE.txt` and
`Pixel-Twemoji-CC-BY-4.0.txt`.

The additional 33 custom/meme sprites are not cleared by this pixel comparison.
Their original rights remain unverified; see the audit and component manifest.

### NotEnoughUpdates-REPO — MIT

RNG-goal data in `assets/spotify_dm/dm_data/rng-goals.json` and
`slayer-goals.json` uses values from `constants/rngscore.json` in
NotEnoughUpdates/NotEnoughUpdates-REPO, recorded as retrieved on 2026-12-14:
<https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO>.

Copyright (c) 2020 Moulberry. The table is adapted into DM's lookup format.
The source repository's MIT license is included in
`NotEnoughUpdates-REPO-MIT.txt`. This is the repository's license, not an assumed
license inferred from the separate NEU mod.

### Runtime profit-tracker data

`SkyData` loads Slayer/Fishing item tables from SkyHanniStudios/SkyHanni-REPO
and reforge-stone data from NotEnoughUpdates-REPO at runtime. SkyHanni's data
repository is MIT, Copyright (c) 2022 hannibal2, independently of the separate
SkyHanni mod's LGPL license. Full notice: `SkyHanni-REPO-MIT.txt`; source:
<https://github.com/SkyHanniStudios/SkyHanni-REPO>. The NEU MIT notice above also
covers its reforge table. These remote tables are not embedded in the jar;
retain these credits if caching or redistributing their contents.

The newly added profit-tracker code uses local Java implementations and a
read-only settings importer. Its full development provenance was not established
by this audit. Any actual adapted SkyHanni implementation must retain the
applicable LGPL notices and source terms; the data repository's MIT license
does not license the separate mod's implementation.

## Bundled libraries

### Parallax — BSD-3-Clause

Parallax 2026.12.3+26.3 is distributed unchanged as a nested Fabric mod.
Copyright (c) 2025, Starred. Source:
<https://github.com/skies-starred/Parallax>.
Its full notice is `Parallax.txt`; it was checked against upstream.

### Fabric API and Fabric Language Kotlin — Apache-2.0

Portable exports nest the original Fabric API 0.169.0+26.3 and Fabric Language
Kotlin 1.14.4+kotlin.2.5.0 jars, including their original Fabric module notices.
Sources: <https://github.com/FabricMC/fabric> and
<https://github.com/FabricMC/fabric-language-kotlin>.
The normal jar instead declares them as external runtime dependencies.

Fabric Language Kotlin's nested JetBrains runtimes are also redistributed by
portable exports: Kotlin standard library/JDK7/JDK8/reflection 2.5.0,
Atomicfu JVM 0.33.0, kotlinx-coroutines core/JDK8 1.11.0,
kotlinx-datetime 0.8.0, kotlinx-io core/bytestring 0.9.3 and
kotlinx-serialization core/JSON/CBOR 1.13.0.
These are Apache-2.0 components; the nested jars inspected did not themselves
contain full license/notice files. Supplemental upstream texts are now included
in `Kotlin-Apache-2.0.txt`, `Kotlin-NOTICE.txt`,
`Kotlinx-Coroutines-Apache-2.0.txt`, `Kotlinx-Datetime-Apache-2.0.txt`,
`Kotlinx-IO-Apache-2.0.txt`, `Kotlinx-Serialization-Apache-2.0.txt` and
`Atomicfu-Apache-NOTICE.txt`. Atomicfu's notice points to Apache-2.0; the full
Apache text is supplied alongside it. These additions do not alter the binaries.

Sources: <https://github.com/JetBrains/kotlin>,
<https://github.com/Kotlin/kotlinx-atomicfu>,
<https://github.com/Kotlin/kotlinx.coroutines>,
<https://github.com/Kotlin/kotlinx-datetime>,
<https://github.com/Kotlin/kotlinx-io> and
<https://github.com/Kotlin/kotlinx.serialization>.

### SnakeYAML Engine — Apache-2.0

SnakeYAML Engine 3.2 is nested unchanged for bounded Lyricsfile parsing.
Its license is `SnakeYAML-Engine-Apache-2.0.txt`.
Source: <https://bitbucket.org/snakeyaml/snakeyaml-engine>.

### Gradle wrapper — Apache-2.0, build tooling only

The source archive includes the original Gradle wrapper, its script headers and
the license/notice files inside `gradle-wrapper.jar`. It is build tooling, not a
Minecraft runtime dependency. Source: <https://github.com/gradle/gradle>.

## References and optional integrations

The following notices are retained conservatively where DM's development notes
record reviewed implementations or data. This does not claim their entire code
is copied or bundled, or that every similar feature is a derivative work.

| Project | Use in DM | Upstream terms and notice |
| --- | --- | --- |
| IQ Addons by PeHenrii/iqaddons and contributors | Fire Veil presentation reference; DM's tracker/HUD/renderer implementation is separate | Apache-2.0 on the inspected `ver/26.2` branch; `IQ-Addons-NOTICE.txt` and `IQ-Addons-Apache-2.0.txt` |
| Athen by Starred | Keybinding/UI references and optional Slayer/location APIs | BSD-3-Clause; `Athen-BSD-3-Clause.txt`; <https://github.com/skies-starred/Athen> |
| Ionic by Starred | Fishing behavior reference and optional installed-feature/Slayer APIs | BSD-3-Clause; `Ionic-BSD-3-Clause.txt`; <https://github.com/skies-starred/Ionic> |
| Nebulune by Starred | Hollows block signatures and offsets; DM's queue/matcher is independently implemented | BSD-3-Clause; `Nebulune-BSD-3-Clause.txt`; <https://github.com/skies-starred/Nebulune> |
| Odin by odtheking | Historical dungeon timing/priority references; idea for No cursor reset (independently implemented) | BSD-3-Clause; `Odin-BSD-3-Clause.txt`; <https://github.com/odtheking/OdinFabric> |
| NoammAddons by Noamm | Dungeon/particle/visual references, optional phase/font integration, and the idea for Scrollable tooltips (DM's own implementation) | CC0-1.0; `NoammAddons-CC0-1.0.txt`; <https://github.com/Noamm9/NoammAddons> |

SkyHanni (LGPL-2.1), RFU (GPL-3.0-or-later) and NoFrills (GPL-3.0) were reviewed
for behavior or optional interoperability. The inspected DM source uses local
implementations and optional hooks rather than bundling their classes. Names,
API signatures and observable game facts alone do not establish copied source.
This is not a blanket exemption for reflection or dynamic linking: a combined
distribution or newly copied implementation requires its own review.

BlackAddons' installed jar declares PolyForm Strict 1.0.0 with additional
permissions in `PERMISSIONS.md`. No BlackAddons code or assets are bundled in DM
that this audit identified. DM's chat implementation is separate; matching a
feature request does not document copying. Its separate patched BlackAddons jar
is outside this DM audit, and no redistribution permission is assumed for it.

## DM media and remaining permission gaps

The synthesized lantern and RNG impact sounds are documented as original DM
work released under CC0-1.0; no sampled voice or recording is included.

The Apple Chancery font file, surprised-cat photograph and 33 custom emoji
images have unresolved redistribution permissions. Attribution is not a
substitute for permission. Their inclusion is explicitly recorded as pending,
not licensed by this document. Do not describe the current bundle as fully
cleared for redistribution until those entries and DM's own code terms are
resolved. See [LICENSE-AUDIT.md](LICENSE-AUDIT.md).


## Glass music card renderer (0.33.5)

Cascade 2026.12.2+26.3 by Starred is included as its original nested Fabric
library (BSD-3-Clause, Copyright (c) 2025 Starred). The glass card layout and
settings are DM's own implementation from the user's visual reference.
The Cascade sans fonts are derivative works based on Geist (Vercel) and Google
Noto under SIL OFL 1.1; the full supplied attribution/OFL text is preserved.
Notices: META-INF/licenses/Cascade-BSD-3-Clause.txt and
META-INF/licenses/Cascade-Fonts-OFL-1.1.txt.
Source: https://github.com/skies-starred/cascade at aa3248d26c80542b025498149702916c022795e7.
Existing unresolved DM asset/licence items remain unchanged.
