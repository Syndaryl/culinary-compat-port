package io.github.syndaryl.farmersxblockheads.compat.dungeonsdelight;

import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import io.github.syndaryl.farmersxblockheads.kitchen.CheckedPotItemProcessor;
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
import net.yirmiri.dungeonsdelight.common.block.monster_pot.MonsterPotBlockEntity;
import net.yirmiri.dungeonsdelight.common.block.monster_pot.MonsterPotRecipe;
import net.yirmiri.dungeonsdelight.core.registry.DDBlockEntities;
import net.yirmiri.dungeonsdelight.core.registry.DDRecipeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Dungeons Delight support. Only called when DD is loaded, so no DD class is touched otherwise.
 *
 * <ul>
 *   <li>Monster pot: cooks {@code dungeonsdelight:monster_cooking} like the FD pot (ingredients move into
 *   the pot, a finished meal is served). Joins on heat or a CFB block, and cooks only on DD's own monster
 *   heat sources (spawners, dungeon stove, living fire...).</li>
 *   <li>Dungeon stove and wormwood cabinet join through the tags in {@code data/cookingforblockheads}.</li>
 * </ul>
 */
public final class DungeonsDelightKitchen {
    public static final String MOD_ID = "dungeonsdelight";
    public static final String MISSING_HEATED_MONSTER_POT = "tooltip." + FarmersXBlockheads.MOD_ID + ".missing_heated_monster_pot";

    private DungeonsDelightKitchen() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(FdKitchenProcessors.KITCHEN_ITEM_PROCESSOR, DDBlockEntities.MONSTER_COOKING_POT.get(), (pot, ctx) -> monsterPot(pot));
        event.registerBlockEntity(FdKitchenProcessors.KITCHEN_ITEM_PROVIDER, DDBlockEntities.MONSTER_COOKING_POT.get(), (pot, ctx) -> pot.getLevel() != null
                && FdKitchenProcessors.cookwareJoins(pot.getLevel(), pot.getBlockPos(), pot.isHeated(pot.getLevel(), pot.getBlockPos()))
                ? FdKitchenProcessors.mealProvider(pot, slots(pot)) : null);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void onPopulateCookingRegistry(PopulateCookingRegistryEvent event) {
        final RecipeType<MonsterPotRecipe> type = DDRecipeRegistries.MONSTER_COOKING_RECIPE_TYPE.get();
        CookingForBlockheadsAPI.registerKitchenRecipeHandler(MonsterPotRecipe.class, new MonsterPotKitchenRecipeHandler());
        CookingForBlockheadsRegistry.registerProcessorRecipeType(type, Component.translatable(MISSING_HEATED_MONSTER_POT));
        CookingForBlockheadsRegistry.loadRecipesByType(event.getRecipeManager(), event.getRegistryAccess(), (RecipeType) type);
    }

    @Nullable
    private static KitchenItemProcessor monsterPot(MonsterPotBlockEntity pot) {
        final Level level = pot.getLevel();
        if (level == null) {
            return null;
        }
        // DD's own rule: heated only over #dungeonsdelight:monster_heat_sources.
        final boolean heated = pot.isHeated(level, pot.getBlockPos());
        if (!FdKitchenProcessors.cookwareJoins(level, pot.getBlockPos(), heated)) {
            return null;
        }
        if (!heated) {
            return FdKitchenProcessors.INACTIVE;
        }
        final var itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, pot.getBlockPos(), Direction.UP);
        if (itemHandler == null) {
            return FdKitchenProcessors.INACTIVE;
        }
        return new PotProcessor(slots(pot),
                new CheckedPotItemProcessor(DDRecipeRegistries.MONSTER_COOKING_RECIPE_TYPE.get(), level, itemHandler, MonsterPotRecipe.INPUT_SLOTS));
    }

    static PotSlots slots(MonsterPotBlockEntity pot) {
        return PotSlots.of(pot, pot.getInventory(), pot::getContainer, MonsterPotBlockEntity.MEAL_DISPLAY_SLOT,
                MonsterPotBlockEntity.CONTAINER_SLOT, MonsterPotBlockEntity.OUTPUT_SLOT);
    }
}
