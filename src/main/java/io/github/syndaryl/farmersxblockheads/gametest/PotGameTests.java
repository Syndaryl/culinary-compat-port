package io.github.syndaryl.farmersxblockheads.gametest;

import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenCompat;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.blay09.mods.cookingforblockheads.crafting.CraftingOperation;
import net.blay09.mods.cookingforblockheads.crafting.KitchenImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.registry.ModItems;
import vectorwing.farmersdelight.common.registry.ModBlocks;

/**
 * Pots in the kitchen: a meal still in a pot used for the next stage, and Miner's Delight's copper pot
 * next to an FD pot. MD and DD are referenced by id only; their tests pass trivially without them
 * ({@code -Pminers_delight_runtime=false}). The big-recipe tests use a DD recipe, the only 5 ingredient
 * pot recipe around made of plain items.
 *
 * <p>Layout: cooking table at (1,1,1), storage at (1,2,1) on top of it, a pot at (0,2,1) and optionally
 * another at (2,2,1), each on a lit campfire.
 */
@GameTestHolder(FarmersXBlockheads.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PotGameTests {
    private static final BlockPos LEFT_POT = new BlockPos(0, 2, 1);
    private static final BlockPos RIGHT_POT = new BlockPos(2, 2, 1);
    private static final BlockPos STORAGE = new BlockPos(1, 2, 1);

    private PotGameTests() {
    }

    /** Tomato sauce still in the pot goes into pasta with meatballs, and pays for its bowl from the cabinet. */
    @GameTest(template = "empty")
    public static void mealInPotFeedsNextStage(GameTestHelper helper) {
        final CraftingOperation operation = pastaWithSauceInPot(helper, true);
        helper.assertTrue(operation.canCraft(), "can't use the sauce in the pot; missing " + operation.getMissingIngredients().size());
        operation.craft(null, helper.getLevel().registryAccess());
        final CookingPotBlockEntity pot = (CookingPotBlockEntity) helper.getBlockEntity(LEFT_POT);
        helper.assertTrue(pot.getMeal().isEmpty(), "sauce is still in the meal slot");
        helper.assertTrue(inputCount(helper, LEFT_POT, 6) == 3, "expected beef, pasta and sauce in the pot, found " + inputCount(helper, LEFT_POT, 6));
        helper.assertTrue(container(helper).countItem(Items.BOWL) == 0, "the sauce's bowl was not paid");
        helper.succeed();
    }

    /** Without a bowl in the kitchen the sauce in the pot can't be used: no free bowls. */
    @GameTest(template = "empty")
    public static void mealInPotNeedsContainer(GameTestHelper helper) {
        helper.assertFalse(pastaWithSauceInPot(helper, false).canCraft(), "used the sauce without paying a bowl");
        helper.succeed();
    }

    /**
     * Vegetable noodles ask for a carrot and for "any vegetable but melon". With one carrot and an onion, CFB
     * hands the one carrot to both. The pot must put everything back instead of taking four ingredients it
     * will never cook.
     */
    @GameTest(template = "empty")
    public static void unsupportedIngredientStrandsNothing(GameTestHelper helper) {
        kitchen(helper, net.blay09.mods.cookingforblockheads.block.ModBlocks.cabinet, ModBlocks.COOKING_POT.get(), null,
                new ItemStack(Items.CARROT), new ItemStack(Items.BROWN_MUSHROOM), new ItemStack(ModItems.RAW_PASTA.get()),
                new ItemStack(ModItems.CABBAGE_LEAF.get()), new ItemStack(ModItems.ONION.get()));
        operation(helper, "farmersdelight", "vegetable_noodles").craft(null, helper.getLevel().registryAccess());
        helper.assertTrue(inputCount(helper, LEFT_POT, 6) == 0, "ingredients were stranded in the pot");
        helper.assertTrue(itemCount(container(helper)) == 5, "ingredients left the cabinet");
        helper.succeed();
    }

    /** Apple cider in the copper pot, from a sticky basket. */
    @GameTest(template = "empty")
    public static void copperPotCooksFromStickyBasket(GameTestHelper helper) {
        if (!FdKitchenCompat.MINERS_DELIGHT) {
            helper.succeed();
            return;
        }
        kitchen(helper, block("minersdelight", "sticky_basket"), block("minersdelight", "copper_pot"), null,
                new ItemStack(Items.APPLE, 2), new ItemStack(Items.SUGAR));
        final CraftingOperation operation = operation(helper, "farmersdelight", "apple_cider");
        helper.assertTrue(operation.canCraft(), "can't make cider from the sticky basket; missing " + operation.getMissingIngredients().size());
        operation.craft(null, helper.getLevel().registryAccess());
        helper.assertTrue(inputCount(helper, LEFT_POT, 4) == 3, "expected 3 ingredients in the copper pot, found " + inputCount(helper, LEFT_POT, 4));
        helper.succeed();
    }

    /** Five ingredients (DD's snuffledog) don't fit the copper pot: nothing moves. */
    @GameTest(template = "empty")
    public static void copperPotRefusesBigRecipe(GameTestHelper helper) {
        if (FdKitchenCompat.MINERS_DELIGHT && FdKitchenCompat.DUNGEONS_DELIGHT) {
            snuffledog(helper, null);
            operation(helper, "dungeonsdelight", "snuffledog").craft(null, helper.getLevel().registryAccess());
            helper.assertTrue(inputCount(helper, LEFT_POT, 4) == 0, "ingredients went into the copper pot");
            helper.assertTrue(itemCount(container(helper)) == 5, "ingredients left the cabinet");
        }
        helper.succeed();
    }

    /** With a copper pot and an FD pot, a five ingredient recipe goes to the FD pot. */
    @GameTest(template = "empty")
    public static void bigRecipeGoesToFdPot(GameTestHelper helper) {
        if (FdKitchenCompat.MINERS_DELIGHT && FdKitchenCompat.DUNGEONS_DELIGHT) {
            snuffledog(helper, ModBlocks.COOKING_POT.get());
            final CraftingOperation operation = operation(helper, "dungeonsdelight", "snuffledog");
            helper.assertTrue(operation.canCraft(), "can't make snuffledog; missing " + operation.getMissingIngredients().size());
            operation.craft(null, helper.getLevel().registryAccess());
            helper.assertTrue(inputCount(helper, RIGHT_POT, 6) == 5, "expected 5 ingredients in the FD pot, found " + inputCount(helper, RIGHT_POT, 6));
            helper.assertTrue(inputCount(helper, LEFT_POT, 4) == 0, "ingredients went into the copper pot");
        }
        helper.succeed();
    }

    private static CraftingOperation pastaWithSauceInPot(GameTestHelper helper, boolean withBowl) {
        kitchen(helper, net.blay09.mods.cookingforblockheads.block.ModBlocks.cabinet, ModBlocks.COOKING_POT.get(), null,
                new ItemStack(ModItems.MINCED_BEEF.get()), new ItemStack(ModItems.RAW_PASTA.get()), withBowl ? new ItemStack(Items.BOWL) : ItemStack.EMPTY);
        final CookingPotBlockEntity pot = (CookingPotBlockEntity) helper.getBlockEntity(LEFT_POT);
        pot.getInventory().setStackInSlot(CookingPotBlockEntity.MEAL_DISPLAY_SLOT, new ItemStack(ModItems.TOMATO_SAUCE.get()));
        return operation(helper, "farmersdelight", "pasta_with_meatballs");
    }

    private static void snuffledog(GameTestHelper helper, Block rightPot) {
        kitchen(helper, net.blay09.mods.cookingforblockheads.block.ModBlocks.cabinet, block("minersdelight", "copper_pot"), rightPot,
                new ItemStack(item("dungeonsdelight", "snifferwurst")), new ItemStack(Items.TORCHFLOWER, 2),
                new ItemStack(ModItems.TOMATO.get()), new ItemStack(Items.MOSS_BLOCK));
    }

    private static void kitchen(GameTestHelper helper, Block storage, Block leftPot, Block rightPot, ItemStack... items) {
        helper.setBlock(1, 1, 1, net.blay09.mods.cookingforblockheads.block.ModBlocks.cookingTable);
        helper.setBlock(STORAGE, storage);
        helper.setBlock(0, 1, 1, Blocks.CAMPFIRE);
        helper.setBlock(LEFT_POT, leftPot);
        if (rightPot != null) {
            helper.setBlock(2, 1, 1, Blocks.CAMPFIRE);
            helper.setBlock(RIGHT_POT, rightPot);
        }
        for (int i = 0; i < items.length; i++) {
            container(helper).setItem(i, items[i]);
        }
    }

    private static CraftingOperation operation(GameTestHelper helper, String namespace, String recipe) {
        final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, "cooking/" + recipe);
        @SuppressWarnings("unchecked")
        final RecipeHolder<Recipe<?>> holder = (RecipeHolder<Recipe<?>>) helper.getLevel().getRecipeManager().byKey(id)
                .orElseThrow(() -> new IllegalStateException("no " + id));
        final KitchenImpl kitchen = new KitchenImpl(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
        return new CraftingContext(kitchen, helper.makeMockPlayer(GameType.SURVIVAL)).createOperation(holder).prepare();
    }

    private static Container container(GameTestHelper helper) {
        final var be = helper.getBlockEntity(STORAGE);
        return be instanceof net.blay09.mods.balm.api.container.BalmContainerProvider provider ? provider.getContainer() : (Container) be;
    }

    private static int itemCount(Container container) {
        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            count += container.getItem(i).getCount();
        }
        return count;
    }

    /** Items in the pot's ingredient slots: 6 for FD's pot, 4 for the copper pot (left pot in the MD tests). */
    private static int inputCount(GameTestHelper helper, BlockPos pos, int slots) {
        final var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        int count = 0;
        for (int i = 0; handler != null && i < slots; i++) {
            count += handler.getStackInSlot(i).getCount();
        }
        return count;
    }

    private static net.minecraft.world.item.Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static Block block(String namespace, String path) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}
