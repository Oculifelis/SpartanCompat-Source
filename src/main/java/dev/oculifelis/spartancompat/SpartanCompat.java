package dev.oculifelis.spartancompat;

import dev.oculifelis.spartancompat.compat.DarkSteelEnergy;
import dev.oculifelis.spartancompat.compat.SourceEvents;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.content.CompatEvents;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xiyu.spartanweaponryunofficial.api.SpartanWeaponryAPI;

@Mod(SpartanCompat.MOD_ID)
public final class SpartanCompat {
    public static final String MOD_ID = "spartan_compat";
    public static final Logger LOG = LoggerFactory.getLogger("Spartan Compat");

    public SpartanCompat(IEventBus modBus) {
        SpartanWeaponryAPI.assertAPIVersion(MOD_ID, 12);
        CompatConfig.load();
        TraitConfig.load();
        SourceTraits.init();
        CompatTraits.TRAITS.register(modBus);
        dev.oculifelis.spartancompat.content.ExtraDropsModifier.SERIALIZERS.register(modBus);
        DarkSteelEnergy.COMPONENTS.register(modBus);
        CompatItems.register(modBus);
        modBus.addListener(CompatEvents::modifyComponents);
        modBus.addListener(CompatItems::addToCreativeTab);
        modBus.addListener(DarkSteelEnergy::registerCapabilities);
        NeoForge.EVENT_BUS.register(CompatEvents.class);
        NeoForge.EVENT_BUS.register(SourceEvents.class);
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent e) -> e.addListener(id("traits"), new TraitConfig.Reloader()));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
