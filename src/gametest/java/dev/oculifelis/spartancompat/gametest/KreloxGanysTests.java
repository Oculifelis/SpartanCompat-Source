package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.trait.CompatTraits;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Aether skyroot and holystone traits, Deep Aether, Gobber and SimpleOres materials, Gany's Collection endium, blaze and ice, and the Ender Warping trait. */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class KreloxGanysTests {
    private KreloxGanysTests() {}

    private static final BlockPos A = new BlockPos(2, 2, 2), B = new BlockPos(4, 2, 2);

    @GameTest(template = "arena")
    public static void newMaterialTraits(GameTestHelper helper) {
        SourceTraitTests.assertCarries(helper, "skyroot", CompatTraits.DOUBLE_DROPS);
        SourceTraitTests.assertCarries(helper, "holystone", CompatTraits.PROSPECT);
        SourceTraitTests.assertCarries(helper, "endium", CompatTraits.ENDER_WARPING);
        SourceTraitTests.assertCarries(helper, "blaze", CompatTraits.IGNITE);
        SourceTraitTests.assertCarries(helper, "ice", CompatTraits.NUMBING);
        // Rose gold is registered only when a loaded mod has a rose gold ingot.
        if (net.neoforged.fml.ModList.get().isLoaded("additionaladditions")) SourceTraitTests.weapon(helper, "rose_gold");
        helper.assertTrue(SourceTraitTests.weapon(helper, "endium").getMaxDamage() == 500, "endium durability not 500");
        helper.succeed();
    }

    /** Deep Aether: skyjade hits at 150% when new, 100% half worn and near 50% at the end; stratus flings like gravitite. */
    @GameTest(template = "arena")
    public static void deepAetherTraits(GameTestHelper helper) {
        SourceTraitTests.assertCarries(helper, "skyjade", CompatTraits.ETHEREAL);
        SourceTraitTests.assertCarries(helper, "stratus", CompatTraits.GRAVITY_STRIKE);
        var s = SourceTraitTests.weapon(helper, "skyjade");
        helper.assertTrue(s.getMaxDamage() == 150, "skyjade durability not 150");
        helper.assertTrue(SourceTraitTests.weapon(helper, "stratus").getMaxDamage() == 2031, "stratus durability not 2031");
        helper.assertTrue(Math.abs(CompatTraits.etherealFactor(s, 0.5f) - 1.5f) < 0.01f, "new skyjade not 150%");
        s.setDamageValue(s.getMaxDamage() / 2);
        helper.assertTrue(Math.abs(CompatTraits.etherealFactor(s, 0.5f) - 1.0f) < 0.02f, "half-worn skyjade not 100%");
        s.setDamageValue(s.getMaxDamage() - 1);
        helper.assertTrue(CompatTraits.etherealFactor(s, 0.5f) < 0.52f, "worn skyjade not near 50%");
        if (net.neoforged.fml.ModList.get().isLoaded("deep_aether")) {
            // A gravitite weapon, the stratus template and a stratus ingot make the stratus weapon, keeping its wear.
            var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
            var gravitite = SourceTraitTests.weapon(helper, "gravitite");
            gravitite.setDamageValue(7);
            var input = new net.minecraft.world.item.crafting.SmithingRecipeInput(
                    new net.minecraft.world.item.ItemStack(items.get(net.minecraft.resources.ResourceLocation.parse("deep_aether:stratus_smithing_template"))),
                    gravitite,
                    new net.minecraft.world.item.ItemStack(items.get(net.minecraft.resources.ResourceLocation.parse("deep_aether:stratus_ingot"))));
            var level = helper.getLevel();
            var out = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING, input, level)
                    .map(r -> r.value().assemble(input, level.registryAccess())).orElse(net.minecraft.world.item.ItemStack.EMPTY);
            helper.assertTrue(out.getItem() == SourceTraitTests.weapon(helper, "stratus").getItem(), "smithing gave " + out);
            helper.assertTrue(out.getDamageValue() == 7, "stratus upgrade lost the wear");
        }
        helper.succeed();
    }

    /** Gobber and Simple Ores: tier numbers, unbreakable and fireproof settings, Decapitate and Flame. */
    @GameTest(template = "arena")
    public static void gobberAndSimpleOres(GameTestHelper helper) {
        var items = dev.oculifelis.spartancompat.content.CompatItems.SETTINGS;
        SourceTraitTests.assertCarries(helper, "nether_gobber", CompatTraits.DECAPITATE);
        helper.assertTrue(SourceTraitTests.weapon(helper, "end_gobber").getMaxDamage() == 8000, "end gobber durability");
        helper.assertTrue(items.get("end_gobber").unbreakable(), "end gobber not unbreakable");
        helper.assertTrue(items.get("nether_gobber").fireproof(), "nether gobber not fireproof");
        SourceTraitTests.weapon(helper, "gobber");
        // Decapitate: one hit kills a wither skeleton, whatever the damage.
        var skel = helper.spawnWithNoFreeWill(EntityType.WITHER_SKELETON, B);
        float dealt = CompatTraits.DECAPITATE.get().getMeleeCallback().orElseThrow().modifyDamageDealt(
                SourceTraitTests.mat(helper, "nether_gobber"), 1.0f, helper.getLevel().damageSources().generic(), null, skel);
        helper.assertTrue(dealt > skel.getHealth(), "decapitate dealt only " + dealt);
        skel.discard();
        // The simpleores module only counts SimpleOres itself, never another mod with the same id.
        var module = dev.oculifelis.spartancompat.config.CompatConfig.module("simpleores");
        helper.assertTrue(module.marker() != null, "simpleores module has no marker");
        boolean loaded = net.neoforged.fml.ModList.get().isLoaded("simpleores");
        if (loaded && !module.hasMarker() && !module.forceEnable()) {
            helper.assertTrue(!items.containsKey("mythril") && !items.containsKey("onyx"), "weapons registered for a different simpleores mod");
            helper.succeed();
            return;
        }
        if (loaded) helper.assertTrue(module.hasMarker(), "SimpleOres is loaded but its marker file was not found");
        SourceTraitTests.weapon(helper, "mythril");
        SourceTraitTests.weapon(helper, "adamantium");
        // Flame is a ranged trait, so the onyx longbow carries it.
        var bow = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dev.oculifelis.spartancompat.SpartanCompat.id(
                dev.oculifelis.spartancompat.content.CompatItems.itemId("onyx", org.xiyu.spartanweaponryunofficial.api.SpartanWeaponryAPI.WeaponItemType.LONGBOW)));
        helper.assertTrue(CompatTraits.has(new net.minecraft.world.item.ItemStack(bow), CompatTraits.FLAME), "onyx longbow lacks flame");
        // Flame: an arrow from an onyx bow leaves burning.
        var arrow = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, helper.getLevel());
        CompatTraits.FLAME.get().getRangedCallback().orElseThrow().onProjectileSpawn(SourceTraitTests.mat(helper, "onyx"), arrow);
        helper.assertTrue(arrow.isOnFire(), "onyx arrow not burning");
        helper.succeed();
    }

    /** A warp moves the target at least a block and a half sideways and leaves it standing clear of blocks. */
    @GameTest(template = "arena")
    public static void enderWarpingMoves(GameTestHelper helper) {
        Zombie z = SourceTraitTests.zombie(helper, B);
        Vec3 from = z.position();
        boolean moved = false;
        for (int i = 0; i < 8 && !moved; i++) moved = CompatTraits.warp(z, 4);
        helper.assertTrue(moved, "warp found no spot in 8 tries");
        double dx = z.getX() - from.x, dz = z.getZ() - from.z;
        helper.assertTrue(Math.max(Math.abs(dx), Math.abs(dz)) >= 1.5, "warp moved only " + Math.hypot(dx, dz));
        helper.assertTrue(Math.abs(dx) <= 4.01 && Math.abs(dz) <= 4.01, "warp went past its range");
        helper.assertTrue(helper.getLevel().noCollision(z), "warped into a block");
        helper.assertTrue(!z.isInWater() && !z.isInLava(), "warped into a liquid");
        z.discard();
        helper.succeed();
    }

    /** The per-attacker cooldown blocks a second warp right away; clearing it allows the next one. */
    @GameTest(template = "arena")
    public static void enderWarpingCooldown(GameTestHelper helper) {
        Player p = SourceTraitTests.player(helper, SourceTraitTests.weapon(helper, "endium"));
        Zombie z = SourceTraitTests.zombie(helper, B);
        CompatTraits.resetWarpCooldown(p);
        boolean first = false;
        for (int i = 0; i < 8 && !first; i++) first = CompatTraits.tryWarp(z, p, 1.0);
        helper.assertTrue(first, "first warp at 100% chance failed");
        helper.assertTrue(!CompatTraits.tryWarp(z, p, 1.0), "second warp ignored the cooldown");
        CompatTraits.resetWarpCooldown(p);
        boolean again = false;
        for (int i = 0; i < 8 && !again; i++) again = CompatTraits.tryWarp(z, p, 1.0);
        helper.assertTrue(again, "warp after the cooldown failed");
        helper.assertTrue(!CompatTraits.tryWarp(SourceTraitTests.zombie(helper, A), null, 0.0), "0% chance warped");
        z.discard();
        helper.succeed();
    }

    /** Bosses never warp. */
    @GameTest(template = "arena")
    public static void enderWarpingSkipsBosses(GameTestHelper helper) {
        var wither = helper.spawnWithNoFreeWill(EntityType.WITHER, B);
        Vec3 from = wither.position();
        for (int i = 0; i < 8; i++) helper.assertTrue(!CompatTraits.tryWarp(wither, null, 1.0), "the wither warped");
        helper.assertTrue(wither.position().equals(from), "the wither moved");
        wither.discard();
        helper.succeed();
    }
}
