# Troubleshooting

## `NoClassDefFoundError: BrewingHooks`

Fully stop Minecraft and rebuild with:

```powershell
.\gradlew.bat clean build
```

Hot reload cannot introduce a newly compiled Java class into an already running client.

## A KubeJS recipe is rejected

Check `logs/kubejs/server.log`. Confirm that `add` receives arguments in this order:

```js
event.brewing.add(output, input, ingredient)
```

The output must resolve to one concrete item stack. The two inputs may be items, tags, component filters, or compound KubeJS ingredients.

## A potion ingredient matches too broadly

`'minecraft:potion'` matches every potion stack because it ignores components. Include a component filter:

```js
'minecraft:potion[potion_contents={potion:"minecraft:water"}]'
```

Use `/kubejs hand` to inspect the exact held item representation.

## JEI still shows stale recipes

Run `/reload` and reopen the JEI recipe view. If JEI itself or the integration was just installed, restart the client once so JEI can discover its plugins.

## A clean build cannot delete `build/`

A running Minecraft or Gradle process may have NeoForge artifacts open. Stop the client and try the clean build again.

On Windows, also stop stale Gradle workers before retrying:

```powershell
.\gradlew.bat --stop
.\gradlew.bat clean build
```

## GameTests use unexpected KubeJS recipes

Use the provided `runGameTestServer` task. Its `run/gameTest` working directory is isolated from the normal client and server KubeJS scripts.
