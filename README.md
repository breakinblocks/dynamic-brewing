# Dynamic Brewing

Dynamic Brewing makes brewing stand recipes data-driven on Minecraft 26.2 with NeoForge. Vanilla brewing is supplied as normal recipe JSON, datapacks can replace it, and the optional JEI integration exposes the recipes used by the server. KubeJS runtime support is unavailable and unverified until KubeJS publishes a native Minecraft 26.2 artifact.

## Features

- the complete vanilla brewing graph represented by 65 data-driven recipes
- generic potion-container conversions that also support modded potion contents
- compatibility for machines using Minecraft's `PotionBrewing` service or NeoForge brewing recipes
- indexed brewing lookups rebuilt automatically after server reloads and client recipe sync
- component-aware inputs and full `ItemStack` outputs
- datapack reload support
- JEI displays the loaded recipe set and its shortest brewing paths

## Documentation

- [Documentation index](docs/README.md)
- [Getting started](docs/getting-started.md)
- [Datapack recipes](docs/datapack-recipes.md)
- [KubeJS compatibility status](docs/kubejs.md)
- [JEI integration](docs/jei.md)
- [Compatibility](docs/compatibility.md)
- [Development](docs/development.md)
- [Publishing](docs/publishing.md)
- [Troubleshooting](docs/troubleshooting.md)

## Minimal recipe

```json
{
  "type": "dynamic_brewing:brewing",
  "input": { "item": "minecraft:apple" },
  "ingredient": { "item": "minecraft:stick" },
  "result": { "id": "minecraft:diamond", "count": 1 }
}
```
