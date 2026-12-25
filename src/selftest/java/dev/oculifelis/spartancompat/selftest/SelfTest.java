package dev.oculifelis.spartancompat.selftest;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Dev-only check (gradlew runServer -Pselftest): weapons, ingots, recipes and traits, then stops the server. */
@EventBusSubscriber(modid = SpartanCompat.MOD_ID)
public final class SelfTest {
    private SelfTest() {}

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("spartan_compat.selftest")) return;
        MinecraftServer server = event.getServer();
        List<String> fails = new ArrayList<>();
        int checks = 0;

        int expected = CompatItems.MATERIALS.size() * CompatItems.TYPES.size();
        checks++;
        if (CompatItems.WEAPONS.size() != expected) fails.add("weapons " + CompatItems.WEAPONS.size() + " != " + expected);
        SpartanCompat.LOG.info("SELFTEST materials={} weapons={}", CompatItems.MATERIALS.keySet(), CompatItems.WEAPONS.size());

        for (CompatConfig.Material m : CompatItems.SETTINGS.values()) {
            checks++;
            if (!BuiltInRegistries.ITEM.containsKey(Identifier.parse(m.ingot()))) fails.add("ingot missing: " + m.ingot());
            for (var type : CompatItems.TYPES) {
                String id = m.name() + "_" + type.getKey();
                checks++;
                var key = ResourceKey.create(Registries.RECIPE, SpartanCompat.id(id));
                if (server.getRecipeManager().byKey(key).isEmpty()) fails.add("recipe missing: " + id);
            }
        }

        checks += expectTrait(fails, "fiery_longsword", CompatTraits.IGNITE, true);
        checks += expectTrait(fails, "fiery_longbow", CompatTraits.IGNITE, true);
        checks += expectTrait(fails, "neptunium_javelin", CompatTraits.NEPTUNES_MIGHT, true);
        checks += expectTrait(fails, "froststeel_heavy_crossbow", CompatTraits.NUMBING, true);
        checks += expectTrait(fails, "void_metal_dagger", CompatTraits.SELF_REPAIR, true);
        checks += expectTrait(fails, "dark_steel_greatsword", SourceTraits.BEHEADING, true);
        checks += expectTrait(fails, "ironwood_katana", CompatTraits.IGNITE, false);
        checks += expectTrait(fails, "fire_dragonsteel_longsword", CompatTraits.IGNITE, true);
        checks += expectTrait(fails, "ice_dragonsteel_spear", CompatTraits.DRAGONSTEEL_FROST, true);
        checks += expectTrait(fails, "lightning_dragonsteel_katana", CompatTraits.CHAIN_LIGHTNING, true);
        checks += expectTrait(fails, "flamed_dragonbone_saber", CompatTraits.ICE_DRAGON_BANE, true);
        checks += expectTrait(fails, "iced_dragonbone_longbow", CompatTraits.DRAGONBLOOD_FROST, true);
        checks += expectTrait(fails, "shocked_dragonbone_dagger", CompatTraits.THUNDERSTRIKE, true);
        checks += expectTrait(fails, "dragonbone_greatsword", CompatTraits.IGNITE, false);
        checks += expectTrait(fails, "endium_longsword", CompatTraits.ENDER_WARPING, true);
        checks += expectTrait(fails, "blaze_katana", CompatTraits.IGNITE, true);
        checks += expectTrait(fails, "ice_halberd", CompatTraits.NUMBING, true);
        checks += expectTrait(fails, "rose_gold_dagger", CompatTraits.ENDER_WARPING, false);
        checks += expectTrait(fails, "onyx_longbow", CompatTraits.FLAME, true);
        checks += expectTrait(fails, "mythril_longbow", CompatTraits.FLAME, false);
        checks += expectTrait(fails, "refined_glowstone_longsword", CompatTraits.GLOW_MARK, true);
        checks += expectTrait(fails, "lapis_dagger", CompatTraits.BOUNTIFUL, true);
        checks += expectTrait(fails, "manasteel_longsword", SourceTraits.MANA_REPAIR, true);
        checks += expectTrait(fails, "elementium_longsword", SourceTraits.PIXIE_AFFINITY, true);
        checks += expectTrait(fails, "terrasteel_longsword", SourceTraits.PIXIE_AFFINITY, false);
        checks += checkBotania(fails);
        checks += checkWarp(fails, server);
        checks += PartnerTest.run(fails, server);
        checks += checkDrops(fails, server);

        if (fails.isEmpty()) {
            SpartanCompat.LOG.info("SELFTEST PASS {} checks", checks);
        } else {
            for (String f : fails) SpartanCompat.LOG.error("SELFTEST fail: {}", f);
            SpartanCompat.LOG.error("SELFTEST FAIL {} of {} checks", fails.size(), checks);
        }
        server.halt(false);
    }

    /** Bountiful copies what a mob drops, never what it carried. */
    private static int checkDrops(List<String> fails, MinecraftServer server) {
        ItemStack weapon = new ItemStack(BuiltInRegistries.ITEM.getValue(SpartanCompat.id("lapis_longsword")));
        if (!CompatTraits.has(weapon, CompatTraits.BOUNTIFUL)) {
            fails.add("drops: no weapon with Bountiful, got " + weapon);
            return 1;
        }
        var level = server.overworld();
        level.getChunk(0, 0);
        var killer = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        fails.addAll(DropCases.run(level, new net.minecraft.world.phys.Vec3(8.5, 100, 8.5), killer, weapon, null));
        return 1;
    }

    /** Ender Warping on a zombie at the middle of chunk 0,0: moves it, honours the cooldown, and leaves a wither alone. */
    private static int checkWarp(List<String> fails, MinecraftServer server) {
        var level = server.overworld();
        level.getChunk(0, 0);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8);
        var reason = net.minecraft.world.entity.EntitySpawnReason.COMMAND;
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level, reason);
        var attacker = net.minecraft.world.entity.EntityType.ZOMBIE.create(level, reason);
        var wither = net.minecraft.world.entity.EntityType.WITHER.create(level, reason);
        if (zombie == null || attacker == null || wither == null) {
            fails.add("warp: could not create test mobs");
            return 1;
        }
        zombie.snapTo(8.5, y, 8.5, 0, 0);
        attacker.snapTo(8.5, y, 4.5, 0, 0);
        wither.snapTo(8.5, y, 12.5, 0, 0);
        level.addFreshEntity(zombie);
        level.addFreshEntity(wither);
        try {
            double ox = zombie.getX(), oz = zombie.getZ();
            boolean moved = false;
            for (int i = 0; i < 8 && !moved; i++) moved = CompatTraits.tryWarp(zombie, attacker, 1.0);
            if (!moved) fails.add("warp: zombie never moved");
            else if (Math.max(Math.abs(zombie.getX() - ox), Math.abs(zombie.getZ() - oz)) < 1.5) fails.add("warp: moved under 1.5 blocks");
            else if (!level.noCollision(zombie)) fails.add("warp: zombie inside a block");
            if (moved && CompatTraits.tryWarp(zombie, attacker, 1.0)) fails.add("warp: cooldown ignored");
            CompatTraits.resetWarpCooldown(attacker);
            for (int i = 0; i < 8; i++) if (CompatTraits.tryWarp(wither, null, 1.0)) fails.add("warp: the wither warped");
        } finally {
            zombie.discard();
            wither.discard();
            attacker.discard();
        }
        return 4;
    }

    /** Botania Revived mends what is in botania:mana_repairable; Pixie Affinity adds to its pixie spawn chance. */
    private static int checkBotania(List<String> fails) {
        if (!CompatItems.MATERIALS.containsKey("manasteel")) return 0;
        var tag = net.minecraft.tags.ItemTags.create(Identifier.parse("botania:mana_repairable"));
        for (String m : List.of("manasteel", "elementium", "terrasteel")) {
            var item = BuiltInRegistries.ITEM.getOptional(SpartanCompat.id(m + "_longsword"));
            if (item.isEmpty() || !new ItemStack(item.get()).is(tag)) fails.add(m + "_longsword not in botania:mana_repairable");
        }
        var pixie = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("botania:pixie_spawn_chance"));
        if (pixie.isEmpty()) {
            fails.add("no attribute botania:pixie_spawn_chance");
            return 4;
        }
        var sword = new ItemStack(BuiltInRegistries.ITEM.getValue(SpartanCompat.id("elementium_longsword")));
        double[] sum = {0};
        sword.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND, (attr, mod) -> {
            if (attr.equals(pixie.get())) sum[0] += mod.amount();
        });
        if (Math.abs(sum[0] - 0.05) > 1e-6) fails.add("elementium pixie chance " + sum[0] + ", want 0.05");
        return 4;
    }

    private static int expectTrait(List<String> fails, String item, net.neoforged.neoforge.registries.DeferredHolder<
            org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait, org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait> trait, boolean want) {
        var found = BuiltInRegistries.ITEM.getOptional(SpartanCompat.id(item));
        if (found.isEmpty()) {
            if (CompatItems.MATERIAL_OF.containsKey(item)) fails.add("item missing: " + item);
            return 1;
        }
        boolean has = CompatTraits.has(new ItemStack(found.get()), trait);
        if (has != want) fails.add(item + " has " + trait.getId() + " = " + has + ", want " + want);
        return 1;
    }
}
