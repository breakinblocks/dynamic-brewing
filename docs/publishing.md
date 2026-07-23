# Publishing

Dynamic Brewing follows the same release process as BEER: `publishMods` uploads the release to CurseForge and also publishes the Maven artifact when Maven credentials are present.

## Version and changelog

Set the release number in `gradle.properties`:

```properties
mod_version=0.1.0
```

Create a matching, non-empty changelog at `metadata/changelogs/<mod_version>.md`. The changelog must mention the exact `mod_version`. Published Maven coordinates use the Minecraft-prefixed version, for example:

```text
com.breakinblocks:dynamic-brewing:26.1.2-0.1.0
```

Versions ending in `-SNAPSHOT` publish to the BreakinBlocks snapshot repository; all other versions publish to the release repository.

## Credentials and project metadata

Provide these environment variables in CI or the shell that runs Gradle:

- `CURSEFORGE_TOKEN`: CurseForge upload token
- `CURSEFORGE_PROJECT_ID`: numeric Dynamic Brewing project ID
- `MAVEN_USER`: BreakinBlocks Maven username
- `MAVEN_TOKEN`: BreakinBlocks Maven token

`CURSEFORGE_PROJECT_SLUG` is optional and defaults to `dynamic-brewing`. The project ID and slug may instead be supplied as `curseforge_project_id` and `curseforge_project_slug` Gradle properties.

For local CurseForge testing, `.env` may contain `CURSEFORGE_TOKEN`, `CURSEFORGE_PROJECT_ID`, and `CURSEFORGE_PROJECT_SLUG`. The file is ignored by Git and must never be committed.

## Publish

Run the complete release task:

```shell
./gradlew publishMods
```

The task validates the CurseForge project identity and `metadata/changelogs/<mod_version>.md` before uploading. The CurseForge file is marked as required on both client and server, while JEI and KubeJS are declared as optional relations. When `MAVEN_USER` is present, `publishMods` also runs `publishMavenJavaPublicationToBreakInBlocksRepository`.

To publish only the Maven artifact:

```shell
./gradlew publishMavenJavaPublicationToBreakInBlocksRepository
```
