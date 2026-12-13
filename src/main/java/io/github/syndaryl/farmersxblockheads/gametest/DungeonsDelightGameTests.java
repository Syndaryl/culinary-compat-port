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
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Dungeons Delight monster pot in the kitchen. Uses only ids, so it loads without DD; each test passes
 * trivially when DD isn't installed (run with {@code -Pdungeons_delight_runtime=false} to check that).
 *
 * <p>Layout: cooking table at (1,1,1), CFB cabinet with the ingredients on top of it at (1,2,1),
 * monster pot at (0,2,1) next to the cabinet, standing on a heat source (or not) at (0,1,1).
 */
@GameTestHolder(FarmersXBlockheads.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonsDelightGameTests {
    private static final ResourceLocation ECHO_ROCK_CANDY = ResourceLocation.fromNamespaceAndPath("dungeonsdelight", "echo_rock_candy");
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("dungeonsdelight", "monster_cooking/echo_rock_candy");
    private static final ResourceLocation MONSTER_POT = ResourceLocation.fromNamespaceAndPath("dungeonsdelight", "monster_pot");

    private DungeonsDelightGameTests() {
    }

    @GameTest(template = "empty")
    public static void monsterPotRecipesAreListed(GameTestHelper helper) {
        if (FdKitchenCompat.DUNGEONS_DELIGHT) {
            final var recipes = CookingForBlockheadsRegistry.getRecipesByItemId().get(ECHO_ROCK_CANDY);
            helper.assertTrue(recipes != null && recipes.stream().anyMatch(recipe -> recipe.id().equals(RECIPE)),
                    "monster pot recipe is not loaded into the kitchen");
        }
        helper.succeed();
    }

    /** On a spawner the pot cooks: one click moves the ingredients out of the cabinet into the pot. */
    @GameTest(template = "empty")
    public static void monsterPotCooksOnSpawner(GameTestHelper helper) {
        if (!FdKitchenCompat.DUNGEONS_DELIGHT) {
            helper.succeed();
            return;
        }
        final CraftingOperation operation = candy(helper, Blocks.SPAWNER);
        helper.assertTrue(kitchen(helper).canProcess(monsterCooking()), "kitchen can't do monster cooking with a pot on a spawner");
        helper.assertTrue(operation.canCraft(), "can't craft on a spawner; missing " + operation.getMissingIngredients().size() + " ingredient(s)");
        operation.craft(null, helper.getLevel().registryAccess());
        final var pot = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(new BlockPos(0, 2, 1)), Direction.UP);
        helper.assertTrue(pot != null, "monster pot has no item handler");
        int inPot = 0;
        for (int i = 0; i < 6; i++) {
            inPot += pot.getStackInSlot(i).getCount();
        }
        helper.assertTrue(inPot == 3, "expected 3 ingredients in the pot, found " + inPot);
        helper.assertTrue(cabinet(helper).getContainer().isEmpty(), "ingredients were not taken from the cabinet");
        helper.succeed();
    }

    /** On plain stone the pot is unheated and stays out of the kitchen. */
    @GameTest(template = "empty")
    public static void monsterPotNeedsMonsterHeat(GameTestHelper helper) {
        if (FdKitchenCompat.DUNGEONS_DELIGHT) {
            candy(helper, Blocks.STONE);
            helper.assertFalse(kitchen(helper).canProcess(monsterCooking()), "monster pot on stone should not cook");
        }
        helper.succeed();
    }

    /** A lit FD stove heats FD's pot but is no monster heat source, so the pot stays out of the kitchen. */
    @GameTest(template = "empty")
    public static void monsterPotIgnoresFdStove(GameTestHelper helper) {
        if (FdKitchenCompat.DUNGEONS_DELIGHT) {
            candy(helper, vectorwing.farmersdelight.common.registry.ModBlocks.STOVE.get());
            helper.assertFalse(kitchen(helper).canProcess(monsterCooking()), "monster pot on an FD stove should not cook");
        }
        helper.succeed();
    }

    private static RecipeType<?> monsterCooking() {
        return BuiltInRegistries.RECIPE_TYPE.get(ResourceLocation.fromNamespaceAndPath("dungeonsdelight", "monster_cooking"));
    }

    private static KitchenImpl kitchen(GameTestHelper helper) {
        return new KitchenImpl(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
    }

    private static CraftingOperation candy(GameTestHelper helper, Block under) {
        helper.setBlock(1, 1, 1, ModBlocks.cookingTable);
        helper.setBlock(1, 2, 1, ModBlocks.cabinet);
        helper.setBlock(0, 1, 1, under);
        helper.setBlock(0, 2, 1, BuiltInRegistries.BLOCK.get(MONSTER_POT));
        final var cabinet = cabinet(helper);
        cabinet.getContainer().setItem(0, new ItemStack(Items.ECHO_SHARD));
        cabinet.getContainer().setItem(1, new ItemStack(Items.SUGAR));
        cabinet.getContainer().setItem(2, new ItemStack(Items.GLOW_BERRIES));
        final KitchenImpl kitchen = kitchen(helper);
        @SuppressWarnings("unchecked")
        final RecipeHolder<Recipe<?>> recipe = (RecipeHolder<Recipe<?>>) helper.getLevel().getRecipeManager().byKey(RECIPE)
                .orElseThrow(() -> new IllegalStateException("no " + RECIPE));
        return new CraftingContext(kitchen, helper.makeMockPlayer(GameType.SURVIVAL)).createOperation(recipe).prepare();
    }

    private static BalmContainerProvider cabinet(GameTestHelper helper) {
        return (BalmContainerProvider) helper.getBlockEntity(new BlockPos(1, 2, 1));
    }
}
