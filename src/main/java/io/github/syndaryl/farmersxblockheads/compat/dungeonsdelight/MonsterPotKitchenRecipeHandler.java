package io.github.syndaryl.farmersxblockheads.compat.dungeonsdelight;

import io.github.syndaryl.farmersxblockheads.kitchen.CookingPotKitchenRecipeHandler;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenRecipeHandler;
import net.blay09.mods.cookingforblockheads.compat.KitchenCookingPotRecipeHandler;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.yirmiri.dungeonsdelight.common.block.monster_pot.MonsterPotRecipe;

import java.util.List;

/** Monster pot recipes in the kitchen: serve a finished meal, else move the ingredients into the pot. */
public class MonsterPotKitchenRecipeHandler implements KitchenRecipeHandler<MonsterPotRecipe> {
    @Override
    public int mapToMatrixSlot(MonsterPotRecipe recipe, int ingredientIndex) {
        return KitchenCookingPotRecipeHandler.mapIngredientToSlot(ingredientIndex);
    }

    @Override
    public ItemStack assemble(CraftingContext context, MonsterPotRecipe recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        return CookingPotKitchenRecipeHandler.serveOrCook(context, recipe, ingredientTokens, registryAccess);
    }
}
