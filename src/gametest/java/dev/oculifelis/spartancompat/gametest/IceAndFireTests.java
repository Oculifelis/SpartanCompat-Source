package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegistryManager;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;

/**
 * The Ice and Fire module. With Ice and Fire alone its weapons register and their traits work. With Spartan Weaponry:
 * Ice and Fire (spartanfire) also loaded, the module stands aside: none of our Ice and Fire weapons register, and
 * spartanfire's weapons get our weapon-type tags (and Thaumaturge aspects when Thaumaturge is loaded).
 */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class IceAndFireTests {
    private IceAndFireTests() {}

    private static final String[] OUR_MATS = {"dragonbone", "flamed_dragonbone", "iced_dragonbone", "shocked_dragonbone",
            "fire_dragonsteel", "ice_dragonsteel", "lightning_dragonsteel"};
    private static final BlockPos A = new BlockPos(2, 2, 2), B = new BlockPos(4, 2, 2), C = new BlockPos(4, 2, 4), D = new BlockPos(2, 2, 4);

    private static boolean active() {
        CompatConfig.Module m = CompatConfig.module("iceandfire");
        return m != null && m.active();
    }

    private static ItemStack ours(GameTestHelper helper, String id) {
        Item item = BuiltInRegistries.ITEM.get(SpartanCompat.id(id));
        helper.assertTrue(item != Items.AIR, id + " not registered");
        return new ItemStack(item);
    }

    private static void expectTrait(GameTestHelper helper, String id, DeferredHolder<WeaponTrait, WeaponTrait> trait, boolean want) {
        helper.assertTrue(CompatTraits.has(ours(helper, id), trait) == want, id + (want ? " lacks " : " has ") + trait.getId());
    }

    private static boolean inTag(String item, String tag) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        return it != Items.AIR && it.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag)));
    }

    /** Which module state this run is in, logged so the two GameTest setups can be told apart in the log. */
    @GameTest(template = "arena")
    public static void iceAndFireModuleState(GameTestHelper helper) {
        CompatConfig.Module m = CompatConfig.module("iceandfire");
        helper.assertTrue(m != null, "iceandfire module missing from the table");
        boolean iaf = ModList.get().isLoaded("iceandfire"), sf = ModList.get().isLoaded("spartanfire");
        int ourCount = 0;
        for (var w : CompatItems.WEAPONS)
            for (String mat : OUR_MATS) if (mat.equals(CompatItems.MATERIAL_OF.get(w.getId().getPath()))) ourCount++;
        org.slf4j.LoggerFactory.getLogger("spartan_compat_gametest").info(
                "iceAndFireModuleState: iceandfire={} spartanfire={} thaumaturge={} standingAside={} active={} ourIafWeapons={}",
                iaf, sf, ModList.get().isLoaded("thaumaturge"), m.standingAside(), m.active(), ourCount);
        helper.assertTrue(m.standingAside() == sf, "standingAside " + m.standingAside() + " with spartanfire loaded " + sf);
        if (sf) helper.assertTrue(ourCount == 0, ourCount + " Ice and Fire weapons registered while spartanfire is loaded");
        if (iaf && !sf) helper.assertTrue(ourCount == 7 * 24, ourCount + " Ice and Fire weapons registered, expected 168");
        helper.succeed();
    }

    /** spartanfire loaded: none of our ids exist, its weapons sit in the Spartan type tags and our material tags, with aspects. */
    @GameTest(template = "arena")
    public static void standAsideForSpartanFire(GameTestHelper helper) {
        if (!ModList.get().isLoaded("spartanfire")) {
            helper.succeed();
            return;
        }
        List<String> problems = new ArrayList<>();
        for (String mat : OUR_MATS)
            for (String type : new String[]{"longsword", "dagger", "longbow", "heavy_crossbow", "javelin"})
                if (BuiltInRegistries.ITEM.containsKey(SpartanCompat.id(mat + "_" + type))) problems.add("registered " + mat + "_" + type);
        String[][] typed = {
                {"spartanfire:fire_dragonsteel_longsword", "spartan_weaponry_unofficial:longsword", "spartan_compat:fire_dragonsteel_weapons"},
                {"spartanfire:dragon_bone_katana", "spartan_weaponry_unofficial:katana", "spartan_compat:dragonbone_weapons"},
                {"spartanfire:lightning_dragon_bone_longbow", "spartan_weaponry_unofficial:longbow", "spartan_compat:shocked_dragonbone_weapons"},
                {"spartanfire:iced_dragon_bone_heavy_crossbow", "spartan_weaponry_unofficial:heavy_crossbow", "spartan_compat:iced_dragonbone_weapons"},
                {"spartanfire:desert_myrmex_chitin_dagger", "spartan_weaponry_unofficial:dagger", null}};
        for (String[] t : typed) {
            if (BuiltInRegistries.ITEM.get(ResourceLocation.parse(t[0])) == Items.AIR) { problems.add(t[0] + " missing"); continue; }
            if (!inTag(t[0], t[1])) problems.add(t[0] + " not in #" + t[1]);
            if (t[2] != null && !inTag(t[0], t[2])) problems.add(t[0] + " not in #" + t[2]);
        }
        if (ModList.get().isLoaded("thaumaturge")) {
            var type = RegistryManager.getDataMap(Registries.ITEM, ResourceLocation.parse("thaumaturge:base_aspects"));
            if (type == null) problems.add("thaumaturge:base_aspects data map not registered");
            else {
                int with = 0, total = 0;
                for (var e : BuiltInRegistries.ITEM.entrySet()) {
                    if (!e.getKey().location().getNamespace().equals("spartanfire")) continue;
                    String path = e.getKey().location().getPath();
                    if (path.startsWith("witherbone_")) continue;
                    total++;
                    if (BuiltInRegistries.ITEM.getData(type, e.getKey()) != null) with++;
                    else if (problems.size() < 20) problems.add("no aspects on spartanfire:" + path);
                }
                org.slf4j.LoggerFactory.getLogger("spartan_compat_gametest").info("standAsideForSpartanFire: aspects on {}/{} spartanfire weapons", with, total);
                if (total != 264) problems.add(total + " spartanfire weapons, expected 264");
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void iceAndFireTraits(GameTestHelper helper) {
        if (!active()) {
            helper.succeed();
            return;
        }
        expectTrait(helper, "fire_dragonsteel_longsword", CompatTraits.IGNITE, true);
        expectTrait(helper, "ice_dragonsteel_spear", CompatTraits.DRAGONSTEEL_FROST, true);
        expectTrait(helper, "lightning_dragonsteel_katana", CompatTraits.CHAIN_LIGHTNING, true);
        expectTrait(helper, "flamed_dragonbone_saber", CompatTraits.ICE_DRAGON_BANE, true);
        expectTrait(helper, "flamed_dragonbone_saber", CompatTraits.DRAGONBLOOD_FLAME, true);
        expectTrait(helper, "iced_dragonbone_longbow", CompatTraits.DRAGONBLOOD_FROST, true);
        expectTrait(helper, "shocked_dragonbone_dagger", CompatTraits.THUNDERSTRIKE, true);
        expectTrait(helper, "dragonbone_greatsword", CompatTraits.IGNITE, false);
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void dragonFrostAndFlame(GameTestHelper helper) {
        if (!active()) {
            helper.succeed();
            return;
        }
        var mat = CompatItems.MATERIALS.get("iced_dragonbone");
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, A), target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, B);
        SourceTraitTests.melee(CompatTraits.DRAGONBLOOD_FROST).onHitEntity(mat, ours(helper, "iced_dragonbone_longsword"), target, attacker, null);
        MobEffectInstance slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(slow != null && slow.getAmplifier() == 2 && slow.getDuration() == 100, "Dragon Frost gave " + slow);
        helper.assertTrue(target.hasEffect(MobEffects.DIG_SLOWDOWN), "Dragon Frost gave no Mining Fatigue");
        if (ModList.get().isLoaded("iceandfire"))
            helper.assertTrue(BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("iceandfire:frozen")).map(target::hasEffect).orElse(true),
                    "Dragon Frost did not apply Ice and Fire's Frozen effect");
        Zombie burn = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, C);
        SourceTraitTests.melee(CompatTraits.DRAGONBLOOD_FLAME).onHitEntity(CompatItems.MATERIALS.get("flamed_dragonbone"),
                ours(helper, "flamed_dragonbone_longsword"), burn, attacker, null);
        helper.assertTrue(burn.getRemainingFireTicks() >= 99, "Dragon Fire set " + burn.getRemainingFireTicks() + " fire ticks, not 100");
        helper.succeed();
    }

    /** Thunderstrike drops a bolt tagged with the wielder; chain lightning arcs to the other mobs in range. */
    @GameTest(template = "arena")
    public static void lightningTraits(GameTestHelper helper) {
        if (!active()) {
            helper.succeed();
            return;
        }
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, A), target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, B);
        SourceTraitTests.melee(CompatTraits.THUNDERSTRIKE).onHitEntity(CompatItems.MATERIALS.get("shocked_dragonbone"),
                ours(helper, "shocked_dragonbone_longsword"), target, attacker, null);
        var bolts = helper.getLevel().getEntitiesOfClass(LightningBolt.class, target.getBoundingBox().inflate(3),
                b -> b.getTags().contains(CompatTraits.BOLT_TAG) && b.getTags().contains(attacker.getStringUUID()));
        helper.assertTrue(bolts.size() == 1, bolts.size() + " Thunderstrike bolts, expected 1");
        bolts.forEach(b -> b.discard());

        Zombie hitter = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, A), first = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, B);
        Zombie near1 = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, C), near2 = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, D);
        for (LivingEntity z : new LivingEntity[]{near1, near2}) z.setHealth(z.getMaxHealth());
        float h1 = near1.getHealth(), h2 = near2.getHealth();
        SourceTraitTests.melee(CompatTraits.CHAIN_LIGHTNING).onHitEntity(CompatItems.MATERIALS.get("lightning_dragonsteel"),
                ours(helper, "lightning_dragonsteel_longsword"), first, hitter, null);
        helper.assertTrue(near1.getHealth() < h1 && near2.getHealth() < h2,
                "chain lightning missed: " + h1 + "->" + near1.getHealth() + ", " + h2 + "->" + near2.getHealth());
        helper.succeed();
    }

    /** Dragon Bane hits harder only on mobs in the spartan_compat dragon tags, which pick up Ice and Fire's dragons. */
    @GameTest(template = "arena")
    public static void dragonBane(GameTestHelper helper) {
        if (!active()) {
            helper.succeed();
            return;
        }
        var mat = CompatItems.MATERIALS.get("flamed_dragonbone");
        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, A), zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, B);
        DamageSource src = helper.getLevel().damageSources().mobAttack(attacker);
        float plain = SourceTraitTests.melee(CompatTraits.ICE_DRAGON_BANE).modifyDamageDealt(mat, 5f, src, attacker, zombie);
        helper.assertTrue(plain == 5f, "Ice Dragon Bane changed a zombie hit to " + plain);
        if (ModList.get().isLoaded("iceandfire")) {
            for (String[] t : new String[][]{{"iceandfire:ice_dragon", "ice_dragons"}, {"iceandfire:fire_dragon", "fire_dragons"}}) {
                var key = ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(t[0]));
                var type = BuiltInRegistries.ENTITY_TYPE.getOptional(key.location());
                helper.assertTrue(type.isPresent(), t[0] + " missing");
                helper.assertTrue(type.get().is(TagKey.create(Registries.ENTITY_TYPE, SpartanCompat.id(t[1]))), t[0] + " not in #spartan_compat:" + t[1]);
                if (type.get().create(helper.getLevel()) instanceof LivingEntity dragon) {
                    float hit = SourceTraitTests.melee(CompatTraits.DRAGON_BANE).modifyDamageDealt(mat, 5f, src, attacker, dragon);
                    helper.assertTrue(hit == 9f, "Dragon Bane on " + t[0] + " gave " + hit + ", not 9");
                    dragon.discard();
                }
            }
            var ice = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("iceandfire:ice_dragon")).create(helper.getLevel());
            if (ice instanceof LivingEntity dragon) {
                float hit = SourceTraitTests.melee(CompatTraits.ICE_DRAGON_BANE).modifyDamageDealt(mat, 5f, src, attacker, dragon);
                helper.assertTrue(hit == 13f, "Ice Dragon Bane on an ice dragon gave " + hit + ", not 13");
                dragon.discard();
            }
        }
        helper.succeed();
    }
}
