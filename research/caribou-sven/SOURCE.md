DM 0.25.3 / Minecraft 26.3 source

The META-INF/dm-source.zip archive contains all DM main source and resources, tests, the Gradle wrapper and build files. The Sven adaptations are LGPL-3.0-only, derived from Siroz555/CaribouStonks at commit 1bb30d19c096c302ec8bb5b83d599d497c78079c. Upstream originals and licenses are included.

To rebuild: extract this archive to a new folder; use Java 25. Extract META-INF/jars/parallax-2026.12.1+26.3.jar from the original DM jar into libs/. For friendJar also extract the nested Fabric API and Fabric Language Kotlin jars there. Extract META-INF/jars/kotlin-stdlib-2.5.0.jar from the Fabric Language Kotlin jar into libs/kotlin-stdlib-2.5.0.jar (or obtain that exact standard library from Maven). Run python3 research/caribou-sven/pack-source.py, then ./gradlew build checkFriendJar. Gradle downloads the Minecraft and Fabric build dependencies if not already cached. No private config or credentials are included.
