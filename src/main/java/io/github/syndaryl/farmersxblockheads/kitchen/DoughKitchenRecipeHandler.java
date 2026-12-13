package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.crafting.AbstractKitchenCraftingRecipeHandler;
import vectorwing.farmersdelight.common.crafting.DoughRecipe;

/**
 * Crafts FD's water dough like any shapeless recipe. FD's remainder keeps the water bucket, so a bucket
 * from storage goes back full and a CFB sink just supplies the water.
 */
public class DoughKitchenRecipeHandler extends AbstractKitchenCraftingRecipeHandler<DoughRecipe> {
    @Override
    public int mapToMatrixSlot(DoughRecipe recipe, int ingredientIndex) {
        return ingredientIndex;
    }
}
