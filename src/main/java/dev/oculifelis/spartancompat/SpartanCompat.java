package dev.oculifelis.spartancompat;

import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.content.CompatEvents;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.effect.CompatEffects;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xiyu.spartanweaponryunofficial.api.SpartanWeaponryAPI;

@Mod(SpartanCompat.MOD_ID)
public final class SpartanCompat {
    public static final String MOD_ID = "spartan_compat";
    public static final Logger LOG = LoggerFactory.getLogger("Spartan Compat");

    public SpartanCompat(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        SpartanWeaponryAPI.assertAPIVersion(MOD_ID, 15);
        CompatConfig.load();
        TraitConfig.load();
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, dev.oculifelis.spartancompat.config.MetalSourceConfig.SPEC, MOD_ID + "/metal_sources.toml");
        modBus.addListener((net.neoforged.fml.event.config.ModConfigEvent.Reloading e) -> {
            if (e.getConfig().getSpec() != dev.oculifelis.spartancompat.config.MetalSourceConfig.SPEC) return;
            var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) server.execute(dev.oculifelis.spartancompat.content.MetalSources::apply);
        });
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) dev.oculifelis.spartancompat.client.ClientSetup.init(container);
        CompatEffects.EFFECTS.register(modBus);
        dev.oculifelis.spartancompat.content.ExtraDropsModifier.SERIALIZERS.register(modBus);
        dev.oculifelis.spartancompat.trait.SourceTraits.init();
        CompatTraits.TRAITS.register(modBus);
        dev.oculifelis.spartancompat.compat.DarkSteelEnergy.COMPONENTS.register(modBus);
        dev.oculifelis.spartancompat.content.ShineriteRecipe.SERIALIZERS.register(modBus);
        CompatItems.register(modBus);
        modBus.addListener(CompatEvents::modifyComponents);
        modBus.addListener(CompatItems::addToCreativeTab);
        NeoForge.EVENT_BUS.register(CompatEvents.class);
        NeoForge.EVENT_BUS.register(dev.oculifelis.spartancompat.content.MetalSources.class);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.AddReloadListenerEvent e) -> e.addListener(new TraitConfig.Reloader()));
        NeoForge.EVENT_BUS.register(dev.oculifelis.spartancompat.compat.SourceEvents.class);
        modBus.addListener(dev.oculifelis.spartancompat.compat.SourceEvents::registerPayloads);
        modBus.addListener(dev.oculifelis.spartancompat.compat.DarkSteelEnergy::registerCapabilities);
        // Botania and Psi classes are only touched when those mods are present.
        if (ModList.get().isLoaded("botania")) modBus.addListener(dev.oculifelis.spartancompat.compat.BotaniaCompat::modifyComponents);
        if (ModList.get().isLoaded("botania") && dev.oculifelis.spartancompat.compat.BotaniaCompat.LEGACY_REPAIR)
            NeoForge.EVENT_BUS.addListener(dev.oculifelis.spartancompat.compat.BotaniaCompat::legacyRepairTick);
        if (ModList.get().isLoaded("jaams_shinerite")) NeoForge.EVENT_BUS.register(dev.oculifelis.spartancompat.compat.ShineriteCompat.class);
        if (ModList.get().isLoaded("psi")) modBus.addListener(dev.oculifelis.spartancompat.compat.PsiCompat::registerCapabilities);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
