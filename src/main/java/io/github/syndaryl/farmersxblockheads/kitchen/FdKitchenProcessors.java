package io.github.syndaryl.farmersxblockheads.kitchen;

import io.github.syndaryl.farmersxblockheads.compat.dungeonsdelight.DungeonsDelightKitchen;
import io.github.syndaryl.farmersxblockheads.compat.expandeddelight.ExpandedDelightKitchen;
import io.github.syndaryl.farmersxblockheads.compat.minersdelight.MinersDelightKitchen;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.blay09.mods.cookingforblockheads.block.CounterBlock;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.blay09.mods.cookingforblockheads.tag.ModBlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
 *   <li>Cooking pot: joins only when heated (FD's heat check) or on a CFB block; cooks only when heated.
 *   CFB has a fallback processor that adds every pot, so {@code KitchenImplMixin} drops pots that fail
 *   the join rule.</li>
 *   <li>Skillet: same join rule. Cooks furnace recipes (via FD's campfire recipe) only when heated.</li>
 *   <li>Stove: cooks furnace recipes when lit and nothing sits on top.</li>
 *   <li>Cutting board: joins the kitchen and handles cutting recipes only when a CFB counter
 *   (any colour) is directly below it.</li>
 * </ul>
 */
public final class FdKitchenProcessors {
    /** Same name and type as CFB's own registration, so NeoForge hands back the same capability. */
    public static final BlockCapability<KitchenItemProcessor, Void> KITCHEN_ITEM_PROCESSOR = BlockCapability.createVoid(
            ResourceLocation.fromNamespaceAndPath("cookingforblockheads", "kitchen_item_processor"), KitchenItemProcessor.class);

    /** CFB's storage capability. Pots use it to offer a finished meal as an ingredient ({@link PotMealProvider}). */
    public static final BlockCapability<KitchenItemProvider, Void> KITCHEN_ITEM_PROVIDER = BlockCapability.createVoid(
            ResourceLocation.fromNamespaceAndPath("cookingforblockheads", "kitchen_item_provider"), KitchenItemProvider.class);

    private static final String CFB_NAMESPACE = "cookingforblockheads";

    /** Present in the kitchen but able to process nothing. */
    public static final KitchenItemProcessor INACTIVE = new SimpleProcessor(null);

    private FdKitchenProcessors() {
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.COOKING_POT.get(), (pot, ctx) -> cookingPot(pot));
        event.registerBlockEntity(KITCHEN_ITEM_PROVIDER, ModBlockEntityTypes.COOKING_POT.get(), (pot, ctx) -> pot.getLevel() != null
                && cookwareJoins(pot.getLevel(), pot.getBlockPos(), pot.isHeated(pot.getLevel(), pot.getBlockPos())) ? mealProvider(pot, PotSlots.of(pot)) : null);
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.SKILLET.get(), (skillet, ctx) -> skillet(skillet));
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.CUTTING_BOARD.get(), (board, ctx) -> cuttingBoard(board));
        // Already a kitchen connector by CFB's tag; this lets it cook too (when lit and uncovered).
        event.registerBlockEntity(KITCHEN_ITEM_PROCESSOR, ModBlockEntityTypes.STOVE.get(), (stove, ctx) -> new FireCookingProcessor.Stove(stove));

        if (FdKitchenCompat.DUNGEONS_DELIGHT) {
            DungeonsDelightKitchen.registerCapabilities(event);
        }
        if (FdKitchenCompat.EXPANDED_DELIGHT) {
            ExpandedDelightKitchen.registerCapabilities(event);
        }
        if (FdKitchenCompat.MINERS_DELIGHT) {
            MinersDelightKitchen.registerCapabilities(event);
        }
    }

    /**
     * Pot and skillet join the kitchen only when heated (FD's heat check) or sitting on a CFB block.
     */
    public static boolean cookwareJoins(@Nullable Level level, BlockPos pos, boolean heated) {
        return level != null && (heated
                || CFB_NAMESPACE.equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.below()).getBlock()).getNamespace()));
    }

    /** Pot and skillet sink 1px into any CFB block except a cooking table. */
    public static boolean seatsCookware(BlockGetter level, BlockPos pos) {
        final BlockState below = level.getBlockState(pos.below());
        return CFB_NAMESPACE.equals(BuiltInRegistries.BLOCK.getKey(below.getBlock()).getNamespace())
                && !below.is(ModBlockTags.COOKING_TABLES);
    }

    /** A pot's finished meal as a kitchen ingredient. Register it under the same join rule as the pot's processor. */
    @Nullable
    public static KitchenItemProvider mealProvider(BlockEntity pot, PotSlots slots) {
        return pot.getLevel() == null ? null : new PotMealProvider(pot.getLevel(), pot.getBlockPos(), slots);
    }

    public static boolean onCounter(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof CounterBlock;
    }

    @Nullable
    private static KitchenItemProcessor cookingPot(CookingPotBlockEntity pot) {
        final Level level = pot.getLevel();
        if (level == null) {
            return null;
        }
        final boolean heated = pot.isHeated(level, pot.getBlockPos());
        if (!cookwareJoins(level, pot.getBlockPos(), heated)) {
            return null; // CFB's fallback would still add it; KitchenImplMixin keeps it out.
        }
        if (!heated) {
            return INACTIVE;
        }
        final var itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, pot.getBlockPos(), Direction.UP);
        if (itemHandler == null) {
            return INACTIVE;
        }
        // Reuse CFB's own pot behaviour: moves the ingredients into the pot, which then cooks them.
        return new PotProcessor(PotSlots.of(pot), new CheckedPotItemProcessor(ModRecipeTypes.COOKING.get(), level, itemHandler, 6)); // FD's pot: 6 ingredient slots
    }

    @Nullable
    private static KitchenItemProcessor skillet(SkilletBlockEntity skillet) {
        final Level level = skillet.getLevel();
        return level != null && cookwareJoins(level, skillet.getBlockPos(), skillet.isHeated(level, skillet.getBlockPos())) ? new FireCookingProcessor.Skillet(skillet) : null;
    }

    @Nullable
    private static KitchenItemProcessor cuttingBoard(CuttingBoardBlockEntity board) {
        final Level level = board.getLevel();
        if (level == null || !onCounter(level, board.getBlockPos())) {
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
