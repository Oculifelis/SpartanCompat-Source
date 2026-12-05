package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.config.MetalSourceConfig;
import dev.oculifelis.spartancompat.content.MetalSources;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.xiyu.spartanweaponryunofficial.api.IWeaponTraitContainer;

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
        Item sword = BuiltInRegistries.ITEM.get(ResourceLocation.parse("spartan_weaponry_unofficial:silver_longsword"));
        Item halberd = BuiltInRegistries.ITEM.get(ResourceLocation.parse("spartan_weaponry_unofficial:silver_halberd"));
        try {
            boolean cnc = ModList.get().isLoaded("caverns_and_chasms");
            String expected = cnc ? MetalSourceConfig.CAVERNS_AND_CHASMS : MetalSourceConfig.SPARTAN;
            if (!expected.equals(MetalSourceConfig.resolve("silver"))) helper.fail("auto silver resolved to " + MetalSourceConfig.resolve("silver"));
            if (hasUndead(sword) == cnc) helper.fail("default silver longsword undead bonus = " + hasUndead(sword));

            MetalSources.applySilver(true);
            if (hasUndead(sword) || hasUndead(halberd)) helper.fail("silver kept the undead bonus while following Caverns and Chasms");
            if (!MetalSources.followsCavernsAndChasms(sword)) helper.fail("silver longsword not marked for magic damage");
            if (cnc) {
                var mods = new ItemStack(sword).getAttributeModifiers();
                boolean magic = mods.modifiers().stream().anyMatch(e -> e.attribute().is(MetalSources.CC_MAGIC_DAMAGE)
                        && e.modifier().amount() == 4.0 && e.slot() == EquipmentSlotGroup.MAINHAND);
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

    private static final class ThrownProbe extends org.xiyu.spartanweaponryunofficial.entity.projectile.ThrowingWeaponEntity {
        ThrownProbe(LivingEntity owner, ItemStack stack) {
            super(org.xiyu.spartanweaponryunofficial.init.ModEntities.THROWING_WEAPON.get(), owner, owner.level(), stack);
            setWeapon(stack);
            setBaseDamage(4);
        }

        void strike(LivingEntity target) {
            super.onHitEntity(new EntityHitResult(target));
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** Health the target loses from one hit, with the main hand's attribute modifiers applied like a held item. */
    private static final List<String> HITS = new ArrayList<>();
    private static final List<String> LAST_HITS = new ArrayList<>();
    private static float magicSum;
    private static Pig watched;
    private static boolean listening;

    private static void listen() {
        if (listening) return;
        listening = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
            if (e.getEntity() != watched) return;
            HITS.add(e.getSource().getMsgId() + "=" + e.getNewDamage());
            if (e.getSource().is(net.neoforged.neoforge.common.Tags.DamageTypes.IS_MAGIC)) magicSum += e.getNewDamage();
        });
    }

    private static float drop(Pig pig, Player player, ItemStack mainHand, Consumer<Pig> hit) {
        listen();
        watched = pig;
        HITS.clear();
        magicSum = 0;
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        List<Runnable> undo = new ArrayList<>();
        mainHand.getAttributeModifiers().forEach(EquipmentSlotGroup.MAINHAND, (Holder<Attribute> attr, AttributeModifier mod) -> {
            var inst = player.getAttribute(attr);
            if (inst != null && !inst.hasModifier(mod.id())) {
                inst.addTransientModifier(mod);
                undo.add(() -> inst.removeModifier(mod.id()));
            }
        });
        pig.setHealth(pig.getMaxHealth());
        pig.invulnerableTime = 0;
        hit.accept(pig);
        float lost = magicSum;
        LAST_HITS.add(String.join(",", HITS));
        undo.forEach(Runnable::run);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        pig.invulnerableTime = 0;
        return lost;
    }

    /** Silver deals Caverns and Chasms magic damage on melee hits, arrows and thrown weapons, once per hit. */
    @GameTest(template = "arena")
    public static void silverMagicDamageHits(GameTestHelper helper) {
        if (!ModList.get().isLoaded("caverns_and_chasms")) { helper.succeed(); return; }
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        pig.setNoGravity(true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item sword = item("spartan_weaponry_unofficial:silver_longsword");
        Item bow = item("spartan_compat:silver_longbow");
        Item knife = item("spartan_compat:silver_throwing_knife");
        try {
            LAST_HITS.clear();
            float[][] lost = new float[2][4];
            for (int mode = 0; mode < 2; mode++) {
                boolean magic = mode == 0;
                MetalSources.applySilver(magic);
                if (magic && (!MetalSources.followsCavernsAndChasms(bow) || !MetalSources.followsCavernsAndChasms(knife)))
                    helper.fail("silver longbow or throwing knife not marked for magic damage");
                ItemStack bowStack = new ItemStack(bow);
                lost[mode][0] = drop(pig, player, new ItemStack(sword),
                        p -> p.hurt(p.damageSources().playerAttack(player), 5));
                Arrow held = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), bowStack);
                lost[mode][1] = drop(pig, player, bowStack.copy(), p -> p.hurt(p.damageSources().arrow(held, player), 5));
                Arrow loose = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), bowStack);
                lost[mode][2] = drop(pig, player, ItemStack.EMPTY, p -> p.hurt(p.damageSources().arrow(loose, player), 5));
                ThrownProbe thrown = new ThrownProbe(player, new ItemStack(knife));
                thrown.setPos(pig.getX(), pig.getY() + 0.5, pig.getZ());
                lost[mode][3] = drop(pig, player, ItemStack.EMPTY, thrown::strike);
            }
            String[] names = {"melee", "arrow from a held bow", "arrow after the bow left the hand", "thrown knife"};
            float[] extra = {4f, 2f, 2f, 2f};
            for (int i = 0; i < 4; i++) {
                float got = lost[0][i] - lost[1][i];
                if (Math.abs(got - extra[i]) > 0.01f)
                    helper.fail(names[i] + " magic damage was " + got + ", expected " + extra[i] + " (" + lost[0][i] + " vs " + lost[1][i] + ") hits " + LAST_HITS);
            }
        } finally {
            MetalSources.apply();
        }
        helper.succeed();
    }
}
