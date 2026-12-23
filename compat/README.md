# Minecraft 26.2 compatibility — DM 0.33.10

The main source targets Minecraft 26.3. `minecraft-26.2.patch` contains the reviewed target-specific changes used for the 26.2 release, including its build metadata, renderer inventory and packet/input/platform API differences. Both target builds passed 514,695 behavior assertions and source/dependency/packaging checks. Native UI, live Hypixel and FPS were not tested.

Use a separate clean copy of the 0.33.10 source for the port; do not apply the patch to your normal 26.3 working folder:

```sh
git apply --check compat/minecraft-26.2.patch
git apply compat/minecraft-26.2.patch
./gradlew build checkFriendJar
```

Java 25 is required. Before building, put the exact target libraries in `libs/`:

- `parallax-2026.11.1+26.2.jar`
- `cascade-2026.11.3+26.2.jar`
- `fabric-api-0.161.0+26.2.jar`

Their original bytes are available under `META-INF/jars/` in the matching portable `dm-0.33.10+26.2.jar` release. Keep the existing Kotlin 2.5.0 and Fabric Language Kotlin 1.14.4 libraries from the main source. Gradle resolves Minecraft 26.2, Fabric Loader 0.19.5 and SnakeYAML Engine 3.2 normally. Preserve bundled notices and corresponding source.

Alternatively, the release jar's `META-INF/dm-source.zip` contains the exact already-ported source and build files. Extract it into a separate copy and supply the libraries above. Do not apply the patch again to already-ported source.
