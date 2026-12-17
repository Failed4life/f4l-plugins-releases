# F4L Plugins - Releases

Binaries for the F4L RuneLite plugins. The F4L Plugin Loader reads `plugins.json` from this repository and
downloads the listed jars from `release/` automatically.

## Updating (maintainer)
1. Copy the new jar into `release/` (name format `name-1.2.3.jar`; only the highest version per plugin is listed).
2. From the repository root run `java UpdateManifest.java` (JDK 11+). It rewrites `plugins.json` with SHA-256 hashes.
3. Commit and push. Users get the update next time RuneLite starts.

To pull a plugin without deleting its jar, add `"disabled": true` to its entry in `plugins.json`.
