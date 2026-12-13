package io.github.syndaryl.farmersxblockheads.compat.expandeddelight;

import ianm1647.expandeddelight.common.block.entity.JuicerBlockEntity;
import ianm1647.expandeddelight.common.crafting.JuicerRecipe;
import ianm1647.expandeddelight.common.registry.EDBlockEntityTypes;
import ianm1647.expandeddelight.common.registry.EDRecipeTypes;
import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import io.github.syndaryl.farmersxblockheads.kitchen.CheckedPotItemProcessor;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import io.github.syndaryl.farmersxblockheads.kitchen.PotProcessor;
import io.github.syndaryl.farmersxblockheads.kitchen.PotSlots;
import net.blay09.mods.cookingforblockheads.api.CookingForBlockheadsAPI;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.api.event.PopulateCookingRegistryEvent;
import net.blay09.mods.cookingforblockheads.registry.CookingForBlockheadsRegistry;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Expanded Delight support. Only called when ED is loaded, so no ED class is touched otherwise.
 *
 * <ul>
 *   <li>Juicer: runs {@code expandeddelight:juicing} like the FD pot runs its recipes (ingredients move
 *   into the juicer, a finished drink is bottled from the kitchen and served). Needs no heat, but joins
 *   the kitchen only when sitting on a CFB counter, like the cutting board.</li>
 *   <li>Cinnamon cabinet joins as storage through {@code data/cookingforblockheads}. Casks are left out:
 *   they ferment in the world, not by recipe.</li>
 * </ul>
 */
public final class ExpandedDelightKitchen {
    public static final String MOD_ID = "expandeddelight";
    public static final String MISSING_JUICER = "tooltip." + FarmersXBlockheads.MOD_ID + ".missing_juicer";

    private ExpandedDelightKitchen() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(FdKitchenProcessors.KITCHEN_ITEM_PROCESSOR, EDBlockEntityTypes.JUICER.get(), (juicer, ctx) -> juicer(juicer));
        event.registerBlockEntity(FdKitchenProcessors.KITCHEN_ITEM_PROVIDER, EDBlockEntityTypes.JUICER.get(), (juicer, ctx) -> juicer.getLevel() != null
                && FdKitchenProcessors.onCounter(juicer.getLevel(), juicer.getBlockPos()) ? FdKitchenProcessors.mealProvider(juicer, slots(juicer)) : null);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void onPopulateCookingRegistry(PopulateCookingRegistryEvent event) {
        final RecipeType<JuicerRecipe> type = EDRecipeTypes.JUICING.get();
        CookingForBlockheadsAPI.registerKitchenRecipeHandler(JuicerRecipe.class, new JuicerKitchenRecipeHandler());
        CookingForBlockheadsRegistry.registerProcessorRecipeType(type, Component.translatable(MISSING_JUICER));
        CookingForBlockheadsRegistry.loadRecipesByType(event.getRecipeManager(), event.getRegistryAccess(), (RecipeType) type);
    }

    @Nullable
    private static KitchenItemProcessor juicer(JuicerBlockEntity juicer) {
        final Level level = juicer.getLevel();
        if (level == null || !FdKitchenProcessors.onCounter(level, juicer.getBlockPos())) {
            return null;
        }
        // The UP side inserts into the two input slots.
        final var itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, juicer.getBlockPos(), Direction.UP);
        if (itemHandler == null) {
            return FdKitchenProcessors.INACTIVE;
        }
        return new PotProcessor(slots(juicer),
                new CheckedPotItemProcessor(EDRecipeTypes.JUICING.get(), level, itemHandler, JuicerRecipe.INPUT_SLOTS));
    }

    static PotSlots slots(JuicerBlockEntity juicer) {
        return PotSlots.of(juicer, juicer.getInventory(), juicer::getContainer, JuicerBlockEntity.MEAL_DISPLAY_SLOT,
                JuicerBlockEntity.CONTAINER_SLOT, JuicerBlockEntity.OUTPUT_SLOT);
    }
}
