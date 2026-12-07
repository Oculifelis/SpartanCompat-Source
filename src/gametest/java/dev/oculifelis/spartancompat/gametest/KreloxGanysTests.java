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

/** Aether skyroot and holystone traits, Gany's Collection endium, blaze and ice, and the Ender Warping trait. */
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
        SourceTraitTests.weapon(helper, "rose_gold");
        helper.assertTrue(SourceTraitTests.weapon(helper, "endium").getMaxDamage() == 500, "endium durability not 500");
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
