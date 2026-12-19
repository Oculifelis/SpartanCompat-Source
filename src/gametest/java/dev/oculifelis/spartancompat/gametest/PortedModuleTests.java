package dev.oculifelis.spartancompat.gametest;

import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.melee;
import static dev.oculifelis.spartancompat.gametest.SourceTraitTests.zombie;

import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.content.WeaponKind;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Eternal Starlight, Eidolon, Embers, Create: Deep Dark, Legendary Monsters, Iron's Spellbooks, Ice and Fire and
 * Gany's Collection: module state against the loaded mods, and each new trait against a real mob.
 */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class PortedModuleTests {
    private PortedModuleTests() {}

    private static final BlockPos A = new BlockPos(2, 2, 2), B = new BlockPos(4, 2, 2);

    /** Materials each module should register while its mod is loaded. */
    private static final Map<String, List<String>> MODULES = new LinkedHashMap<>();
    static {
        MODULES.put("eternal_starlight", List.of("amaramber", "deepsilver", "flowglaze", "glacite", "malarite", "starfire",
                "starlit_diamond", "thermal_springstone", "unrealium"));
        MODULES.put("eidolon_repraised", List.of("silver"));
        MODULES.put("embers", List.of("dawnstone"));
        MODULES.put("create_deep_dark", List.of("echo"));
        MODULES.put("legendary_monsters", List.of("enderitium"));
        MODULES.put("irons_spellbooks", List.of("arcane", "mithril", "pyrium"));
        MODULES.put("iceandfire", List.of("dragonbone", "flamed_dragonbone", "iced_dragonbone", "shocked_dragonbone",
                "fire_dragonsteel", "ice_dragonsteel", "lightning_dragonsteel"));
        MODULES.put("ganyscollection", List.of("endium", "blaze", "ice"));
    }

    /** Each module registers all 24 weapons of its materials exactly when it is active, and its ingot exists then. */
    @GameTest(template = "arena")
    public static void moduleState(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (var e : MODULES.entrySet()) {
            CompatConfig.Module module = CompatConfig.module(e.getKey());
            if (module == null) { problems.add(e.getKey() + " module missing"); continue; }
            boolean loaded = ModList.get().isLoaded(CompatConfig.modIdOf(e.getKey()));
            boolean active = module.active();
            if (loaded && module.enabled() && !module.standingAside() && !active) problems.add(e.getKey() + " loaded but inactive");
            for (String mat : e.getValue()) {
                int count = 0;
                for (WeaponKind kind : WeaponKind.values())
                    if (BuiltInRegistries.ITEM.get(SpartanCompat.id(CompatItems.itemId(mat, kind))) != Items.AIR) count++;
                if (active && count != WeaponKind.values().length) problems.add(mat + " has " + count + " weapons");
                if (!active && count != 0) problems.add(mat + " registered " + count + " weapons with the module off");
                CompatConfig.Material m = CompatItems.SETTINGS.get(mat);
                if (active && loaded && m != null && !BuiltInRegistries.ITEM.containsKey(new ResourceLocation(m.ingot())))
                    problems.add(mat + " ingot " + m.ingot() + " missing from the loaded mod");
            }
            SpartanCompat.LOG.info("[test] module {}: mod loaded={} active={}", e.getKey(), loaded, active);
        }
        helper.assertTrue(problems.isEmpty(), "module problems: " + problems);
        helper.succeed();
    }

    private static WeaponMaterial any() {
        return CompatItems.MATERIALS.values().iterator().next();
    }

    @GameTest(template = "arena")
    public static void starlightTraits(GameTestHelper helper) {
        var z = zombie(helper, A);
        var other = zombie(helper, B);
        DamageSource src = helper.getLevel().damageSources().generic();
        var conc = melee(SourceTraits.CONCENTRATION);
        float last = 0;
        for (int i = 0; i < 5; i++) last = conc.modifyDamageDealt(any(), 4f, src, other, z);
        helper.assertTrue(Math.abs(last - 5f) < 0.01f, "concentration at full focus gave " + last);
        helper.assertTrue(conc.modifyDamageDealt(any(), 4f, src, other, other) == 4f, "concentration kept focus on a new target");

        int before = z.getTicksFrozen();
        melee(SourceTraits.FROSTBITE).onHitEntity(any(), ItemStack.EMPTY, z, other, null);
        helper.assertTrue(z.getTicksFrozen() == before + 80, "frostbite added " + (z.getTicksFrozen() - before));

        // Zombies are undead and shrug off poison, so a pig takes the hit.
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 2, 4));
        melee(SourceTraits.MALARITE_POISON).onHitEntity(any(), ItemStack.EMPTY, pig, z, null);
        helper.assertTrue(pig.hasEffect(MobEffects.POISON), "malarite did not poison");

        int fire = z.getRemainingFireTicks();
        melee(SourceTraits.SCORCHING).onHitEntity(any(), ItemStack.EMPTY, z, other, null);
        helper.assertTrue(z.getRemainingFireTicks() >= Math.max(0, fire) + 190, "scorching added too little fire");

        melee(SourceTraits.STARFIRE).onHitEntity(any(), ItemStack.EMPTY, other, z, null);
        var starfire = net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("eternal_starlight", "starfire"));
        if (starfire != null) helper.assertTrue(other.hasEffect(starfire), "starfire effect missing");
        else helper.assertTrue(other.getRemainingFireTicks() > 0, "starfire fallback did not ignite");

        if (CompatItems.MATERIALS.containsKey("unrealium")) {
            ItemStack u = SourceTraitTests.weapon(helper, "unrealium");
            helper.assertTrue(u.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_KNOCKBACK),
                    "unrealium lacks its knockback modifier");
        }
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void heatEchoVoid(GameTestHelper helper) {
        var z = zombie(helper, A);
        var attacker = zombie(helper, B);
        DamageSource src = helper.getLevel().damageSources().generic();
        var heat = melee(SourceTraits.HEAT_SINK);
        float out = 0;
        int max = TraitConfig.integer("heat_sink_max_heat");
        for (int i = 0; i < max; i++) out = heat.modifyDamageDealt(any(), 4f, src, attacker, z);
        helper.assertTrue(out == 4f + TraitConfig.number("heat_sink_fire_damage"), "heat sink full hit gave " + out);
        helper.assertTrue(z.getRemainingFireTicks() > 0, "heat sink did not ignite");

        var voidEdge = melee(SourceTraits.VOID_EDGE);
        helper.assertTrue(voidEdge.modifyDamageDealt(any(), 4f, src, attacker, z) == 4f, "void edge bonus on a zombie");
        var enderman = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(2, 2, 4));
        helper.assertTrue(voidEdge.modifyDamageDealt(any(), 4f, src, attacker, enderman) == 6f, "void edge missed the enderman");

        z.setYRot(0); z.setYHeadRot(0);
        var behind = z.position().add(0, 0, -2);
        attacker.moveTo(behind.x, behind.y, behind.z);
        helper.assertTrue(SourceTraits.fromBehind(attacker, z), "echo strike: attacker behind not detected");
        var front = z.position().add(0, 0, 2);
        attacker.moveTo(front.x, front.y, front.z);
        helper.assertFalse(SourceTraits.fromBehind(attacker, z), "echo strike: attacker in front counted as behind");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void dragonTraits(GameTestHelper helper) {
        var z = zombie(helper, A);
        var attacker = zombie(helper, B);
        DamageSource src = helper.getLevel().damageSources().generic();
        melee(CompatTraits.DRAGONBLOOD_FLAME).onHitEntity(any(), ItemStack.EMPTY, z, attacker, null);
        helper.assertTrue(z.getRemainingFireTicks() > 0, "dragon fire did not ignite");
        melee(CompatTraits.DRAGONSTEEL_FROST).onHitEntity(any(), ItemStack.EMPTY, attacker, z, null);
        var slow = attacker.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(slow != null && slow.getAmplifier() == 2, "dragonsteel frost slowness wrong: " + slow);
        helper.assertTrue(attacker.hasEffect(MobEffects.DIG_SLOWDOWN), "dragonsteel frost lacks mining fatigue");
        helper.assertTrue(melee(CompatTraits.DRAGON_BANE).modifyDamageDealt(any(), 4f, src, attacker, z) == 4f, "dragon bane on a zombie");
        var dragon = BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation("iceandfire", "fire_dragon"));
        if (dragon.isPresent()) {
            helper.assertTrue(dragon.get().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    SpartanCompat.id("fire_dragons"))), "fire dragon not in spartan_compat:fire_dragons");
        }
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void enderWarping(GameTestHelper helper) {
        var z = zombie(helper, new BlockPos(4, 2, 4));
        var attacker = zombie(helper, A);
        var start = z.position();
        CompatTraits.resetWarpCooldown(attacker);
        boolean moved = CompatTraits.tryWarp(z, attacker, 1.0);
        helper.assertTrue(moved && z.position().distanceTo(start) > 1.0, "ender warping did not move the target");
        helper.assertFalse(CompatTraits.tryWarp(z, attacker, 1.0), "ender warping ignored its cooldown");
        if (CompatItems.MATERIALS.containsKey("endium")) SourceTraitTests.assertCarries(helper, "endium", CompatTraits.ENDER_WARPING);
        helper.succeed();
    }
}
