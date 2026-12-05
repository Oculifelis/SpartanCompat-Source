package dev.oculifelis.spartancompat.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only hooks, loaded only on the physical client. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (c, parent) -> new MetalSourceScreen(parent));
    }
}
