package io.github.syndaryl.farmersxblockheads.compat.expandeddelight;

import ianm1647.expandeddelight.common.crafting.JuicerRecipe;
import io.github.syndaryl.farmersxblockheads.kitchen.CookingPotKitchenRecipeHandler;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenRecipeHandler;
import net.blay09.mods.cookingforblockheads.compat.KitchenCookingPotRecipeHandler;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Juicer recipes in the kitchen: serve a finished drink, else move the ingredients into the juicer. */
public class JuicerKitchenRecipeHandler implements KitchenRecipeHandler<JuicerRecipe> {
    @Override
    public int mapToMatrixSlot(JuicerRecipe recipe, int ingredientIndex) {
        return KitchenCookingPotRecipeHandler.mapIngredientToSlot(ingredientIndex);
    }

    @Override
    public ItemStack assemble(CraftingContext context, JuicerRecipe recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        return CookingPotKitchenRecipeHandler.serveOrCook(context, recipe, ingredientTokens, registryAccess);
    }
}
