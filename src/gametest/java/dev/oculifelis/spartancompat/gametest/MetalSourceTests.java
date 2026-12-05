package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.config.MetalSourceConfig;
import dev.oculifelis.spartancompat.content.MetalSources;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.oblivioussp.spartanweaponry.api.IWeaponTraitContainer;

/** Silver follows Caverns and Chasms (no undead bonus) or Spartan Weaponry (undead bonus) as picked. */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class MetalSourceTests {
    private MetalSourceTests() {}

    private static boolean hasUndead(Item item) {
        return ((IWeaponTraitContainer<?>) item).getAllWeaponTraits().stream().anyMatch(MetalSources::isUndeadBonus);
    }

    @GameTest(template = "arena")
    public static void silverSourceSwitches(GameTestHelper helper) {
        Item sword = ForgeRegistries.ITEMS.getValue(new ResourceLocation("spartanweaponry:silver_longsword"));
        Item halberd = ForgeRegistries.ITEMS.getValue(new ResourceLocation("spartanweaponry:silver_halberd"));
        try {
            boolean cnc = ModList.get().isLoaded("caverns_and_chasms");
            String expected = cnc ? MetalSourceConfig.CAVERNS_AND_CHASMS : MetalSourceConfig.SPARTAN;
            if (!expected.equals(MetalSourceConfig.resolve("silver"))) helper.fail("auto silver resolved to " + MetalSourceConfig.resolve("silver"));
            if (hasUndead(sword) == cnc) helper.fail("default silver longsword undead bonus = " + hasUndead(sword));

            MetalSources.applySilver(true);
            if (hasUndead(sword) || hasUndead(halberd)) helper.fail("silver kept the undead bonus while following Caverns and Chasms");
            if (!MetalSources.followsCavernsAndChasms(sword)) helper.fail("silver longsword not marked for magic damage");
            if (cnc) {
                var attr = ForgeRegistries.ATTRIBUTES.getValue(MetalSources.CC_MAGIC_DAMAGE);
                boolean magic = new ItemStack(sword).getAttributeModifiers(EquipmentSlot.MAINHAND).get(attr).stream()
                        .anyMatch(mod -> mod.getAmount() == 4.0);
                if (!magic) helper.fail("silver longsword has no Caverns and Chasms magic damage");
            }

            MetalSources.applySilver(false);
            if (!hasUndead(sword) || !hasUndead(halberd)) helper.fail("silver lost the undead bonus while following Spartan Weaponry");
            if (MetalSources.followsCavernsAndChasms(sword)) helper.fail("silver longsword still marked for magic damage");

            // The screen saves picks through MetalSourceConfig.set; a Spartan pick wins over auto.
            MetalSourceConfig.set("silver", MetalSourceConfig.SPARTAN);
            if (!MetalSourceConfig.SPARTAN.equals(MetalSourceConfig.resolve("silver"))) helper.fail("saved Spartan pick resolved to " + MetalSourceConfig.resolve("silver"));
            MetalSources.apply();
            if (!hasUndead(sword)) helper.fail("silver lost the undead bonus after picking Spartan Weaponry");
            if (MetalSourceConfig.overlapping().isEmpty() == cnc) helper.fail("overlap list wrong: " + MetalSourceConfig.overlapping());
        } finally {
            MetalSourceConfig.set("silver", MetalSourceConfig.AUTO);
            MetalSources.apply();
        }
        helper.succeed();
    }

    private static final class ThrownProbe extends com.oblivioussp.spartanweaponry.entity.projectile.ThrowingWeaponEntity {
        ThrownProbe(LivingEntity owner, ItemStack stack) {
            super(com.oblivioussp.spartanweaponry.init.ModEntities.THROWING_WEAPON.get(), owner, owner.level());
            setWeapon(stack);
            setBaseDamage(4);
        }

        void strike(LivingEntity target) {
            super.onHitEntity(new EntityHitResult(target));
        }
    }

    private static final class ArrowProbe extends Arrow {
        ArrowProbe(Level level, LivingEntity owner) {
            super(level, owner);
        }

        void strike(LivingEntity target) {
            setDeltaMovement(new Vec3(0, 0, 1));
            super.onHitEntity(new EntityHitResult(target));
        }
    }

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    /** Health the target loses from one hit, with the given main hand item. */
    private static float drop(Pig pig, Player player, ItemStack mainHand, Consumer<Pig> hit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        pig.setHealth(pig.getMaxHealth());
        pig.invulnerableTime = 0;
        float before = pig.getHealth();
        hit.accept(pig);
        float lost = before - pig.getHealth();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        pig.invulnerableTime = 0;
        return lost;
    }

    /** A silver bow arrow, marked by the join hook while the bow is in the main hand. */
    private static ArrowProbe firedArrow(GameTestHelper helper, Player player, Pig pig, Item bow) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bow));
        ArrowProbe arrow = new ArrowProbe(helper.getLevel(), player);
        arrow.setPos(pig.getX(), pig.getY() + 3, pig.getZ());
        arrow.setNoGravity(true);
        helper.getLevel().addFreshEntity(arrow);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return arrow;
    }

    /** Silver deals Caverns and Chasms magic damage on melee hits, arrows and thrown weapons, once per hit. */
    @GameTest(template = "arena")
    public static void silverMagicDamageHits(GameTestHelper helper) {
        if (!ModList.get().isLoaded("caverns_and_chasms")) { helper.succeed(); return; }
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        pig.setNoGravity(true);
        Player player = helper.makeMockPlayer();
        Item sword = item("spartanweaponry:silver_longsword");
        Item bow = item("spartanweaponry:silver_longbow");
        Item knife = item("spartanweaponry:silver_throwing_knife");
        String[] names = {"melee", "arrow from a held bow", "arrow after the bow left the hand", "thrown knife, stack still held", "thrown knife, hand empty"};
        float[] extra = {4f, 2f, 2f, 2f, 2f};
        try {
            float[][] lost = new float[2][names.length];
            for (int mode = 0; mode < 2; mode++) {
                boolean magic = mode == 0;
                MetalSources.applySilver(magic);
                if (magic && (!MetalSources.followsCavernsAndChasms(bow) || !MetalSources.followsCavernsAndChasms(knife)))
                    helper.fail("silver longbow or throwing knife not marked for magic damage");
                lost[mode][0] = drop(pig, player, new ItemStack(sword), p -> {
                    p.hurt(p.damageSources().playerAttack(player), 5);
                    EnchantmentHelper.doPostDamageEffects(player, p);
                });
                ArrowProbe held = firedArrow(helper, player, pig, bow);
                if (magic && MetalSources.projectileMagic(held) != 2f) helper.fail("silver bow arrow not marked: " + MetalSources.projectileMagic(held));
                lost[mode][1] = drop(pig, player, new ItemStack(bow), held::strike);
                ArrowProbe loose = firedArrow(helper, player, pig, bow);
                lost[mode][2] = drop(pig, player, ItemStack.EMPTY, loose::strike);
                ThrownProbe inHand = new ThrownProbe(player, new ItemStack(knife));
                lost[mode][3] = drop(pig, player, new ItemStack(knife), inHand::strike);
                ThrownProbe last = new ThrownProbe(player, new ItemStack(knife));
                lost[mode][4] = drop(pig, player, ItemStack.EMPTY, last::strike);
            }
            for (int i = 0; i < names.length; i++) {
                float got = lost[0][i] - lost[1][i];
                if (lost[1][i] <= 0f) helper.fail(names[i] + " did no base damage");
                if (Math.abs(got - extra[i]) > 0.01f)
                    helper.fail(names[i] + " magic damage was " + got + ", expected " + extra[i] + " (" + lost[0][i] + " vs " + lost[1][i] + ")");
            }
        } finally {
            MetalSources.apply();
        }
        helper.succeed();
    }
}
