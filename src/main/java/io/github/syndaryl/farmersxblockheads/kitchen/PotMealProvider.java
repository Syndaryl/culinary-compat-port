package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.CacheHint;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProvider;
import net.blay09.mods.cookingforblockheads.crafting.KitchenImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * Lets the kitchen use a finished meal still sitting in a pot as an ingredient for the next stage
 * (tomato sauce into pasta with meatballs, say).
 *
 * <p>A meal in the pot has no bowl yet, and a recipe that uses it gives the bowl back. So taking one
 * serving also takes its container (bowl, cup, bottle): first from the pot's container slot, then from
 * other kitchen storage. No container, no serving: the kitchen never makes free bowls.
 */
public record PotMealProvider(Level level, BlockPos pos, PotSlots pot) implements KitchenItemProvider {

    @Override
    @Nullable
    public IngredientToken findIngredient(Ingredient ingredient, Collection<IngredientToken> usedTokens, CacheHint cacheHint) {
        return find(ingredient, usedTokens);
    }

    @Override
    @Nullable
    public IngredientToken findIngredient(ItemStack itemStack, Collection<IngredientToken> usedTokens, CacheHint cacheHint) {
        return find(stack -> ItemStack.isSameItemSameComponents(stack, itemStack), usedTokens);
    }

    @Override
    public CacheHint getCacheHint(IngredientToken token) {
        return CacheHint.NONE;
    }

    /** How many of these tokens are servings taken from the pot with this inventory. */
    public static int servingsFrom(Collection<IngredientToken> tokens, Object potInventory) {
        return (int) tokens.stream().filter(token -> token instanceof Serving serving && serving.provider().pot().inv() == potInventory).count();
    }

    @Nullable
    private IngredientToken find(Predicate<ItemStack> wanted, Collection<IngredientToken> usedTokens) {
        final ItemStack meal = pot.meal();
        if (meal.isEmpty() || !wanted.test(meal)) {
            return null;
        }
        final int reserved = (int) usedTokens.stream().filter(token -> token instanceof Serving serving && serving.provider() == this).count();
        if (meal.getCount() <= reserved || !canPayContainers(reserved + 1)) {
            return null;
        }
        return new Serving(this);
    }

    private boolean canPayContainers(int count) {
        final ItemStack container = pot.container().get();
        if (container.isEmpty()) {
            return true;
        }
        int found = inPot(container);
        if (found >= count) {
            return true;
        }
        final List<IngredientToken> taken = new ArrayList<>();
        for (KitchenItemProvider provider : storage()) {
            while (found < count) {
                final IngredientToken token = provider.findIngredient(container, taken, CacheHint.NONE);
                if (token == null || token == IngredientToken.EMPTY) {
                    break;
                }
                taken.add(token);
                found++;
            }
        }
        return found >= count;
    }

    /** Takes one container, from the pot first. False (and nothing taken) if none is left. */
    private boolean payContainer() {
        final ItemStack container = pot.container().get();
        if (container.isEmpty()) {
            return true;
        }
        if (inPot(container) > 0) {
            pot.inv().extractItem(pot.containerSlot(), 1, false);
            return true;
        }
        for (KitchenItemProvider provider : storage()) {
            final IngredientToken token = provider.findIngredient(container, List.of(), CacheHint.NONE);
            if (token != null && token != IngredientToken.EMPTY && !token.consume().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private int inPot(ItemStack container) {
        final ItemStack inSlot = pot.inv().getStackInSlot(pot.containerSlot());
        return ItemStack.isSameItemSameComponents(inSlot, container) ? inSlot.getCount() : 0;
    }

    /** The kitchen around the pot, minus every pot's meals (they're not containers, and it avoids loops). */
    private List<KitchenItemProvider> storage() {
        return new KitchenImpl(level, pos).getItemProviders(null).stream()
                .filter(provider -> !(provider instanceof PotMealProvider)).toList();
    }

    /** One serving of the meal, container included. */
    private record Serving(PotMealProvider provider) implements IngredientToken {
        @Override
        public ItemStack peek() {
            return provider.pot.meal().copyWithCount(1);
        }

        @Override
        public ItemStack consume() {
            final PotSlots pot = provider.pot;
            if (pot.meal().isEmpty() || !provider.payContainer()) {
                return ItemStack.EMPTY;
            }
            return pot.inv().extractItem(pot.mealSlot(), 1, false);
        }

        @Override
        public ItemStack restore(ItemStack itemStack) {
            final PotSlots pot = provider.pot;
            final ItemStack rest = pot.inv().insertItem(pot.mealSlot(), itemStack, false);
            final ItemStack container = pot.container().get(); // Known again once the meal is back.
            if (rest.getCount() < itemStack.getCount() && !container.isEmpty()) {
                pot.inv().insertItem(pot.containerSlot(), container.copyWithCount(itemStack.getCount() - rest.getCount()), false);
            }
            return rest;
        }
    }
}
