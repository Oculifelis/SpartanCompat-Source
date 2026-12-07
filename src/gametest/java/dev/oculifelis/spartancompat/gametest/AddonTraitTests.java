package dev.oculifelis.spartancompat.gametest;

import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.assertCarries;
import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.mat;
import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.melee;
import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.player;
import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.weapon;
import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.zombie;

import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.AddonTraits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Blue Skies, Gobber, Simple Ores, Aether family and rose gold materials and their traits. */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class AddonTraitTests {
    private AddonTraitTests() {}

    private static final BlockPos A = new BlockPos(2, 2, 2), B = new BlockPos(4, 2, 2);
    private static final String[] NEW = {"pyrope", "aquite", "diopside", "charoite", "horizonite", "gobber",
            "nether_gobber", "end_gobber", "mythril", "adamantium", "onyx", "skyroot", "holystone", "skyjade",
            "stratus", "aetherite", "rose_gold"};

    /** All seventeen new materials register a full weapon set in the full run. */
    @GameTest(template = "arena")
    public static void addonMaterialsRegistered(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        for (String m : NEW) if (!CompatItems.MATERIALS.containsKey(m)) missing.add(m);
        helper.assertTrue(missing.isEmpty(), "materials not active: " + missing);
        for (String m : NEW) weapon(helper, m);
        helper.assertTrue(mat(helper, "end_gobber").getUses() == 8000, "end gobber durability");
        helper.assertTrue(CompatItems.SETTINGS.get("end_gobber").unbreakable(), "end gobber not unbreakable");
        helper.assertTrue(CompatItems.SETTINGS.get("nether_gobber").fireproof(), "nether gobber not fireproof");
        helper.assertTrue(CompatItems.SETTINGS.get("aetherite").fireproof(), "aetherite not fireproof");
        helper.succeed();
    }

    /** Rose gold follows the forge:ingots/rose_gold tag file, not a mod id. */
    @GameTest(template = "arena")
    public static void roseGoldTagGate(GameTestHelper helper) {
        boolean glitter = ModList.get().isLoaded("goldenglitter");
        helper.assertTrue(CompatConfig.present("rose_gold") == glitter, "rose gold presence should follow GoldenGlitter's tag file (loaded: " + glitter + ")");
        helper.assertFalse(CompatConfig.present("no_such_module"), "absent module counted as present");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void searing(GameTestHelper helper) {
        assertCarries(helper, "horizonite", AddonTraits.SEARING);
        Zombie z = zombie(helper, A);
        DamageSource src = helper.getLevel().damageSources().generic();
        AddonTraits.SEARING.get().getMeleeCallback().orElseThrow()
                .onHitEntity(mat(helper, "horizonite"), weapon(helper, "horizonite"), z, z, null);
        helper.assertTrue(z.getRemainingFireTicks() > 0, "searing did not set fire");
        helper.assertTrue(melee(AddonTraits.SEARING).modifyDamageDealt(mat(helper, "horizonite"), 4f, src, z, z) == 4f, "searing changed damage");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void decapitate(GameTestHelper helper) {
        assertCarries(helper, "nether_gobber", AddonTraits.DECAPITATE);
        WitherSkeleton ws = helper.spawnWithNoFreeWill(EntityType.WITHER_SKELETON, A);
        Zombie z = zombie(helper, B);
        DamageSource src = helper.getLevel().damageSources().generic();
        WeaponMaterial m = mat(helper, "nether_gobber");
        float dealt = melee(AddonTraits.DECAPITATE).modifyDamageDealt(m, 5f, src, z, ws);
        helper.assertTrue(dealt >= ws.getHealth(), "decapitate not lethal on a wither skeleton: " + dealt);
        helper.assertTrue(melee(AddonTraits.DECAPITATE).modifyDamageDealt(m, 5f, src, ws, z) == 5f, "decapitate changed damage on a zombie");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void flameArrows(GameTestHelper helper) {
        var bow = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dev.oculifelis.spartancompat.SpartanCompat.id(
                CompatItems.itemId("onyx", dev.oculifelis.spartancompat.content.WeaponKind.LONGBOW)));
        helper.assertTrue(dev.oculifelis.spartancompat.trait.CompatTraits.has(new ItemStack(bow), AddonTraits.FLAME), "onyx longbow lacks flame");
        Arrow arrow = new Arrow(helper.getLevel(), 0, 0, 0);
        AddonTraits.FLAME.get().getRangedCallback().orElseThrow().onProjectileSpawn(mat(helper, "onyx"), arrow);
        helper.assertTrue(arrow.isOnFire(), "onyx arrow not burning");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void ethereal(GameTestHelper helper) {
        assertCarries(helper, "skyjade", AddonTraits.ETHEREAL);
        ItemStack s = weapon(helper, "skyjade");
        helper.assertTrue(Math.abs(AddonTraits.etherealFactor(s, 0.5f) - 1.5f) < 0.01f, "new skyjade not 150%");
        s.setDamageValue(s.getMaxDamage() / 2);
        helper.assertTrue(Math.abs(AddonTraits.etherealFactor(s, 0.5f) - 1.0f) < 0.02f, "half-worn skyjade not 100%");
        s.setDamageValue(s.getMaxDamage() - 1);
        helper.assertTrue(AddonTraits.etherealFactor(s, 0.5f) < 0.52f, "worn skyjade not near 50%");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void doubleDrops(GameTestHelper helper) {
        assertCarries(helper, "skyroot", AddonTraits.DOUBLE_DROPS);
        Player p = player(helper, weapon(helper, "skyroot"));
        Zombie z = zombie(helper, A);
        List<ItemEntity> drops = new ArrayList<>();
        Vec3 v = z.position();
        drops.add(new ItemEntity(helper.getLevel(), v.x, v.y, v.z, new ItemStack(Items.ROTTEN_FLESH, 2)));
        LivingDropsEvent event = new LivingDropsEvent(z, helper.getLevel().damageSources().playerAttack(p), drops, 0, true);
        AddonTraits.Events.onDrops(event);
        helper.assertTrue(event.getDrops().size() == 2, "skyroot did not double drops: " + event.getDrops().size());
        Player plain = player(helper, new ItemStack(Items.IRON_SWORD));
        List<ItemEntity> one = new ArrayList<>();
        one.add(new ItemEntity(helper.getLevel(), v.x, v.y, v.z, new ItemStack(Items.ROTTEN_FLESH)));
        LivingDropsEvent other = new LivingDropsEvent(z, helper.getLevel().damageSources().playerAttack(plain), one, 0, true);
        AddonTraits.Events.onDrops(other);
        helper.assertTrue(other.getDrops().size() == 1, "drops doubled without skyroot");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void prospect(GameTestHelper helper) {
        assertCarries(helper, "holystone", AddonTraits.PROSPECT);
        Player p = player(helper, weapon(helper, "holystone"));
        helper.assertFalse(AddonTraits.isFullStrength(p), "unmarked player counted as full strength");
        AddonTraits.markFullStrength(p);
        helper.assertTrue(AddonTraits.isFullStrength(p), "marked player not full strength");
        helper.assertTrue(AddonTraits.isFullStrength(zombie(helper, A)), "mobs should always swing at full strength");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void reactive(GameTestHelper helper) {
        assertCarries(helper, "aetherite", AddonTraits.REACTIVE);
        Zombie attacker = zombie(helper, A);
        attacker.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, weapon(helper, "aetherite"));
        Zombie victim = zombie(helper, B);
        WeaponMaterial m = mat(helper, "aetherite");
        DamageSource src = helper.getLevel().damageSources().mobAttack(attacker);
        AddonTraits.forgetLastHit(attacker);
        helper.assertTrue(melee(AddonTraits.REACTIVE).modifyDamageDealt(m, 6f, src, attacker, victim) == 6f, "bonus with no earlier hit");
        victim.hurt(src, 6f);
        helper.runAfterDelay(2, () -> {
            float second = melee(AddonTraits.REACTIVE).modifyDamageDealt(m, 6f, src, attacker, victim);
            helper.assertTrue(second > 6f && second <= 6.7f, "reactive bonus wrong: " + second);
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void floating(GameTestHelper helper) {
        assertCarries(helper, "aetherite", AddonTraits.FLOATING);
        Vec3 v = helper.absoluteVec(new Vec3(3, 8, 3));
        ItemEntity item = new ItemEntity(helper.getLevel(), v.x, v.y, v.z, weapon(helper, "aetherite"));
        item.setDeltaMovement(0, -1.0, 0);
        AddonTraits.applyFloat(item);
        helper.assertTrue(item.getDeltaMovement().y >= -0.08 - 1e-6, "floating item still falls fast: " + item.getDeltaMovement().y);
        helper.succeed();
    }
}
