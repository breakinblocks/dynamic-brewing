# Dynamic Brewing

> This branch targets Minecraft 1.21.2–1.21.3. JEI and KubeJS did not publish
> compatible builds for this short-lived version range, so their optional
> integrations are intentionally unavailable here; datapack brewing remains
> fully supported.

Dynamic Brewing makes brewing stand recipes data-driven on Minecraft 1.21.2–1.21.3 with NeoForge. Vanilla brewing is supplied as normal recipe JSON, and datapacks can replace it. JEI and KubeJS integrations are unavailable on this branch.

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
