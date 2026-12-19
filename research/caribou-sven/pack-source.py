from pathlib import Path
import zipfile
root=Path(__file__).resolve().parents[2]
out=root/"research/caribou-sven/dm-source.zip"
with zipfile.ZipFile(out,"w",zipfile.ZIP_DEFLATED) as z:
    for folder in ["src", "gradle/wrapper", "research/caribou-sven/upstream/src/main/java/fr/siroz/cariboustonks/features/slayers/sven"]:
        for f in (root/folder).rglob("*"):
            if f.is_file(): z.write(f,f.relative_to(root))
    for name in ["build.gradle","settings.gradle","gradle.properties","gradlew","gradlew.bat","README.md","THIRD-PARTY-NOTICES.md","LICENSE-AUDIT.md","research/caribou-sven/SOURCE.md","research/caribou-sven/pack-source.py","research/caribou-sven/upstream/LICENSE"]:
        z.write(root/name,name)
print(out)
