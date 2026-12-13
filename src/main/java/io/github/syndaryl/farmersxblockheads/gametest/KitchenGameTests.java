package io.github.syndaryl.farmersxblockheads.gametest;

import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import net.blay09.mods.balm.api.container.BalmContainerProvider;
import net.blay09.mods.cookingforblockheads.block.ModBlocks;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.blay09.mods.cookingforblockheads.crafting.CraftingOperation;
import net.blay09.mods.cookingforblockheads.crafting.KitchenImpl;
import net.blay09.mods.cookingforblockheads.registry.CookingForBlockheadsRegistry;
import net.minecraft.core.BlockPos;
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
 * Layout: cooking table at (1,1,1), a cabinet holding the test items at (2,1,1), optional block at (0,1,1).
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

    private static CraftingOperation waterDough(GameTestHelper helper, Block extra, ItemStack... cabinetItems) {
        helper.setBlock(1, 1, 1, ModBlocks.cookingTable);
        helper.setBlock(2, 1, 1, ModBlocks.cabinet);
        if (extra != null) {
            helper.setBlock(0, 1, 1, extra);
        }
        final var cabinet = (BalmContainerProvider) helper.getBlockEntity(new BlockPos(2, 1, 1));
        for (int i = 0; i < cabinetItems.length; i++) {
            cabinet.getContainer().setItem(i, cabinetItems[i]);
        }
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final KitchenImpl kitchen = new KitchenImpl(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
        @SuppressWarnings("unchecked")
        final RecipeHolder<Recipe<?>> recipe = (RecipeHolder<Recipe<?>>) helper.getLevel().getRecipeManager().byKey(WATER_DOUGH)
                .orElseThrow(() -> new IllegalStateException("no " + WATER_DOUGH));
        return new CraftingContext(kitchen, player).createOperation(recipe).prepare();
    }
}
