package io.github.syndaryl.farmersxblockheads.gametest;

import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenCompat;
import net.blay09.mods.balm.api.container.BalmContainerProvider;
import net.blay09.mods.cookingforblockheads.block.ModBlocks;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.blay09.mods.cookingforblockheads.crafting.CraftingOperation;
import net.blay09.mods.cookingforblockheads.crafting.KitchenImpl;
import net.blay09.mods.cookingforblockheads.registry.CookingForBlockheadsRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Kitchen checks that need a real level. Run with {@code gradlew runGameTestServer}.
 * Layout: cooking table at (1,1,1), a cabinet or fridge holding the test items at (2,1,1), optional block at (0,1,1).
 * A fridge with the Preservation upgrade never gives up its last item, so it can't supply unstackable
 * water buckets; that is CFB's rule and deliberately left alone.
 */
@GameTestHolder(FarmersXBlockheads.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KitchenGameTests {
    private static final ResourceLocation WATER_DOUGH = ResourceLocation.fromNamespaceAndPath("farmersdelight", "wheat_dough_from_water");
    private static final ResourceLocation WHEAT_DOUGH = ResourceLocation.fromNamespaceAndPath("farmersdelight", "wheat_dough");

    private KitchenGameTests() {
    }

    @GameTest(template = "empty")
    public static void waterDoughIsListed(GameTestHelper helper) {
        helper.assertTrue(CookingForBlockheadsRegistry.getRecipesByItemId().get(WHEAT_DOUGH).stream()
                .anyMatch(recipe -> recipe.id().equals(WATER_DOUGH)), "water dough recipe is not loaded into the kitchen");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterDoughFromCabinetBucket(GameTestHelper helper) {
        final CraftingOperation operation = waterDough(helper, null, new ItemStack(Items.WHEAT), new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(operation.canCraft(), "missing " + operation.getMissingIngredients().size() + " ingredient(s) with a bucket in a cabinet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterDoughFromSink(GameTestHelper helper) {
        final CraftingOperation operation = waterDough(helper, ModBlocks.sink, new ItemStack(Items.WHEAT));
        helper.assertTrue(operation.canCraft(), "missing " + operation.getMissingIngredients().size() + " ingredient(s) with a sink");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterDoughFromFridgeBucket(GameTestHelper helper) {
        final CraftingOperation operation = waterDoughFrom(helper, ModBlocks.fridges[0], new ItemStack(Items.WHEAT), new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(operation.canCraft(), "missing " + operation.getMissingIngredients().size() + " ingredient(s) with a bucket in a fridge");
        helper.succeed();
    }

    /** What the client gets for the 3x3 preview after selecting Wheat Dough, sent through the network codec. */
    @GameTest(template = "empty")
    public static void waterDoughPreviewHasIngredients(GameTestHelper helper) throws ReflectiveOperationException {
        waterDough(helper, ModBlocks.sink, new ItemStack(Items.WHEAT));
        final var player = helper.makeMockServerPlayerInLevel();
        final var kitchen = new KitchenImpl(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
        final var menu = new net.blay09.mods.cookingforblockheads.menu.KitchenMenu(
                net.blay09.mods.cookingforblockheads.menu.ModMenus.cookingTable.get(), 0, player, kitchen);
        menu.broadcastRecipesForResultItem(new ItemStack(vectorwing.farmersdelight.common.registry.ModItems.WHEAT_DOUGH.get()));
        final var field = net.blay09.mods.cookingforblockheads.menu.KitchenMenu.class.getDeclaredField("recipesForSelection");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        final var selection = (java.util.List<net.blay09.mods.cookingforblockheads.crafting.RecipeWithStatus>) field.get(menu);
        final var status = selection.stream().filter(it -> it.recipeId().equals(WATER_DOUGH)).findFirst()
                .orElseThrow(() -> new IllegalStateException("water dough not offered for selection: " + selection));
        final var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        status.toNetwork(buf);
        final var received = net.blay09.mods.cookingforblockheads.crafting.RecipeWithStatus.fromNetwork(buf);
        final int expected = FdKitchenCompat.EXPANDED_DELIGHT ? 5 : 2; // ED's version: water, 3 wheat, salt
        helper.assertTrue(received.ingredientOptions().size() == expected && received.ingredientOptions().stream().noneMatch(java.util.List::isEmpty),
                "preview options " + received.ingredientOptions());
        helper.succeed();
    }

    private static CraftingOperation waterDough(GameTestHelper helper, Block extra, ItemStack... cabinetItems) {
        if (extra != null) {
            helper.setBlock(0, 1, 1, extra);
        }
        return waterDoughFrom(helper, ModBlocks.cabinet, cabinetItems);
    }

    private static CraftingOperation waterDoughFrom(GameTestHelper helper, Block storage, ItemStack... cabinetItems) {
        helper.setBlock(1, 1, 1, ModBlocks.cookingTable);
        helper.setBlock(2, 1, 1, storage);
        final var cabinet = (BalmContainerProvider) helper.getBlockEntity(new BlockPos(2, 1, 1));
        for (int i = 0; i < cabinetItems.length; i++) {
            final ItemStack item = cabinetItems[i];
            // Expanded Delight replaces the water dough recipe: water, 3 wheat and salt.
            cabinet.getContainer().setItem(i, FdKitchenCompat.EXPANDED_DELIGHT && item.is(Items.WHEAT) ? item.copyWithCount(3) : item);
        }
        if (FdKitchenCompat.EXPANDED_DELIGHT) {
            cabinet.getContainer().setItem(cabinetItems.length, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("expandeddelight", "salt"))));
        }
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final KitchenImpl kitchen = new KitchenImpl(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
        @SuppressWarnings("unchecked")
        final RecipeHolder<Recipe<?>> recipe = (RecipeHolder<Recipe<?>>) helper.getLevel().getRecipeManager().byKey(WATER_DOUGH)
                .orElseThrow(() -> new IllegalStateException("no " + WATER_DOUGH));
        return new CraftingContext(kitchen, player).createOperation(recipe).prepare();
    }
}
