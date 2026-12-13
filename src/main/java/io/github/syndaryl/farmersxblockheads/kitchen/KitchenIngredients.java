package io.github.syndaryl.farmersxblockheads.kitchen;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;

/**
 * The ingredient list the kitchen sees for a recipe. CFB builds its ingredient search, missing-item
 * marks and 3x3 preview from {@code Recipe.getIngredients()}; FD's cutting recipe leaves the tool out
 * of that list, so the kitchen mixins route the call through here to add it.
 *
 * <p>Order matters: index 0 is the item to cut, index 1 is the tool.
 * {@link CuttingBoardKitchenRecipeHandler} relies on it.
 */
public final class KitchenIngredients {
    public static final int CUTTING_INPUT = 0;
    public static final int CUTTING_TOOL = 1;

    private KitchenIngredients() {
    }

    public static NonNullList<Ingredient> extend(Recipe<?> recipe, NonNullList<Ingredient> original) {
        if (recipe instanceof CuttingBoardRecipe cutting && original.size() == 1) {
            final NonNullList<Ingredient> extended = NonNullList.create();
            extended.add(original.get(0));
            extended.add(cutting.getTool());
            return extended;
        }
        return original;
    }
}
