# Farmer's Delight x Cooking for Blockheads (1.21.1 NeoForge)

Lets Farmer's Delight (FD) blocks join Cooking for Blockheads (CFB) kitchens, and lets the kitchen do FD cutting and cooking recipes, one click per stage.
Port of the FD x CFB part of Culinary Compat (1.20.1, by smokahs, MIT). The 1.20.1 mod is archived on the `1.20.1` branch. It shares no history with `main`, so never merge between the two.

- NeoForge 21.1.219, Minecraft 1.21.1, Java 21, ModDevGradle.
- Needs Balm 21.0.x, CFB 21.1.26 or later, and FD 1.2.0 or later. Gradle gets Balm and CFB from the Modrinth maven.
- Optional: Dungeons Delight 1.5+ (which needs RunicLib). Dev runs load DD and RunicLib; pass `-Pdungeons_delight_runtime=false` to run without them.
- Optional: Expanded Delight 0.1.4+. Dev runs load it; pass `-Pexpanded_delight_runtime=false` to run without it.
- Optional: Miner's Delight 1.4.5+ (which needs Lodestone). Dev runs load both; pass `-Pminers_delight_runtime=false` to run without them.

| Task | Command |
|---|---|
| Build | `./gradlew build` |
| Dev client | `./gradlew runClient` |
| Dev server | `./gradlew runServer` |
| GameTests | `./gradlew runGameTestServer` (exits non-zero if a test fails) |

## What it does in game

| FD block | Joins the kitchen when | Kitchen uses it for |
|---|---|---|
| Cooking pot | On a heat source or a CFB block. Unheated, it joins but refuses with "needs a heated pot". | FD pot recipes. Ingredients move into the pot, as in CFB. A finished meal is plated from the pot's container slot or kitchen storage and given to the player before more is cooked. |
| Skillet | On a heat source or a CFB block. Only cooks while heated and not waterlogged. | Furnace recipes that also have a campfire recipe, one stack at a time |
| Stove | Always, but only cooks while lit and uncovered | The same furnace recipes, one item per free slot (up to 6) |
| Cutting board | On a CFB counter | FD cutting recipes. Instant. Wears a knife from kitchen storage first, then the player's own. A knife stood upright on the board is decoration and ignored. |
| Cabinets | Always (`farmersdelight:cabinets` tag) | Storage |


With Dungeons Delight (optional):

| DD block | Joins the kitchen when | Kitchen uses it for |
|---|---|---|
| Monster pot | On a heat source or a CFB block, like the FD pot | Monster cooking recipes, the same way as the FD pot (move in, then serve). Only cooks on DD's monster heat sources (spawners, vaults, dungeon stove, living fire...), never on an FD stove or CFB oven. |
| Dungeon stove | Always (connector tag) | Connecting only |
| Wormwood cabinet | Always (storage tag, by id) | Storage |

With Expanded Delight (optional):

| ED block | Joins the kitchen when | Kitchen uses it for |
|---|---|---|
| Juicer | On a CFB counter only, like the cutting board. Needs no heat. | Juicing recipes, the same way as the pot: apple and sugar move into the juicer, and once it's done the next click bottles the juice with a glass bottle from the kitchen and gives it to the player. |
| Cinnamon cabinet | Always (storage tag, by id) | Storage |

- ED's casks are left out: they ferment in the world, not by recipe.
- ED replaces FD's water dough recipe with its own (water, 3 wheat, salt). It's a plain shapeless recipe, so the kitchen handles it as is.

With Miner's Delight (optional):

| MD block | Joins the kitchen when | Kitchen uses it for |
|---|---|---|
| Copper pot | On a heat source or a CFB block, like the FD pot | FD pot recipes with up to 4 ingredients. Soups come out as MD's cup versions, served in copper cups. |
| Sticky basket | Always (storage tag, by id) | Storage |

