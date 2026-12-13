package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.blay09.mods.cookingforblockheads.crafting.KitchenSmeltingRecipeHandler;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;

import java.util.List;

/**
 * Like CFB's smelting handler, but a busy skillet or stove (or one that can't cook the item) passes the
 * click on to the next cooker in the kitchen instead of swallowing it. CFB ovens behave as before.
 */
public class SmeltingKitchenRecipeHandler extends KitchenSmeltingRecipeHandler {
    @Override
    public ItemStack assemble(CraftingContext context, SmeltingRecipe recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        KitchenOperation refusal = null;
        for (KitchenItemProcessor processor : context.getItemProcessors()) {
            if (!processor.canProcess(recipe.getType())) {
                continue;
            }
            if (processor instanceof FireCookingProcessor fire) {
                final FireCookingProcessor.Result result = fire.tryCook(ingredientTokens);
                if (!result.accepted()) {
                    refusal = result.operation();
                    continue;
                }
                context.notify(result.operation());
            } else {
                context.notify(processor.processRecipe(recipe, ingredientTokens));
            }
            return ItemStack.EMPTY;
        }
        if (refusal != null) {
            context.notify(refusal);
        }
        return ItemStack.EMPTY;
    }
}
