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

        if (fails.isEmpty()) {
            SpartanCompat.LOG.info("SELFTEST PASS {} checks", checks);
        } else {
            for (String f : fails) SpartanCompat.LOG.error("SELFTEST fail: {}", f);
            SpartanCompat.LOG.error("SELFTEST FAIL {} of {} checks", fails.size(), checks);
        }
        server.halt(false);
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
