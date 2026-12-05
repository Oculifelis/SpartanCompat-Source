package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.SpartanCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Checks what src/gametest/kubejs/server_scripts/sctest.js changed. Skips when KubeJS is absent. */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class KubeJsChecks {
    private KubeJsChecks() {}

    @GameTest(template = "arena")
    public static void kubejsScriptApplied(GameTestHelper helper) {
        if (!ModList.get().isLoaded("kubejs") || !ModList.get().isLoaded("botania")) {
            SpartanCompat.LOG.info("[test] KubeJS check skipped (kubejs or botania not loaded)");
            helper.succeed();
            return;
        }
        var recipes = helper.getLevel().getRecipeManager();
        Recipe<?> sword = recipes.byKey(new ResourceLocation(SpartanCompat.MOD_ID, "manasteel_longsword")).orElse(null);
        helper.assertTrue(sword != null, "manasteel_longsword recipe missing");
        boolean rod = false, handle = false;
        for (Ingredient in : sword.getIngredients()) {
            for (ItemStack s : in.getItems()) {
                rod |= s.is(Items.BLAZE_ROD);
                handle |= BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("spartanweaponry:handle");
            }
        }
        helper.assertTrue(rod && !handle, "replaceInput not applied (blaze rod " + rod + ", handle " + handle + ")");
        Recipe<?> added = recipes.byKey(new ResourceLocation("kubejs", "sctest_dagger_to_diamond")).orElse(null);
        helper.assertTrue(added != null, "added shapeless recipe missing");
        helper.assertTrue(added.getResultItem(helper.getLevel().registryAccess()).is(Items.DIAMOND), "added recipe has the wrong result");
        var halberd = BuiltInRegistries.ITEM.get(new ResourceLocation(SpartanCompat.MOD_ID, "manasteel_halberd"));
        TagKey<net.minecraft.world.item.Item> marker = TagKey.create(Registries.ITEM, new ResourceLocation("kubejs_test", "marker"));
        helper.assertTrue(new ItemStack(halberd).is(marker), "tag add not applied");
        SpartanCompat.LOG.info("[test] KUBEJS PASS: replaceInput, shapeless add and tag add applied");
        helper.succeed();
    }
}
