package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import vectorwing.farmersdelight.common.crafting.DoughRecipe;
import vectorwing.farmersdelight.common.registry.ModItems;

/**
 * FD's water dough is a special recipe with no fixed result, so CFB skipped it. Giving it the result
 * it always makes lets the kitchen list it; it stays hidden from the recipe book as a special recipe.
 */
@Mixin(DoughRecipe.class)
public abstract class DoughRecipeMixin {
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(ModItems.WHEAT_DOUGH.get());
    }
}
