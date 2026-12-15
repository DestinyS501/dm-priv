# Minecraft 26.2 compatibility

The main source tree builds Minecraft 26.3. The local 0.31.0 update has not been built or validated for 26.2. The 0.30.0 release also supplies a fully tested 26.2 jar, with matching source in its `META-INF/dm-source.zip`.

To build 26.2 from this checkout, first use a separate clean checkout/copy and apply:

```sh
git apply --check compat/minecraft-26.2.patch
git apply compat/minecraft-26.2.patch
```

Place these exact dependency jars in `libs/`: `fabric-api-0.161.0+26.2.jar`, `fabric-language-kotlin-1.14.2+kotlin.2.4.21.jar`, `kotlin-stdlib-2.4.21.jar` and `parallax-2026.11.1+26.2.jar`. The API, Kotlin and Parallax jars are nested under `META-INF/jars/` in the 26.2 release jar. Kotlin's standard library is nested inside the Fabric Language Kotlin jar. Do not replace the original 26.3 dependency files.

Use Java 25 and run `./gradlew build checkFriendJar`. The portable output is `build/libs/dm-0.31.0+26.2-friend.jar`; its export filename would be `dm-0.31.0+26.2.jar`.

The patch adapts build metadata, particle/entity APIs, GLFW input, texture filters, folder opening and the optional Dark End pack name. Feature logic, settings and assets match 26.3. No user configuration is included.
