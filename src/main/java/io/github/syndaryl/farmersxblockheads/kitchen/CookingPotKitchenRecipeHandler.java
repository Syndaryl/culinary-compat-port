package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.compat.KitchenCookingPotRecipeHandler;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import java.util.List;

/**
 * One click per stage: if the pot has a finished meal, the click serves it (and nothing else);
 * otherwise it moves the ingredients in, as CFB does. Shift-click repeats the click, so it serves
 * first and then queues as many batches as the kitchen allows.
 */
public class CookingPotKitchenRecipeHandler extends KitchenCookingPotRecipeHandler {
    @Override
    public ItemStack assemble(CraftingContext context, CookingPotRecipe recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        return serveOrCook(context, recipe, ingredientTokens);
    }

    /** Shared by every pot handler: serve a finished meal if there is one, else move the ingredients in. */
    public static ItemStack serveOrCook(CraftingContext context, Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        for (KitchenItemProcessor processor : context.getItemProcessors()) {
            if (!processor.canProcess(recipe.getType())) {
                continue;
            }
            if (processor instanceof PotProcessor pot && pot.hasFinishedMeal()) {
                context.notify(pot.serve(context));
            } else {
                context.notify(processor.processRecipe(recipe, ingredientTokens));
            }
            return ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }
}
