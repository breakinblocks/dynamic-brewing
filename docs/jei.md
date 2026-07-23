# JEI integration

> JEI integration is not included on the Minecraft 1.21.2–1.21.3 branch because no compatible JEI artifact was published. The remainder of this page describes the integration available on supported branches.

JEI is optional. When installed, Dynamic Brewing makes JEI's Brewing category mirror the recipes currently loaded as `dynamic_brewing:brewing`.

This means:

- datapack and KubeJS recipes appear after recipe reload;
- removed recipes disappear;
- component-aware stacks retain their components;
- non-potion items can be displayed in the Brewing category;
- dynamic potion results expand into concrete regular, splash, and lingering variants;
- standard recipes registered through NeoForge's brewing event are included;
- JEI's independently generated brewing entries are hidden because they may not represent server behavior.

Custom ingredient types must expose representative item stacks to JEI. A recipe whose input or ingredient has no displayable stacks is still usable by the server but cannot be shown in the standard Brewing category.

## Brewing steps

Dynamic Brewing calculates the shortest path through the concrete loaded recipe graph. Inputs not produced by another brewing recipe are roots at step 0, and each brewing operation adds one step. Water Potion → Awkward Potion is therefore step 1, as is a standalone Apple → Diamond recipe. Regular, splash, and lingering variants are resolved separately, so container conversions contribute to the displayed path length.

Disconnected cycles display `?` unless one recipe supplies an explicit `steps` value. Datapack recipes use the optional `steps` field, while KubeJS recipes use `.steps(number)`. The override changes JEI presentation only.

Restart the client after first installing JEI or Dynamic Brewing. Later datapack and KubeJS changes can be applied with `/reload`.
