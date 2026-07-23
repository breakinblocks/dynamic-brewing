# Troubleshooting

## `NoClassDefFoundError: BrewingHooks`

Fully stop Minecraft and rebuild with:

```powershell
.\gradlew.bat clean build
```

Hot reload cannot introduce a newly compiled Java class into an already running client.

## A potion ingredient matches too broadly

`'minecraft:potion'` matches every potion stack because it ignores components. Include a component filter:

```js
'minecraft:potion[potion_contents={potion:"minecraft:water"}]'
```

Use Minecraft's data component syntax to inspect and reproduce the exact stack representation.

## A clean build cannot delete `build/`

A running Minecraft or Gradle process may have NeoForge artifacts open. Stop the client and try the clean build again.

On Windows, also stop stale Gradle workers before retrying:

```powershell
.\gradlew.bat --stop
.\gradlew.bat clean build
```
