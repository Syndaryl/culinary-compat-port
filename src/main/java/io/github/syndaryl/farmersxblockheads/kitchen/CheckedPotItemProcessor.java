package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.blay09.mods.cookingforblockheads.compat.FarmersDelightCookingPotItemProcessor;
import net.blay09.mods.cookingforblockheads.compat.KitchenCookingPotRecipeHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.util.List;
import java.util.Optional;

/**
 * CFB's pot processor (moves ingredients into the input slots) for addon pots laid out like FD's,
 * such as DD's monster pot and ED's juicer. CFB only checks "would the pot still match this recipe with
 * what's already in it?" for FD's own recipe class, so this adds that check for any recipe of
 * {@code recipeType} that matches on a {@link RecipeWrapper}. Without it, leftovers could block the
 * recipe and strand the ingredients.
 */
public class CheckedPotItemProcessor extends FarmersDelightCookingPotItemProcessor {
    private static final KitchenOperation OBSTRUCTED = new KitchenOperation() {
        @Override
        public Optional<Component> getFeedback() {
            return Optional.of(Component.translatable("gui.cookingforblockheads.cooking_pot_obstructed").withStyle(ChatFormatting.RED));
        }
    };

    private final RecipeType<?> recipeType;
    private final Level level;
    private final IItemHandler inputHandler;
    private final int inputSlots;

    public CheckedPotItemProcessor(RecipeType<?> recipeType, Level level, IItemHandler inputHandler, int inputSlots) {
        super(recipeType, level, inputHandler);
        this.recipeType = recipeType;
        this.level = level;
        this.inputHandler = inputHandler;
        this.inputSlots = inputSlots;
    }

    @Override
    public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        if (recipe.getType() == recipeType && isObstructed(recipe, ingredientTokens)) {
            return OBSTRUCTED;
        }
        return super.processRecipe(recipe, ingredientTokens);
    }

    /** Simulates the insert on a copy of the input slots and asks the recipe if it would still match. */
    @SuppressWarnings("unchecked")
    private boolean isObstructed(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        final ItemStackHandler sim = new ItemStackHandler(inputSlots);
        for (int i = 0; i < inputSlots; i++) {
            sim.setStackInSlot(i, inputHandler.getStackInSlot(i).copy());
        }
        for (int i = 0; i < ingredientTokens.size(); i++) {
            final int slot = KitchenCookingPotRecipeHandler.mapIngredientToSlot(i);
            final ItemStack one = ingredientTokens.get(i).peek().copyWithCount(1);
            if (slot >= inputSlots || !sim.insertItem(slot, one, false).isEmpty()) {
                return true;
            }
        }
        try {
            return !((Recipe<RecipeWrapper>) recipe).matches(new RecipeWrapper(sim), level);
        } catch (ClassCastException e) {
            return false; // Not a RecipeWrapper recipe: fall back to CFB's own insert check.
        }
    }
}
