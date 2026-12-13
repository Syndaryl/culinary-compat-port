package io.github.syndaryl.farmersxblockheads.kitchen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Where a pot laid out like FD's keeps things: FD's cooking pot, DD's monster pot, ED's juicer, MD's copper pot.
 *
 * @param name      the pot's block name, for messages
 * @param container the container the current meal needs (empty if none)
 * @param mealFor   the meal this pot ends up holding for a recipe result (MD's copper pot turns soups into cups)
 */
public record PotSlots(Component name, ItemStackHandler inv, Supplier<ItemStack> container,
                       int mealSlot, int containerSlot, int outputSlot, UnaryOperator<ItemStack> mealFor) {

    public static PotSlots of(BlockEntity pot, ItemStackHandler inv, Supplier<ItemStack> container, int mealSlot, int containerSlot, int outputSlot) {
        return new PotSlots(pot.getBlockState().getBlock().getName(), inv, container, mealSlot, containerSlot, outputSlot, UnaryOperator.identity());
    }

    public static PotSlots of(CookingPotBlockEntity pot) {
        return of(pot, pot.getInventory(), pot::getContainer, CookingPotBlockEntity.MEAL_DISPLAY_SLOT,
                CookingPotBlockEntity.CONTAINER_SLOT, CookingPotBlockEntity.OUTPUT_SLOT);
    }

    public PotSlots withMealFor(UnaryOperator<ItemStack> mealFor) {
        return new PotSlots(name, inv, container, mealSlot, containerSlot, outputSlot, mealFor);
    }

    public ItemStack meal() {
        return inv.getStackInSlot(mealSlot);
    }

    /** Whether the meal or output slot holds what this pot makes from {@code result}. */
    public boolean holds(ItemStack result) {
        final ItemStack meal = mealFor.apply(result);
        return ItemStack.isSameItem(inv.getStackInSlot(mealSlot), meal) || ItemStack.isSameItem(inv.getStackInSlot(outputSlot), meal);
    }
}
