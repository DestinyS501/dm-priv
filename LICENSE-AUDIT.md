# DM license audit — 2026-12-19

**Result: not fully cleared for redistribution.** This audit corrected verified
notice and source-packaging omissions, but cannot honestly certify every bundled
asset or all historical provenance. No project-wide license has been chosen on
the owner's behalf, no personal media has been replaced, and no instance,
published release, remote repository or Git history was changed by this audit.

## Scope and evidence

Reviewed the current 26.3 source, normal and portable jar construction, embedded
source archive, retained upstream references, installed original-mod metadata,
and the local 0.32.0 release jars for both 26.2 and 26.3. Current runtime source
at audit start is 0.33.2+26.3; pre-existing gameplay/UI changes are retained.

Public upstream license files were retrieved from GitHub's content API and
compared with local copies. Private evidence records the original responses,
license blob IDs, archive checks and pixel comparisons. Component inventory is
`src/main/resources/META-INF/third-party-components.json` and recipient-facing
credits are [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

The review distinguishes actual copied/adapted code/data, bundled dependencies,
optional interoperability, and independent implementations inspired by similar
features. A historical request saying “copy” is not proof of a literal copy;
equally, a comment saying “independent” is not a complete provenance guarantee.
The repository's available history does not independently establish the origin
of every line. This is a documented engineering audit, not a legal opinion or a
claim that similar behavior can never produce a derivative work.

## Verified findings and local corrections

1. **CaribouStonks Sven adaptation:** upstream commit
   `1bb30d19c096c302ec8bb5b83d599d497c78079c` has LGPL-3.0 terms, not an assumed
   permissive license. Local license and retained `SvenBossFeature.java` match
   the fetched originals. DM already includes LGPL/GPL texts, modification
   notices, tagged adapted files and corresponding source. Keep those materials
   and the ability to rebuild/recombine the adapted component. Source packaging
   now explicitly includes the retained upstream LICENSE and recipient-facing
   notices/instructions, and checks every archived main/test/resource file.
2. **NoPo and emoji artwork:** the supplied NoPo LGPL 2.1 text is preserved;
   its jar's `LGPL-2.0` metadata mismatch is disclosed. All 3,534 ordinary 18x18
   sprites match the licensed Pixel Twemoji 18x sheets at commit
   `614aaa5f93617723e4c794f6602466be230f15a8`, after normalizing alpha 0/1 on
   transparent pixels. Added the previously missing CC BY 4.0 text and
   attribution to Twitter, contributors and AmberW, including format changes.
   The 33 nonstandard/custom sprites are separate unresolved entries below.
3. **NEU RNG-goal data:** the source data repository has an MIT license,
   Copyright (c) 2020 Moulberry. Attribution previously named only the repository.
   Added its full MIT notice, distinguished from the separate NEU mod's license.
4. **Parallax:** the existing outer BSD-3-Clause notice matches upstream;
   unchanged nested binary and original identity are retained. No missing
   Parallax license text was found in the outer jar.
5. **Athen, Ionic, Nebulune, Odin and Noamm:** upstream license files verified.
   Added conservative BSD-3-Clause/CC0 notices for the documented reference
   implementations and signature data. These notices do not relicense those
   projects or assert that their whole implementations were copied.
6. **IQ Addons:** the retained Apache-2.0 text matches the actual `ver/26.2`
   LICENSE. A current README saying MIT does not retroactively replace the
   inspected branch's actual terms. Existing Fire Veil notice is retained.
7. **Portable dependencies:** Fabric's own notices survive inside unchanged
   nested jars. Kotlin/Kotlinx sub-jars did not include their own full license
   texts in the inspected export. Added the corresponding Apache texts and
   upstream notices for Kotlin, Atomicfu, coroutines, datetime, IO and
   serialization. Existing SnakeYAML license remains included.
8. **Packaging regression check:** both standard and portable jars must retain
   the third-party inventory/notices, every manifest-listed notice, and a source
   archive whose main/test/resource bytes match this checkout. Those mechanical
   checks deliberately do not assert that all permissions have been cleared.

## Decisions or rights still needed before another distribution

### DM's own source/relink terms

There is no root project LICENSE and no `license` entry for DM in Fabric
metadata. This absence alone does not prove infringement, nor does LGPL
necessarily require licensing all independently written application code under
LGPL. However, the combined distribution needs clear terms that respect the
adapted LGPL components, including permitted modification/recombination and
reverse engineering for debugging those modifications. Providing source bytes
without clearly stating the permitted uses leaves this unresolved.

The copyright holder should choose either suitable project-wide open-source
terms or clearly scoped component/application terms and relinking permissions.
Keep upstream file-specific licenses. Choosing a license grants recipients
rights; this audit has not silently made that choice for the owner. A private
GitHub repository does not remove obligations to recipients, but making that
repository public is not automatically required when corresponding source is
properly supplied with the jar.

### Apple Chancery font file

`assets/spotify_dm/font/apple_chancery.ttf` is the actual Apple Chancery font,
with copyright “1993-1999 Apple Computer, Inc.” No permission was found in DM
allowing redistribution of that font file as part of a Minecraft mod. Its OS/2
embedding flag is 0, which is not by itself a substitute for checking the
applicable font/software license or a universal redistribution grant.

Obtain/verify an applicable grant, use a suitably licensed replacement, or keep
the font as a personal local resource instead of distributing it in source/jars.
No font was changed during this audit.

### Surprised-cat photograph

`assets/spotify_dm/textures/gui/rng70_cat.png` has an attribution URL in
`META-INF/DM-RNG-Assets.txt`, but no verified redistribution license or owner
permission. Being on Google or a public meme site is not a general license.
This audit makes no categorical determination about jurisdiction-specific
copyright exceptions; it cannot mark the image as cleared on that basis.

Obtain permission, use original/licensed artwork, or keep the existing image
in a personal resource pack while future exports use cleared content.

### 33 custom emoji images

The component manifest lists the exact paths. Examples include `kirby.png`,
`drake.png`, `chad.png`, `iq.png`, `cat_bleh.png` and animated meme images.
They are not among the Pixel Twemoji source-sheet matches. NoPo's project
license does not independently demonstrate ownership of every third-party
character/photo/meme inside that project. Their original permissions remain
unverified. Do not describe them as cleared merely by adding a NoPo credit.

Verify their original grants, replace/remove them from distributable assets, or
preserve them only as user-supplied local media. Existing personal files and
catalog behavior were not changed during this audit.

### Remaining provenance boundary

No bundled BlackAddons, NoFrills, RFU or SkyHanni implementation classes were
identified. The inspected DM integrations and separate Java implementations
are described in the notices. BlackAddons' PolyForm Strict/additional-permissions
terms are not a blanket permission to copy code. Reflection is not an automatic
GPL exemption either; a combined distribution with RFU or actual GPL-derived
code would need review under the applicable GPL terms. If additional copied
snippets are identified, add their provenance and reassess compatibility.

### Work in progress during the audit

Profit-tracker source/hooks were added concurrently in this checkout. Their
runtime SkyHanni-REPO item tables have separate MIT terms, Copyright (c) 2022
hannibal2; the full license and attribution are now included. NEU's MIT notice
also covers the newly referenced reforge table. This does not license copied
SkyHanni implementation code. The new code's complete development provenance
was not established, so it is not independently certified by this audit.
The other contributor's changes were preserved.

## Existing releases and limits

The inspected local 0.32.0 jars for **both 26.2 and 26.3** contain the Apple font,
cat asset and old notice set. Local corrections do not retroactively update
already shared jars, GitHub releases or repository history. No remote/public
release was inspected through authenticated access or changed. Prepare fresh,
matching source/jars after resolving the outstanding entries; review affected
older distributions separately. Do not silently overwrite published files or
rewrite history without an explicit plan.

Source availability, a license-file presence check and a successful build are
different checks. None alone proves complete compliance. This report does not
cover the separate DM-Sky mod, patched third-party jars, Minecraft itself,
personal resource packs or media a user imports at runtime.

## Verification performed

- Java 25 offline `build checkFriendJar` passed, including **70,785 behavior
  checks**, mixin checks, standard/portable dependency checks and the new
  third-party notice/source-byte checks.
- Extracted `META-INF/dm-source.zip` from the newly built portable jar into a
  separate empty directory. Supplied only the documented matching dependency
  jars, then rebuilt successfully with Java 25 and the existing dependency
  cache. All 70,785 behavior checks and both packaging checks passed there too.
- The inventory lists 26 retained license/notice files. Each listed file is
  checked for presence and byte equality in both jar variants.
- No Minecraft launch, live Hypixel test, FPS measurement, installation or
  publication was performed. These checks prove build/source consistency, not
  permission clearance. Current verification covers 26.3; no new 26.2 port was
  built during this audit.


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
