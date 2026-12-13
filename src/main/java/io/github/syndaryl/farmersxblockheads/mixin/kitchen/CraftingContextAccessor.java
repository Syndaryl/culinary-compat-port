package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** CFB's CraftingContext keeps the crafting player private; the cutting handler needs it for tool damage. */
@Mixin(CraftingContext.class)
public interface CraftingContextAccessor {
    @Accessor("player")
    @Nullable
    Player farmers_x_blockheads$getPlayer();
}
