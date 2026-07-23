package com.breakinblocks.dynamic_brewing;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/** Associates Minecraft's context-free brewing service with its active level. */
public final class BrewingContext {
    private BrewingContext() {}

    public static void register(PotionBrewing brewing, Level level) {
        if (brewing instanceof PotionBrewingAccess access) {
            access.dynamicBrewing$setLevel(level);
        }
    }

    @Nullable
    public static Level find(PotionBrewing brewing) {
        if (brewing instanceof PotionBrewingAccess access) {
            Level level = access.dynamicBrewing$getLevel();
            if (level != null) {
                return level;
            }
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.potionBrewing() != brewing) {
            return null;
        }

        Level level = server.getLevel(Level.OVERWORLD);
        if (level != null) {
            register(brewing, level);
        }
        return level;
    }
}
