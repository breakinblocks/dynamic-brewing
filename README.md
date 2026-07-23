# Dynamic Brewing

Dynamic Brewing makes brewing stand recipes data-driven on Minecraft 1.21.6 with NeoForge. Vanilla brewing is supplied as normal recipe JSON and datapacks can replace it.

## Features

- the complete vanilla brewing graph represented by 65 data-driven recipes
- generic potion-container conversions that also support modded potion contents
- compatibility for machines using Minecraft's `PotionBrewing` service or NeoForge brewing recipes
- indexed brewing lookups rebuilt automatically after server reloads and client recipe sync
- component-aware inputs and full `ItemStack` outputs
- datapack reload support

## Documentation

- [Documentation index](docs/README.md)
- [Getting started](docs/getting-started.md)
- [Datapack recipes](docs/datapack-recipes.md)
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
