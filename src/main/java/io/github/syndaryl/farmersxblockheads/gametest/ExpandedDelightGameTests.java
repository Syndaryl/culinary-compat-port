package io.github.syndaryl.farmersxblockheads.gametest;

import io.github.syndaryl.farmersxblockheads.FarmersXBlockheads;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenCompat;
import net.blay09.mods.balm.api.container.BalmContainerProvider;
import net.blay09.mods.cookingforblockheads.block.ModBlocks;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.blay09.mods.cookingforblockheads.crafting.KitchenImpl;
import net.blay09.mods.cookingforblockheads.registry.CookingForBlockheadsRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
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
 * Expanded Delight juicer in the kitchen. Uses only ids, so it loads without ED; each test passes
 * trivially when ED isn't installed (run with {@code -Pexpanded_delight_runtime=false} to check that).
 *
 * <p>Layout: cooking table at (1,1,1), CFB cabinet with the ingredients at (2,1,1), a block at (0,1,1)
 * (a counter, or not), and the juicer on top of it at (0,2,1).
 */
@GameTestHolder(FarmersXBlockheads.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExpandedDelightGameTests {
    private static final ResourceLocation APPLE_JUICE = ResourceLocation.fromNamespaceAndPath("expandeddelight", "apple_juice");
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("expandeddelight", "juicing/apple_juice");
    private static final ResourceLocation JUICER = ResourceLocation.fromNamespaceAndPath("expandeddelight", "juicer");
    private static final BlockPos JUICER_POS = new BlockPos(0, 2, 1);

    private ExpandedDelightGameTests() {
    }

    @GameTest(template = "empty")
    public static void juicesAreListed(GameTestHelper helper) {
        if (FdKitchenCompat.EXPANDED_DELIGHT) {
            final var recipes = CookingForBlockheadsRegistry.getRecipesByItemId().get(APPLE_JUICE);
            helper.assertTrue(recipes != null && recipes.stream().anyMatch(recipe -> recipe.id().equals(RECIPE)),
                    "juicing recipe is not loaded into the kitchen");
        }
        helper.succeed();
    }

    /** Off a counter the juicer stays out of the kitchen. */
    @GameTest(template = "empty")
    public static void juicerNeedsCounter(GameTestHelper helper) {
        if (FdKitchenCompat.EXPANDED_DELIGHT) {
            build(helper, Blocks.STONE);
            helper.assertFalse(kitchen(helper).canProcess(juicing()), "juicer off a counter should not juice");
        }
        helper.succeed();
    }

    /**
     * On a counter: the first click moves apple and sugar into the juicer; once juiced, the next click
     * bottles the drink with a glass bottle from the cabinet and gives it to the player.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void juicerJuicesAndServes(GameTestHelper helper) {
        if (!FdKitchenCompat.EXPANDED_DELIGHT) {
            helper.succeed();
            return;
        }
        build(helper, ModBlocks.counter);
        helper.assertTrue(kitchen(helper).canProcess(juicing()), "kitchen can't juice with a juicer on a counter");
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final var first = new CraftingContext(kitchen(helper), player).createOperation(recipe(helper)).prepare();
        helper.assertTrue(first.canCraft(), "can't juice; missing " + first.getMissingIngredients().size() + " ingredient(s)");
        first.craft(null, helper.getLevel().registryAccess());

        final var inputs = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(JUICER_POS), Direction.UP);
        helper.assertTrue(inputs != null, "juicer has no item handler");
        helper.assertTrue(inputs.getStackInSlot(0).getCount() + inputs.getStackInSlot(1).getCount() == 2, "apple and sugar not moved into the juicer");

        helper.succeedWhen(() -> {
            // Wait for the juicer to finish (drink in display slot 2 or already bottled in output slot 4).
            helper.assertTrue(!inputs.getStackInSlot(2).isEmpty() || !inputs.getStackInSlot(4).isEmpty(), "juice not ready yet");
            final var serve = new CraftingContext(kitchen(helper), player).createOperation(recipe(helper)).prepare();
            serve.craft(null, helper.getLevel().registryAccess());
            final boolean served = player.getInventory().items.stream().anyMatch(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(APPLE_JUICE));
            helper.assertTrue(served, "apple juice was not served to the player");
            helper.assertTrue(cabinet(helper).getContainer().countItem(Items.GLASS_BOTTLE) == 0, "glass bottle was not used");
        });
    }

    private static void build(GameTestHelper helper, Block under) {
        helper.setBlock(1, 1, 1, ModBlocks.cookingTable);
        helper.setBlock(2, 1, 1, ModBlocks.cabinet);
        helper.setBlock(0, 1, 1, under);
        helper.setBlock(JUICER_POS, BuiltInRegistries.BLOCK.get(JUICER));
        final var cabinet = cabinet(helper);
        cabinet.getContainer().setItem(0, new ItemStack(Items.APPLE));
        cabinet.getContainer().setItem(1, new ItemStack(Items.SUGAR));
        cabinet.getContainer().setItem(2, new ItemStack(Items.GLASS_BOTTLE));
    }

    @SuppressWarnings("unchecked")
    private static RecipeHolder<Recipe<?>> recipe(GameTestHelper helper) {
        return (RecipeHolder<Recipe<?>>) helper.getLevel().getRecipeManager().byKey(RECIPE)
                .orElseThrow(() -> new IllegalStateException("no " + RECIPE));
    }

    private static RecipeType<?> juicing() {
        return BuiltInRegistries.RECIPE_TYPE.get(ResourceLocation.fromNamespaceAndPath("expandeddelight", "juicing"));
    }

    private static KitchenImpl kitchen(GameTestHelper helper) {
        return new KitchenImpl(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
    }

    private static BalmContainerProvider cabinet(GameTestHelper helper) {
        return (BalmContainerProvider) helper.getBlockEntity(new BlockPos(2, 1, 1));
    }
}
