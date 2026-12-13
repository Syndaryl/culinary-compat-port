package io.github.syndaryl.farmersxblockheads.kitchen;

import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.cookingforblockheads.api.CookingForBlockheadsAPI;
import net.blay09.mods.cookingforblockheads.api.event.PopulateCookingRegistryEvent;
import net.blay09.mods.cookingforblockheads.registry.CookingForBlockheadsRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import io.github.syndaryl.farmersxblockheads.compat.dungeonsdelight.DungeonsDelightKitchen;
import io.github.syndaryl.farmersxblockheads.compat.expandeddelight.ExpandedDelightKitchen;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.DoughRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

/**
 * Makes Farmer's Delight recipes usable from a Cooking for Blockheads kitchen.
 *
 * <ul>
 *   <li>Cutting board recipes are loaded into the kitchen. Clicking one cuts instantly,
 *   using a tool from the kitchen (the knife shows in the recipe grid) and damaging it.
 *   Needs an FD cutting board sitting on a CFB counter in the kitchen.</li>
 *   <li>Cooking pot recipes are already loaded by CFB itself, which moves the ingredients
 *   into the real pot to cook. We only add the heat-source rule (see {@link FdKitchenProcessors}).</li>
 * </ul>
 */
public final class FdKitchenCompat {
    public static final String MISSING_CUTTING_BOARD = "tooltip." + FarmersXBlockheads.MOD_ID + ".missing_cutting_board";
    public static final String MISSING_HEATED_POT = "tooltip." + FarmersXBlockheads.MOD_ID + ".missing_heated_cooking_pot";
    public static final String MISSING_FIRE_COOKER = "tooltip." + FarmersXBlockheads.MOD_ID + ".missing_fire_cooker";

    /** Optional FD addons. Their compat classes are only touched when the addon is loaded. */
    public static final boolean DUNGEONS_DELIGHT = ModList.get().isLoaded("dungeonsdelight");
    public static final boolean EXPANDED_DELIGHT = ModList.get().isLoaded("expandeddelight");
    public static final boolean MINERS_DELIGHT = ModList.get().isLoaded("minersdelight");

    private FdKitchenCompat() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(FdKitchenProcessors::registerCapabilities);
        Balm.getEvents().onEvent(PopulateCookingRegistryEvent.class, FdKitchenCompat::onPopulateCookingRegistry);
    }

    /**
     * Fires on both sides after every recipe reload, after CFB's own Farmer's Delight addon has
     * registered itself, so anything set here wins over CFB's defaults.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void onPopulateCookingRegistry(PopulateCookingRegistryEvent event) {
        final RecipeType<CuttingBoardRecipe> cutting = ModRecipeTypes.CUTTING.get();
        CookingForBlockheadsAPI.registerKitchenRecipeHandler(CuttingBoardRecipe.class, new CuttingBoardKitchenRecipeHandler());
        // Replaces CFB's pot handler (registered at its init) so a finished meal is served before more is cooked.
        CookingForBlockheadsAPI.registerKitchenRecipeHandler(CookingPotRecipe.class, new CookingPotKitchenRecipeHandler());
        CookingForBlockheadsAPI.registerKitchenRecipeHandler(DoughRecipe.class, new DoughKitchenRecipeHandler());
        // Skillets and stoves take furnace recipes; a busy one passes the click to the next cooker.
        CookingForBlockheadsAPI.registerKitchenRecipeHandler(SmeltingRecipe.class, new SmeltingKitchenRecipeHandler());
        CookingForBlockheadsRegistry.registerProcessorRecipeType(RecipeType.SMELTING, Component.translatable(MISSING_FIRE_COOKER));
        CookingForBlockheadsRegistry.registerProcessorRecipeType(cutting, Component.translatable(MISSING_CUTTING_BOARD));
        // Replaces CFB's "Missing cooking pot to cook" so players know the pot needs heat.
        CookingForBlockheadsRegistry.registerProcessorRecipeType(ModRecipeTypes.COOKING.get(), Component.translatable(MISSING_HEATED_POT));
        CookingForBlockheadsRegistry.loadRecipesByType(event.getRecipeManager(), event.getRegistryAccess(), (RecipeType) cutting);

        if (DUNGEONS_DELIGHT) {
            DungeonsDelightKitchen.onPopulateCookingRegistry(event);
        }
        if (EXPANDED_DELIGHT) {
            ExpandedDelightKitchen.onPopulateCookingRegistry(event);
        }
    }
}
