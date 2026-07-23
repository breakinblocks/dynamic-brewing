# Datapack recipes

## Format

```json
{
  "type": "dynamic_brewing:brewing",
  "input": { "item": "minecraft:apple" },
  "ingredient": { "item": "minecraft:stick" },
  "result": {
    "id": "minecraft:diamond",
    "count": 1
  }
}
```

- `input` is an item ingredient for one of the three bottle slots.
- `ingredient` is an item ingredient for the top brewing ingredient slot.
- `result` is a static item stack or one of Dynamic Brewing's input-aware result types.
- `steps` is an optional non-negative JEI display override. When omitted, the shortest recipe path is inferred.

Both inputs use Minecraft's `Ingredient` codec, so item tags and NeoForge custom ingredient types are supported.

## Component-aware potions

This recipe accepts only a Water Potion and produces an Awkward Potion:

```json
{
  "type": "dynamic_brewing:brewing",
  "input": {
    "type": "neoforge:components",
    "items": [
      "minecraft:potion",
      "minecraft:splash_potion",
      "minecraft:lingering_potion"
    ],
    "components": {
      "minecraft:potion_contents": "minecraft:water"
    }
  },
  "ingredient": { "item": "minecraft:nether_wart" },
  "result": {
    "type": "dynamic_brewing:potion",
    "potion": "minecraft:awkward"
  }
}
```

`dynamic_brewing:potion` keeps the input container item and replaces its base potion. The same recipe therefore produces a regular, splash, or lingering Awkward Potion according to the matched input.

## Generic container conversion

```json
{
  "type": "dynamic_brewing:brewing",
  "input": { "item": "minecraft:potion" },
  "ingredient": { "item": "minecraft:gunpowder" },
  "result": {
    "type": "dynamic_brewing:potion_container",
    "item": "minecraft:splash_potion"
  }
}
```

`dynamic_brewing:potion_container` changes the container and carries over the input's base potion. It is suitable for generic conversions and automatically supports potion types registered by other mods.

Both dynamic outputs intentionally follow vanilla transformation behavior: they create a fresh potion stack from the base potion and do not copy unrelated input components or custom effects.

## Component-bearing output

```json
{
  "type": "dynamic_brewing:brewing",
  "input": { "item": "minecraft:apple" },
  "ingredient": { "item": "minecraft:stick" },
  "result": {
    "id": "minecraft:diamond",
    "count": 1,
    "components": {
      "minecraft:custom_name": "\"Data-brewed Diamond\""
    }
  }
}
```

The result stack is copied when brewed, so its components are preserved.

## Optional JEI step override

```json
{
  "type": "dynamic_brewing:brewing",
  "input": { "item": "minecraft:apple" },
  "ingredient": { "item": "minecraft:stick" },
  "result": { "id": "minecraft:diamond", "count": 1 },
  "steps": 1
}
```

The field affects JEI presentation only. It does not change brewing time or gameplay behavior.

An explicit value also establishes the displayed distance of that recipe's output, so recipes further down the same chain can be inferred from it.

## Replacing recipes

Recipe IDs follow normal datapack priority rules. A higher-priority datapack can replace a recipe by declaring the same ID. KubeJS can remove recipes by ID, namespace, input, or output.

Avoid multiple recipes that match the same input and ingredient. Minecraft's recipe manager returns one matching recipe, but overlapping recipe order is not a stable prioritization mechanism.

## Built-in recipes

Dynamic Brewing supplies 65 Minecraft-owned recipe files below `data/minecraft/recipe/brewing/`: 63 potion transformations plus generic splash and lingering conversions. They are grouped into `base`, `awkward`, `corrupted`, `long`, `strong`, `splash`, and `lingering` paths. A datapack or KubeJS script can replace or remove them like any other recipe.
