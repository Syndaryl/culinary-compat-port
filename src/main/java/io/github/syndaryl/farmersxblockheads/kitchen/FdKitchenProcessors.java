package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.blay09.mods.cookingforblockheads.block.CounterBlock;
import net.blay09.mods.cookingforblockheads.compat.FarmersDelightCookingPotItemProcessor;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;
import vectorwing.farmersdelight.common.registry.ModBlockEntityTypes;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import java.util.List;

/**
 * Exposes CFB's {@code kitchen_item_processor} capability on FD cookware. A block with a processor
 * both joins the kitchen and tells it which recipe types it can handle.
 *
 * <p>Rules (kept from the 1.20.1 mod):
 * <ul>
 *   <li>Cooking pot: works only when heated (FD's own heat check: a heat source, or a heat conductor
 *   over one). CFB has a fallback processor for the pot that ignores heat; a real capability always
 *   wins over it, so an unheated pot returns {@link #INACTIVE} to suppress it. Side effect: an
 *   unheated pot still links neighbouring blocks into the kitchen, it just cannot cook.</li>
 *   <li>Skillet: joins the kitchen only when heated. It has no FD recipe type, so it processes nothing.</li>
 *   <li>Cutting board: joins the kitchen and handles cutting recipes only when a CFB counter
 *   (any colour) is directly below it.</li>
 * </ul>
 */
public final class FdKitchenProcessors {
    /** Same name and type as CFB's own registration, so NeoForge hands back the same capability. */
    public static final BlockCapability<KitchenItemProcessor, Void> KITCHEN_ITEM_PROCESSOR = BlockCapability.createVoid(
            ResourceLocation.fromNamespaceAndPath("cookingforblockheads", "kitchen_item_processor"), KitchenItemProcessor.class);

    /** Present in the kitchen but able to process nothing. */
    public static final KitchenItemProcessor INACTIVE = new SimpleProcessor(null);

    private FdKitchenProcessors() {
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.COOKING_POT.get(), (pot, ctx) -> cookingPot(pot));
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.SKILLET.get(), (skillet, ctx) -> skillet(skillet));
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.CUTTING_BOARD.get(), (board, ctx) -> cuttingBoard(board));
    }

    private static KitchenItemProcessor cookingPot(CookingPotBlockEntity pot) {
        final Level level = pot.getLevel();
        if (level == null || !pot.isHeated(level, pot.getBlockPos())) {
            return INACTIVE;
        }
        final var itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, pot.getBlockPos(), Direction.UP);
        if (itemHandler == null) {
            return INACTIVE;
        }
        // Reuse CFB's own pot behaviour: moves the ingredients into the pot, which then cooks them.
        return new FarmersDelightCookingPotItemProcessor(ModRecipeTypes.COOKING.get(), level, itemHandler);
    }

    @Nullable
    private static KitchenItemProcessor skillet(SkilletBlockEntity skillet) {
        final Level level = skillet.getLevel();
        return level != null && skillet.isHeated(level, skillet.getBlockPos()) ? INACTIVE : null;
    }

    @Nullable
    private static KitchenItemProcessor cuttingBoard(CuttingBoardBlockEntity board) {
        final Level level = board.getLevel();
        if (level == null || !(level.getBlockState(board.getBlockPos().below()).getBlock() instanceof CounterBlock)) {
            return null;
        }
        return new SimpleProcessor(ModRecipeTypes.CUTTING.get());
    }

    /**
     * Gates a recipe type without doing anything itself: the crafting is done by the recipe handler.
     */
    private record SimpleProcessor(@Nullable RecipeType<?> type) implements KitchenItemProcessor {
        @Override
        public boolean canProcess(RecipeType<?> recipeType) {
            return type != null && type == recipeType;
        }

        @Override
        public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
            return KitchenOperation.EMPTY;
        }
    }
}
