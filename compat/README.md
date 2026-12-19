# Minecraft 26.2 compatibility

DM 0.37.1 supplies matching 26.2 and 26.3 release jars. The main source targets 26.3; the 26.2 jar bundles its already-ported source in `META-INF/dm-source.zip`.

To build 26.2 from this checkout, use a separate clean checkout/copy and apply:

```sh
git apply --check compat/minecraft-26.2.patch
git apply compat/minecraft-26.2.patch
```

Place these exact jars in `libs/`: `fabric-api-0.161.0+26.2.jar`, `fabric-language-kotlin-1.14.2+kotlin.2.4.21.jar`, `kotlin-stdlib-2.4.21.jar` and `parallax-2026.11.1+26.2.jar`. The API, Kotlin and Parallax jars are nested under `META-INF/jars/` in the 26.2 release jar. Kotlin's standard library is nested inside Fabric Language Kotlin. Keep the original 26.3 dependencies intact.

Use Java 25 and run `./gradlew build checkFriendJar`. The portable output is `build/libs/dm-0.37.1+26.2-friend.jar`; its release name is `dm-0.37.1+26.2.jar`.

The patch adapts build metadata, entity/particle APIs (including `EnderMan`), GLFW input and cursor release, the totem animation call, texture filters, folder opening and the optional Dark End pack name. Feature logic, settings and UI assets match 26.3. No user configuration is included.

For 0.37.1 both targets passed 73,558 headless behavior assertions and packaging checks. The new native UI, live Hypixel behavior and FPS remain unverified. SkyHanni's rare-drop hook signature matches the installed 9.5.0 (26.2) and 9.8.0 (26.3) builds. Noamm 1.3.7 for the matching Minecraft version is recommended; 1.3.5 has a known title-hook incompatibility.
