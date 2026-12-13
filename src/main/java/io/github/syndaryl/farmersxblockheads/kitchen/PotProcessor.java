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
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A heated cooking pot in the kitchen. Cooking is CFB's own processor (moves ingredients into the pot);
 * this adds serving: plating a finished meal with containers from the kitchen and giving it to the player.
 *
 * <p>Works for any pot laid out like FD's (meal display, container and output slots in one inventory),
 * such as Dungeons Delight's monster pot.
 *
 * @param container the container the current meal needs (empty if none)
 */
public record PotProcessor(ItemStackHandler inv, Supplier<ItemStack> container, int mealSlot, int containerSlot, int outputSlot,
                           KitchenItemProcessor cooking) implements KitchenItemProcessor {

    public static PotProcessor of(CookingPotBlockEntity pot, KitchenItemProcessor cooking) {
        return new PotProcessor(pot.getInventory(), pot::getContainer, CookingPotBlockEntity.MEAL_DISPLAY_SLOT,
                CookingPotBlockEntity.CONTAINER_SLOT, CookingPotBlockEntity.OUTPUT_SLOT, cooking);
    }

    public static final String SERVED = "gui.farmers_x_blockheads.served";
    public static final String SERVED_PARTLY = "gui.farmers_x_blockheads.served_partly";
    public static final String NEEDS_CONTAINER = "gui.farmers_x_blockheads.needs_container";

    @Override
    public boolean canProcess(RecipeType<?> recipeType) {
        return cooking.canProcess(recipeType);
    }

    @Override
    public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        return cooking.processRecipe(recipe, ingredientTokens);
    }

    /** A meal waiting to be plated, or plated meals FD already moved to the output slot. */
    public boolean hasFinishedMeal() {
        return !inv.getStackInSlot(mealSlot).isEmpty() || !inv.getStackInSlot(outputSlot).isEmpty();
    }

    /** Serves everything finished in the pot to the player. Moves no ingredients. */
    public KitchenOperation serve(CraftingContext context) {
        int served = 0;
        Component name = null;

        final ItemStack output = inv.extractItem(outputSlot, 64, false);
        if (!output.isEmpty()) {
            served += output.getCount();
            name = output.getHoverName();
            give(context, output);
        }

        final ItemStack meal = inv.getStackInSlot(mealSlot);
        final ItemStack container = this.container.get();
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
        if (ItemStack.isSameItemSameComponents(inv.getStackInSlot(containerSlot), container)) {
            taken += inv.extractItem(containerSlot, count, false).getCount();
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
            inv.insertItem(outputSlot, rest, false);
        }
    }

    private static KitchenOperation feedback(Component message) {
        return new KitchenOperation() {
            @Override
            public Optional<Component> getFeedback() {
                return Optional.of(message);
            }
        };
    }
}
