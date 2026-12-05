package dev.oculifelis.spartancompat.client;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/** Client-only hooks, loaded only on the physical client. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new MetalSourceScreen(parent)));
    }
}
