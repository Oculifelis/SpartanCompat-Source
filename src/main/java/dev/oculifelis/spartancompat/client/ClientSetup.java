package dev.oculifelis.spartancompat.client;

import com.oblivioussp.spartanweaponry.client.OilCoatingColours;
import dev.oculifelis.spartancompat.content.CompatItems;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModLoadingContext;

/** Client-only hooks, loaded only on the physical client. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientSetup::refreshShineriteColors);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new MetalSourceScreen(parent)));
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
        CompoundTag tag = stack.getTag();
        if (tag == null) return -1;
        if (!tag.contains("color", Tag.TAG_INT)) tag = tag.getCompound("display");
        return tag.contains("color", Tag.TAG_INT) ? 0xff000000 | tag.getInt("color") : -1;
    }
}
