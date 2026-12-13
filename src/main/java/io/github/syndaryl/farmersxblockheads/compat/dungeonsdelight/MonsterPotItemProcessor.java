package io.github.syndaryl.farmersxblockheads.compat.dungeonsdelight;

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
import net.yirmiri.dungeonsdelight.common.block.monster_pot.MonsterPotRecipe;

import java.util.List;
import java.util.Optional;

/**
 * CFB's pot processor, which moves ingredients into the pot. CFB only checks "would the pot still cook
 * this recipe with what's already in it?" for FD's own recipe class, so this adds that check for
 * {@link MonsterPotRecipe}. Without it, leftovers could block the recipe and strand the ingredients.
 */
public class MonsterPotItemProcessor extends FarmersDelightCookingPotItemProcessor {
    private static final KitchenOperation OBSTRUCTED = new KitchenOperation() {
        @Override
        public Optional<Component> getFeedback() {
            return Optional.of(Component.translatable("gui.cookingforblockheads.cooking_pot_obstructed").withStyle(ChatFormatting.RED));
        }
    };

    private final Level level;
    private final IItemHandler inputHandler;

    public MonsterPotItemProcessor(RecipeType<?> recipeType, Level level, IItemHandler inputHandler) {
        super(recipeType, level, inputHandler);
        this.level = level;
        this.inputHandler = inputHandler;
    }

    @Override
    public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        if (recipe instanceof MonsterPotRecipe monsterRecipe && isObstructed(monsterRecipe, ingredientTokens)) {
            return OBSTRUCTED;
        }
        return super.processRecipe(recipe, ingredientTokens);
    }

    /** Simulates the insert on a copy of the input slots and asks the recipe if it would still match. */
    private boolean isObstructed(MonsterPotRecipe recipe, List<IngredientToken> ingredientTokens) {
        final ItemStackHandler sim = new ItemStackHandler(MonsterPotRecipe.INPUT_SLOTS);
        for (int i = 0; i < MonsterPotRecipe.INPUT_SLOTS; i++) {
            sim.setStackInSlot(i, inputHandler.getStackInSlot(i).copy());
        }
        for (int i = 0; i < ingredientTokens.size(); i++) {
            final ItemStack one = ingredientTokens.get(i).peek().copyWithCount(1);
            if (!sim.insertItem(KitchenCookingPotRecipeHandler.mapIngredientToSlot(i), one, false).isEmpty()) {
                return true;
            }
        }
        return !recipe.matches(new RecipeWrapper(sim), level);
    }
}
