package dev.oculifelis.spartancompat.client;

import dev.oculifelis.spartancompat.content.CompatItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.xiyu.spartanweaponryunofficial.client.OilCoatingColours;

/** Client-only hooks, loaded only on the physical client. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init(ModContainer container) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientSetup::refreshShineriteColors);
        container.registerExtensionPoint(IConfigScreenFactory.class, (c, parent) -> new MetalSourceScreen(parent));
    }

    // Spartan replaces item colors when tags reload. Install our combined handler afterwards.
    private static void refreshShineriteColors(TagsUpdatedEvent event) {
        var minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            var colors = minecraft.getItemColors();
            for (var weapon : CompatItems.weapons()) {
                if ("shinerite".equals(CompatItems.MATERIAL_OF.get(weapon.getId().getPath()))) {
                    colors.register(ClientSetup::shineriteColor, weapon.get());
                }
            }
        });
    }

    private static int shineriteColor(ItemStack stack, int layer) {
        if (layer != 0) return OilCoatingColours.OIL_COATED_WEAPON.getColor(stack, layer);
        var data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? null : data.getUnsafe();
        if (tag == null) return -1;
        if (!tag.contains("color", Tag.TAG_INT)) tag = tag.getCompound("display");
        return tag.contains("color", Tag.TAG_INT) ? 0xff000000 | tag.getInt("color") : -1;
    }
}
