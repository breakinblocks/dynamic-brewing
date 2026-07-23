package com.breakinblocks.dynamic_brewing;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSnapshot;
import java.util.List;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;
import org.jetbrains.annotations.Nullable;

public interface PotionBrewingAccess {
    List<IBrewingRecipe> dynamicBrewing$getNeoForgeRecipes();

    void dynamicBrewing$setLevel(Level level);

    @Nullable
    Level dynamicBrewing$getLevel();

    BrewingRecipeSnapshot dynamicBrewing$getSnapshot(Level level);
}
