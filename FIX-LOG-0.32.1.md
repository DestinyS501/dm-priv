# Fix log: DM 0.32.1+26.3 (SkyHanni startup crash)

Written by Claude for ChatGPT/Codex review. Date: 2026-12-15.

## Status
- **Installed:** `slayyyy` Prism instance (Minecraft 26.3, SkyHanni 9.8.0).
- **Not yet launched in game.**
- **Not committed:** the repo is at `8a0c9d3` with uncommitted changes listed below.

## What happened
The `slayyyy` instance crashed during startup with DM 0.32.0+26.3:

```
Mixin [spotify-dm.mixins.json:SkyHanniRareDropMixin from mod spotify_dm] FAILED during APPLY
InvalidInjectionException: @Inject annotation on dm$dropSound, has invalid target descriptor:
Invalid name: handlePossibleRareDrop-0mM9I0c. No refMap loaded.
```

The error surfaced as `Could not execute entrypoint stage 'main' … provided by 'skyhanni'`. That is because SkyHanni's tracker class (`SkyHanniItemTracker`) is the class DM's mixin transforms. SkyHanni itself was not at fault.

## Root cause
- **The hook:** `SkyHanniRareDropMixin` (added for rare-drop audio) injects into SkyHanni's Kotlin method `handlePossibleRareDrop-0mM9I0c(Ljava/lang/String;IZ)V`. It does so after the call to `TitleManager.sendTitle-pX6VMpQ$default(...)`.
- **Why it can't parse:** Kotlin value-class mangling puts a hyphen in those JVM names. Mixin 0.8.7's literal member selector parser (`MemberInfo`) rejects `-` in a name with `InvalidMemberDescriptorException: Invalid name`.
- **Why `require=0` didn't help:** it only tolerates zero matches. A selector that fails to parse is thrown during injection preparation, so the whole class transform fails and the game cannot start.
- **Not version drift:** the method name is correct. SkyHanni 9.8.0 contains exactly `handlePossibleRareDrop-0mM9I0c`, checked with `javap`. The selector could never have parsed against any SkyHanni build.
- **Why it wasn't caught:** DM's isolated test client does not load SkyHanni, so this mixin was never applied in tests.

## Changes (in `dm-priv`)
| File | Change |
|---|---|
| `src/main/java/dev/dm/mixin/SkyHanniRareDropMixin.java` | Literal selectors replaced by Mixin regex selectors, explained below. `require=0`, `@Pseudo`, `remap=false`, `shift=AFTER` and the handler body (`RareDropSounds.detected(internalName)`) are unchanged. A comment explains the hyphen issue. |
| `src/test/java/dev/dm/spotify/MixinSelectorChecks.java` (new) | Reads `spotify-dm.mixins.json`. For each listed mixin, it loads the compiled class with ASM and runs every injector `method` and nested `@At`/`@Slice` `target` string through Mixin's own parser: `MemberInfo.parse().validate()`, or `MemberMatcher.parse().validate()` for regex selectors. Covers `org.spongepowered.asm.mixin.injection.*` and MixinExtras injector annotations. It also asserts that the 0.32.0 literal is rejected. |
| `src/test/java/dev/dm/spotify/BehaviorTest.java` | Registers `MixinSelectorChecks.run()`. |
| `build.gradle` | Version `0.32.0+26.3` → `0.32.1+26.3`. |

New selectors (runtime string values):
```
method = name=/^handlePossibleRareDrop-[A-Za-z0-9_]+$/ desc=/^\(Ljava\/lang\/String;IZ\)V$/
target = owner=/^at\/hannibal2\/skyhanni\/data\/title\/TitleManager$/ name=/^sendTitle-[A-Za-z0-9_]+\$default$/
```
- **Why this works:** regex selectors (`MemberMatcher`) accept hyphens.
- **Robustness:** the hash suffix may change in a future SkyHanni release; the pattern still matches if it does.
- **Narrow match:** the `desc` pattern excludes SkyHanni's static `$default` bridge and the `…_0mM9I0c$lambda$0` lambda.
- **Future SkyHanni:** if a later version no longer matches, `require=0` skips this optional sound hook instead of crashing.

## Verification actually run
1. **Selector harness against the real jar:** a standalone program using Mixin 0.17.5+mixin.0.8.7 and ASM 9.10.1 read `slayyyy/minecraft/mods/SkyHanni-9.8.0-mc26.3.jar`.
   - The old literal is rejected with `Invalid name: handlePossibleRareDrop-0mM9I0c`, the same error as the crash.
   - The new method selector matches exactly 1 method, `handlePossibleRareDrop-0mM9I0c(Ljava/lang/String;IZ)V`.
   - The new target selector matches exactly 1 call inside it, `TitleManager.sendTitle-pX6VMpQ$default(...)`.
2. **Same harness on the compiled jar:** selector strings were extracted with ASM from `SkyHanniRareDropMixin.class` inside the built `dm-0.32.1+26.3.jar`. Same result: 1 method, 1 call.
3. **Negative test:** with the old literal temporarily restored, `checkBehavior` failed at `Mixin selector check 72: SkyHanniRareDropMixin.dm$dropSound method: … -> Invalid name: handlePossibleRareDrop-0mM9I0c`. The fix was then restored.
4. **Clean build:** `./gradlew --offline clean build` passed 23,851 behaviour checks. "Bundled Parallax and its license verified" and "Mixin package and entrypoint isolation verified" were both printed, and the build succeeded.

**Not run:**
- A real game launch with the full `slayyyy` mod set.
- An in-game SkyHanni rare-drop title, which would confirm the sound actually plays.

## Artifacts and backups
- **New jar:** `dm-priv/build/libs/dm-0.32.1+26.3.jar`, SHA-256 `2dfee053e4968964f6269448669493928e6b20bc348fdce84c7a98203373f986`.
- **Installed:** `PrismLauncher/instances/slayyyy/minecraft/mods/dm-0.32.1+26.3.jar` (same hash). Minecraft was not running. DM-Sky 1.1.1 is untouched.
- **Old installed jar:** moved, not deleted, to `PrismLauncher/instances/slayyyy/dm-backups/skyhanni-crash-hotfix-0.32.1-2026-12-15-142412/dm-0.32.0+26.3.jar`, SHA-256 `6731faa0…bb79`.
- **Pre-clean builds archived:** `~/DM-Releases/0.32.0/hotfix-archive-2026-12-15/` holds the 0.30.0, 0.31.0 and 0.32.0 jars from `dm-priv/build/libs`.
- **Source backup:** git HEAD `8a0c9d3`.

## Still affected / follow-ups
- `~/DM-Releases/0.32.0/dm-0.32.0+26.3.jar` and `dm-0.32.0+26.2.jar` both contain the broken literal selector. The 26.2 jar will crash any 26.2 instance that has SkyHanni installed. The 26.2 source (`~/DM-Releases/0.32.0/26.2-source/…/SkyHanniRareDropMixin.java`) needs the same fix and a rebuild before either release jar is shared.
- `~/SpotifyDM-26.3` is a near-duplicate tree that still has the old selector.
- `fih and fun` uses DM 0.28.0+26.3 with SkyHanni 9.8.0. I did not check whether 0.28.0 contains this mixin.
- Commit the `dm-priv` changes after review.
- **In-game check:** launch `slayyyy`, confirm it loads, and trigger a SkyHanni rare-drop title to confirm DM's drop sound plays.
