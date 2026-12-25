package dev.oculifelis.spartancompat;

import com.oblivioussp.spartanweaponry.api.SpartanWeaponryAPI;
import dev.oculifelis.spartancompat.compat.DarkSteelEnergy;
import dev.oculifelis.spartancompat.compat.SourceEvents;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.content.CompatEvents;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.effect.CompatEffects;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SpartanCompat.MOD_ID)
public final class SpartanCompat {
    public static final String MOD_ID = "spartan_compat";
    public static final Logger LOG = LoggerFactory.getLogger("Spartan Compat");

    public SpartanCompat() {
        SpartanWeaponryAPI.assertAPIVersion(MOD_ID, 12);
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        CompatConfig.load();
        TraitConfig.load();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON,
                dev.oculifelis.spartancompat.config.MetalSourceConfig.SPEC, MOD_ID + "/metal_sources.toml");
        modBus.addListener((net.minecraftforge.fml.event.config.ModConfigEvent.Reloading e) -> {
            if (e.getConfig().getSpec() != dev.oculifelis.spartancompat.config.MetalSourceConfig.SPEC) return;
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) server.execute(dev.oculifelis.spartancompat.content.MetalSources::apply);
        });
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) dev.oculifelis.spartancompat.client.ClientSetup.init();
        CompatEffects.EFFECTS.register(modBus);
        dev.oculifelis.spartancompat.content.ExtraDropsModifier.SERIALIZERS.register(modBus);
        SourceTraits.init();
        dev.oculifelis.spartancompat.trait.AddonTraits.init();
        CompatTraits.TRAITS.register(modBus);
        CompatItems.register(modBus);
        modBus.addListener(CompatItems::addToCreativeTab);
        modBus.addListener(SourceEvents::commonSetup);
        MinecraftForge.EVENT_BUS.register(CompatEvents.class);
        MinecraftForge.EVENT_BUS.register(dev.oculifelis.spartancompat.content.MetalSources.class);
        MinecraftForge.EVENT_BUS.register(SourceEvents.class);
        MinecraftForge.EVENT_BUS.register(dev.oculifelis.spartancompat.trait.AddonTraits.Events.class);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.AddReloadListenerEvent e) -> e.addListener(new TraitConfig.Reloader()));
        MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.item.ItemStack.class, DarkSteelEnergy::attachCapabilities);
        // Botania and Psi classes are only touched when those mods are present.
        if (ModList.get().isLoaded("botania"))
            MinecraftForge.EVENT_BUS.register(dev.oculifelis.spartancompat.compat.BotaniaCompat.class);
        if (ModList.get().isLoaded("jaams_shinerite")) MinecraftForge.EVENT_BUS.register(dev.oculifelis.spartancompat.compat.ShineriteCompat.class);
        if (ModList.get().isLoaded("psi"))
            MinecraftForge.EVENT_BUS.addGenericListener(net.minecraft.world.item.ItemStack.class,
                    dev.oculifelis.spartancompat.compat.PsiCompat::attachCapabilities);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
