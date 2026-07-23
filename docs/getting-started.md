# Getting started

Dynamic Brewing replaces the brewing stand's hard-coded transformation lookup with Minecraft's recipe manager. Its recipe type and serializer are both registered as `dynamic_brewing:brewing`.

The replacement also applies to runtime consumers of the level's `PotionBrewing` service, allowing compatible modded brewing machines to use the same reloadable recipe set.

## Requirements

- Minecraft 1.21.2 or 1.21.3
- NeoForge 21.1.242 or newer
- JEI and KubeJS integrations are unavailable on this branch

Install Dynamic Brewing like any other NeoForge mod. Use datapacks for recipe additions and removals on this branch.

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
- Use datapacks for pack-specific additions and removals.
- Read [compatibility](compatibility.md) before combining Dynamic Brewing with another brewing overhaul.
