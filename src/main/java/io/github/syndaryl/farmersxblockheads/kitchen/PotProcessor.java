package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.CacheHint;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProvider;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * A heated pot in the kitchen. Cooking moves the ingredients into the pot (CFB's processor, with our
 * {@link CheckedPotItemProcessor} checks); serving plates a finished meal with containers from the kitchen
 * and gives it to the player.
 */
public record PotProcessor(PotSlots pot, CheckedPotItemProcessor cooking) implements KitchenItemProcessor {
    public static final String SERVED = "gui.farmers_x_blockheads.served";
    public static final String SERVED_PARTLY = "gui.farmers_x_blockheads.served_partly";
    public static final String NEEDS_CONTAINER = "gui.farmers_x_blockheads.needs_container";
    public static final String MOVED_TO_POT = "gui.farmers_x_blockheads.moved_to_pot";
    public static final String HOLDING_MEAL = "gui.farmers_x_blockheads.holding_meal";

    @Override
    public boolean canProcess(RecipeType<?> recipeType) {
        return cooking.canProcess(recipeType);
    }

    @Override
    public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        final KitchenOperation operation = cooking.processRecipe(recipe, ingredientTokens);
        return operation == CheckedPotItemProcessor.MOVED
                ? feedback(Component.translatable(MOVED_TO_POT, pot.name()).withStyle(ChatFormatting.YELLOW)) : operation;
    }

    /** A meal waiting to be plated, or plated meals already moved to the output slot. */
    public boolean hasFinishedMeal() {
        return !inv().getStackInSlot(pot.mealSlot()).isEmpty() || !inv().getStackInSlot(pot.outputSlot()).isEmpty();
    }

    /** Whether the pot holds the meal this recipe makes, ready to serve. */
    public boolean holdsMealFor(ItemStack result) {
        return pot.holds(result);
    }

    /** Why the pot can't start this recipe now, or null if it can. Changes nothing. */
    @Nullable
    public Component refusal(Recipe<?> recipe, List<IngredientToken> ingredientTokens, ItemStack result) {
        final ItemStack meal = pot.meal();
        // A meal the recipe itself uses up (as an ingredient for this stage) doesn't block the pot.
        final boolean mealUsedUp = meal.getCount() <= PotMealProvider.servingsFrom(ingredientTokens, pot.inv());
        if (!meal.isEmpty() && !mealUsedUp && !ItemStack.isSameItem(meal, pot.mealFor().apply(result))) {
            return Component.translatable(HOLDING_MEAL, pot.name(), meal.getHoverName());
        }
        return cooking.refusal(recipe, ingredientTokens, pot.name());
    }

    private ItemStackHandler inv() {
        return pot.inv();
    }

    /** Serves everything finished in the pot to the player. Moves no ingredients. */
    public KitchenOperation serve(CraftingContext context) {
        int served = 0;
        Component name = null;

        final ItemStackHandler inv = inv();
        final int mealSlot = pot.mealSlot();
        final ItemStack output = inv.extractItem(pot.outputSlot(), 64, false);
        if (!output.isEmpty()) {
            served += output.getCount();
            name = output.getHoverName();
            give(context, output);
        }

        final ItemStack meal = inv.getStackInSlot(mealSlot);
        final ItemStack container = pot.container().get();
        int unplated = 0;
        if (!meal.isEmpty()) {
            final int wanted = meal.getCount();
            final int plated = container.isEmpty() ? wanted : takeContainers(context, container, wanted);
            unplated = wanted - plated;
            if (plated > 0) {
                final ItemStack plates = inv.extractItem(mealSlot, plated, false);
                served += plates.getCount();
                name = plates.getHoverName();
                give(context, plates);
            } else {
                name = meal.getHoverName();
            }
        }

        if (served == 0) {
            return feedback(Component.translatable(NEEDS_CONTAINER, unplated, container.getHoverName(), name).withStyle(ChatFormatting.RED));
        }
        if (unplated > 0) {
            return feedback(Component.translatable(SERVED_PARTLY, served, name, unplated, container.getHoverName()).withStyle(ChatFormatting.YELLOW));
        }
        return feedback(Component.translatable(SERVED, served, name).withStyle(ChatFormatting.GREEN));
    }

    /** Takes up to {@code count} containers: first any already in the pot's container slot, then from the kitchen. */
    private int takeContainers(CraftingContext context, ItemStack container, int count) {
        int taken = 0;
        if (ItemStack.isSameItemSameComponents(inv().getStackInSlot(pot.containerSlot()), container)) {
            taken += inv().extractItem(pot.containerSlot(), count, false).getCount();
        }
        for (KitchenItemProvider provider : context.getItemProviders()) {
            while (taken < count) {
                final IngredientToken token = provider.findIngredient(container, List.of(), CacheHint.NONE);
                if (token == null || token == IngredientToken.EMPTY || token.consume().isEmpty()) {
                    break;
                }
                taken++;
            }
        }
        return taken;
    }

    /** Into the player's inventory, else at their feet; with no player, back into the pot's output slot. */
    private void give(CraftingContext context, ItemStack stack) {
        final ItemStack rest = context.restore(stack);
        if (!rest.isEmpty()) {
            inv().insertItem(pot.outputSlot(), rest, false);
        }
    }

    public static KitchenOperation feedback(Component message) {
        return new KitchenOperation() {
            @Override
            public Optional<Component> getFeedback() {
                return Optional.of(message);
            }
        };
    }
}
