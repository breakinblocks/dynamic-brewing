# Getting started

Dynamic Brewing replaces the brewing stand's hard-coded transformation lookup with Minecraft's recipe manager. Its recipe type and serializer are both registered as `dynamic_brewing:brewing`.

The replacement also applies to runtime consumers of the level's `PotionBrewing` service, allowing compatible modded brewing machines to use the same reloadable recipe set.

## Requirements

- Minecraft 26.2
- NeoForge 26.2.0.32-beta or newer
- JEI 30.13 is optional
- KubeJS runtime support is currently unavailable and unverified

Install Dynamic Brewing like any other NeoForge mod. JEI may be omitted when its integration is not needed. KubeJS integration is retained in this branch, but KubeJS had not published a Minecraft 26.2 artifact when this port was prepared.

## Adding a recipe

Place recipe JSON in a datapack under:

```text
data/<namespace>/recipe/<path>.json
```

For example, `data/example/recipe/brewing/apple_to_diamond.json` has the recipe ID `example:brewing/apple_to_diamond`.

```json
{
  "type": "dynamic_brewing:brewing",
  "input": { "item": "minecraft:apple" },
  "ingredient": { "item": "minecraft:stick" },
  "result": { "id": "minecraft:diamond", "count": 1 }
}
```

Run `/reload` after changing a datapack. Recipes are looked up when a brew completes, so reloading while a stand is active can affect that operation's result.

## Next steps

- Use [datapack recipes](datapack-recipes.md) for portable, declarative content.
- Use datapacks for pack-specific additions and removals until native KubeJS support is available.
- Read [compatibility](compatibility.md) before combining Dynamic Brewing with another brewing overhaul.
