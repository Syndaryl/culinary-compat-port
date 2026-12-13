package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.compat.KitchenCookingPotRecipeHandler;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import java.util.List;

/**
 * One click per stage, for every pot in the kitchen (FD's and the addons'):
 * <ol>
 *   <li>If a pot holds the meal this recipe makes, serve it.</li>
 *   <li>Else start the recipe in the first pot that can take it (heated, free, enough slots).</li>
 *   <li>Else, if some pot holds another finished meal, serve that one, which frees the pot.</li>
 *   <li>Else say why no pot could take it.</li>
 * </ol>
 * Shift-click repeats the click, so it serves first and then queues as many batches as the kitchen allows.
 * Replaces CFB's handler, which only ever tries the first pot.
 */
public class CookingPotKitchenRecipeHandler extends KitchenCookingPotRecipeHandler {
    public static final String NO_POT = "gui.farmers_x_blockheads.no_free_pot";

    @Override
    public ItemStack assemble(CraftingContext context, CookingPotRecipe recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        return serveOrCook(context, recipe, ingredientTokens, registryAccess);
    }

    /** Shared by every pot recipe handler. Always returns EMPTY: the result stays in (or comes from) the pot. */
    public static ItemStack serveOrCook(CraftingContext context, Recipe<?> recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        final List<KitchenItemProcessor> pots = context.getItemProcessors().stream()
                .filter(processor -> processor.canProcess(recipe.getType())).toList();
        final ItemStack result = recipe.getResultItem(registryAccess);

        for (KitchenItemProcessor processor : pots) {
            if (processor instanceof PotProcessor pot && pot.holdsMealFor(result)) {
                context.notify(pot.serve(context));
                return ItemStack.EMPTY;
            }
        }

        Component reason = null;
        for (KitchenItemProcessor processor : pots) {
            if (processor instanceof PotProcessor pot) {
                final Component refusal = pot.refusal(recipe, ingredientTokens, result);
                if (refusal != null) {
                    reason = refusal;
                    continue;
                }
            }
            context.notify(processor.processRecipe(recipe, ingredientTokens));
            return ItemStack.EMPTY;
        }

        for (KitchenItemProcessor processor : pots) {
            if (processor instanceof PotProcessor pot && pot.hasFinishedMeal()) {
                context.notify(pot.serve(context));
                return ItemStack.EMPTY;
            }
        }

        context.notify(PotProcessor.feedback((reason != null ? reason.copy() : Component.translatable(NO_POT)).withStyle(ChatFormatting.RED)));
        return ItemStack.EMPTY;
    }
}