All pots (FD, monster pot, juicer, copper pot):
- **Every pot is tried.** Clicking a pot recipe serves a pot already holding that meal; else starts it in the first pot that can take it (heated, not busy with something else, enough slots); else serves any other finished meal to free a pot; else says why no pot could (for example "Copper Pot only has room for 4 ingredients").
- **A meal still in a pot is an ingredient.** Tomato sauce left in a pot can go straight into pasta with meatballs. Using it takes its container too (bowl, cup, bottle), from the pot's container slot or kitchen storage, because the next recipe gives that container back. No container in the kitchen, no meal: the kitchen never makes free bowls. A copper cup soup only counts as the cup version, not as FD's bowl version.
- **Nothing gets stranded.** The ingredients go in all at once or not at all.

- Pots and skillets on CFB blocks, and cutting boards on counters, sit 1px lower so they rest on the surface. This is purely visual.
- FD wheat dough shows in the kitchen. The water recipe uses a sink, or a water bucket in a cabinet or a plain fridge.

Known limits, both CFB's own rules, left as is:
- A fridge with the Preservation upgrade keeps the last item of every stack, so it never gives up a water bucket.
- The kitchen lists only food or ingredient results. FD's straw, tree bark and log stripping don't appear.
- With one item that fits two of a recipe's ingredients (FD's vegetable noodles: "carrot" and "any vegetable but melon"), CFB can hand that one item to both, even with another vegetable in storage. The pot then refuses with "couldn't fetch every ingredient" and nothing is lost.

## How it works

Everything uses CFB 1.21.1's own extension points. Mixins only fill gaps those don't cover.

| Piece | File | What it does |
|---|---|---|
| Wiring | `kitchen/FdKitchenCompat.java` | Registers the block capabilities. On every `PopulateCookingRegistryEvent`, registers our recipe handlers and the "missing X" tooltips. The event fires after CFB's own FD addon, so our handlers replace CFB's for the same recipe class. |
| Block parts | `kitchen/FdKitchenProcessors.java` | Gives FD block entities CFB's `KitchenItemProcessor` capability. Returning `null` keeps a block out of the kitchen. Also holds the join rules (`cookwareJoins`, `onCounter`). |
| Pots | `PotProcessor`, `PotSlots`, `CheckedPotItemProcessor`, `CookingPotKitchenRecipeHandler` | One set of classes for every pot laid out like FD's (inputs, meal, container, output slots). `PotSlots` says where things are; `CheckedPotItemProcessor` moves ingredients in, all or nothing, after checking the pot has room and would still match; `PotProcessor` serves; `CookingPotKitchenRecipeHandler.serveOrCook` picks the pot (every pot recipe handler calls it). |
| Meals as ingredients | `PotMealProvider` | A `kitchen_item_provider` capability on every pot, under the same join rule as its processor. Offers the meal slot, charging one container per serving. |
| Skillet, stove | `FireCookingProcessor`, `SmeltingKitchenRecipeHandler` | Fire cooking for `RecipeType.SMELTING`. Tries each skillet and stove in turn; CFB's oven still works as before. |
| Cutting board | `CuttingBoardKitchenRecipeHandler` | Instant cut, uses the kitchen knife first |
| Dough | `DoughKitchenRecipeHandler`, `mixin/kitchen/DoughRecipeMixin` | Handles FD's custom `DoughRecipe`, and gives it a result item so CFB can list it |
| Extra ingredients | `KitchenIngredients.extend` | Adds ingredients CFB can't see on its own: the cutting tool, and the wheat and water of `DoughRecipe` (whose `getIngredients()` is empty). `CraftingOperationMixin` (server) and `KitchenMenuMixin` (client preview) wrap each `Recipe.getIngredients()` call in CFB with it. |
| Keeping CFB out | `mixin/kitchen/KitchenImplMixin` | CFB registers its own pot processor as a fallback. This stops it for pots that fail our join rule. |
| Storage | `data/cookingforblockheads/tags/block/kitchen_item_providers.json` | FD cabinets |
| Listing | `data/cookingforblockheads/tags/item/ingredients.json` | Makes wheat dough count as an ingredient so the kitchen lists it |
| Dungeons Delight | `compat/dungeonsdelight/` | Monster pot processor and recipe handler. Called from `FdKitchenCompat` and `FdKitchenProcessors` only when `FdKitchenCompat.DUNGEONS_DELIGHT` is true, so no DD class loads without DD. The monster pot needs no `KitchenImplMixin` case: it isn't an FD `CookingPotBlockEntity`, so CFB's fallback never adds it. |
| Expanded Delight | `compat/expandeddelight/` | Juicer processor and recipe handler, gated by `FdKitchenCompat.EXPANDED_DELIGHT` |
| Miner's Delight | `compat/minersdelight/` | Copper pot processor and meal provider (cup variants through `PotSlots.mealFor`), gated by `FdKitchenCompat.MINERS_DELIGHT`. Its recipes are FD's own, so no new handler. |
| Tests | `gametest/KitchenGameTests.java`, `gametest/DungeonsDelightGameTests.java`, `gametest/ExpandedDelightGameTests.java`, `gametest/PotGameTests.java` | Builds small kitchens on a `GameTestServer` and checks that recipes can be crafted, plus the preview data sent to the client |

