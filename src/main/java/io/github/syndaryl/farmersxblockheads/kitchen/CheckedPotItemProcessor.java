package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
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

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Moves a recipe's ingredients into a pot's input slots, as CFB's own FD pot processor does, for any pot
 * laid out like FD's (FD's pot, DD's monster pot, ED's juicer, MD's copper pot). Unlike CFB's, it knows how
 * many input slots the pot has, and checks for every recipe of {@code recipeType} that matches on a
 * {@link RecipeWrapper} whether the pot would still cook it with what's already inside. Without that,
 * leftovers could block the recipe and strand the ingredients.
 */
public class CheckedPotItemProcessor implements KitchenItemProcessor {
    /** Returned when the ingredients went in; {@link PotProcessor} turns it into a message naming the pot. */
    public static final KitchenOperation MOVED = new KitchenOperation() {
        @Override
        public Optional<Component> getFeedback() {
            return Optional.of(Component.translatable("gui.cookingforblockheads.moved_to_cooking_pot").withStyle(ChatFormatting.YELLOW));
        }
    };

    private static final KitchenOperation MISSING = new KitchenOperation() {
        @Override
        public Optional<Component> getFeedback() {
            return Optional.of(Component.translatable(UNSUPPORTED_INGREDIENT).withStyle(ChatFormatting.RED));
        }
    };
    private static final KitchenOperation OBSTRUCTED = new KitchenOperation() {
        @Override
        public Optional<Component> getFeedback() {
            return Optional.of(Component.translatable("gui.cookingforblockheads.cooking_pot_obstructed").withStyle(ChatFormatting.RED));
        }
    };

    public static final String TOO_MANY_INGREDIENTS = "gui.farmers_x_blockheads.too_many_ingredients";
    public static final String UNSUPPORTED_INGREDIENT = "gui.farmers_x_blockheads.unsupported_ingredient";
    public static final String STILL_COOKING = "gui.farmers_x_blockheads.still_cooking";

    private final RecipeType<?> recipeType;
    private final Level level;
    private final IItemHandler inputHandler;
    private final int inputSlots;

    public CheckedPotItemProcessor(RecipeType<?> recipeType, Level level, IItemHandler inputHandler, int inputSlots) {
        this.recipeType = recipeType;
        this.level = level;
        this.inputHandler = inputHandler;
        this.inputSlots = inputSlots;
    }

    /**
     * Why this pot can't take the recipe right now, or null if it can. Changes nothing.
     *
     * @param potName the pot's name, for the message
     */
    @Nullable
    public Component refusal(Recipe<?> recipe, List<IngredientToken> ingredientTokens, Component potName) {
        if (ingredientTokens.size() > inputSlots) {
            return Component.translatable(TOO_MANY_INGREDIENTS, potName, inputSlots);
        }
        if (ingredientTokens.stream().anyMatch(token -> token.peek().isEmpty())) {
            // CFB can't fetch some ingredient types (such as NeoForge's "difference" ingredients) and leaves a
            // gap. The pot would never cook the rest, so don't strand them in it.
            return Component.translatable(UNSUPPORTED_INGREDIENT);
        }
        if (isObstructed(recipe, ingredientTokens)) {
            return Component.translatable(STILL_COOKING, potName);
        }
        return null;
    }

    @Override
    public boolean canProcess(RecipeType<?> type) {
        return type == recipeType;
    }

    @Override
    public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        if (ingredientTokens.size() > inputSlots || ingredientTokens.stream().anyMatch(token -> token.peek().isEmpty())
                || isObstructed(recipe, ingredientTokens)) {
            return OBSTRUCTED;
        }
        // Take everything first: CFB sometimes hands out a token whose item is gone (two ingredients matched
        // to the same single item, or an ingredient type it can't fetch). Then put it all back rather than
        // leave a pot with an incomplete recipe it will never cook.
        final List<ItemStack> taken = new ArrayList<>();
        for (IngredientToken token : ingredientTokens) {
            final ItemStack stack = token.consume();
            if (stack.isEmpty()) {
                giveBack(ingredientTokens, taken, 0);
                return MISSING;
            }
            taken.add(stack);
        }
        for (int i = 0; i < taken.size(); i++) {
            final ItemStack rest = inputHandler.insertItem(KitchenCookingPotRecipeHandler.mapIngredientToSlot(i), taken.get(i), false);
            if (!rest.isEmpty()) {
                ingredientTokens.get(i).restore(rest);
                giveBack(ingredientTokens, taken, i + 1);
                return OBSTRUCTED;
            }
        }
        return MOVED;
    }

    private static void giveBack(List<IngredientToken> tokens, List<ItemStack> taken, int from) {
        for (int i = from; i < taken.size(); i++) {
            tokens.get(i).restore(taken.get(i));
        }
    }

    /** Simulates the insert on a copy of the input slots and asks the recipe if it would still match. */
    @SuppressWarnings("unchecked")
    boolean isObstructed(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        // Recipes read a fixed number of slots (FD's reads 6) whatever the pot has, so pad the copy.
        final ItemStackHandler sim = new ItemStackHandler(Math.max(inputSlots, 6));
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