## Adding an FD addon

For a mod that adds new FD-style blocks or recipe types:

1. **Recipes on existing FD blocks.** Recipes of FD's own types (pot, cutting board), or plain shaped/shapeless recipes, need nothing. They show up if the result is food or tagged `cookingforblockheads:foods` / `cookingforblockheads:ingredients`. Tag intermediate results (doughs, sauces) as ingredients, not things like straw.
2. **A new block that cooks.** If it's laid out like FD's pot, describe it with `PotSlots`, register a `PotProcessor` wrapping a `CheckedPotItemProcessor`, and a `PotMealProvider` under the same join rule (see the DD, ED and MD compat). Otherwise register a `KitchenItemProcessor` for its block entity in `FdKitchenProcessors.registerCapabilities`. Return `null` when it shouldn't join, for example when it's off heat. Put any placement rule next to `cookwareJoins`.
3. **A new recipe type.** Register a `KitchenRecipeHandler` for its recipe class in `FdKitchenCompat.onPopulateCookingRegistry`. Extend the closest CFB handler. Call `registerProcessorRecipeType` so the tooltip says what's missing, and add the text to `en_us.json`.
4. **A recipe with hidden inputs.** If `getIngredients()` returns an empty or short list, add a case to `KitchenIngredients.extend`. The server and the client preview both use it.
5. **Keep it optional.** Put the addon's classes in their own `compat/<addon>` package and call them behind a `ModList` check, as `FdKitchenCompat.DUNGEONS_DELIGHT` does. In `build.gradle` use `compileOnly` plus `localRuntime` (dev runs only), and declare it `optional` in `neoforge.mods.toml`. On the Modrinth maven, a version number shared by Fabric and NeoForge builds may resolve to the Fabric jar; use the NeoForge build's version id instead (see `runiclib_version`). GameTests should reference the addon only by id and pass when it is absent.
6. **Storage blocks.** Add their block tag to `kitchen_item_providers.json`, with `"required": false` so the mod stays optional.
7. **Test it.** Add a GameTest next to the existing ones (template `empty`, a cooking table at (1,1,1)) and run `./gradlew runGameTestServer`.

Rules we settled on:
- One click per recipe stage, no auto-chaining.
- The pot and skillet join only on heat or a CFB block, and the cutting board only on a counter. Don't connect these through tags.
- Cutting wears the knife.

Mixin traps:
- Name targets with their full descriptor when the class has overloads. A bare name such as `"updateMatrixSlots"` hooks only the first overload. If another target in the same `@WrapOperation` still matches, the miss is silent. Set `require` to the number of hook points you expect.
- Prefer CFB's API to a mixin. CFB's internals change between versions.
