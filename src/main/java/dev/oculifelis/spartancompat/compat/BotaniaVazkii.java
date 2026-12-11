package dev.oculifelis.spartancompat.compat;

import dev.oculifelis.spartancompat.content.CompatItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import vazkii.botania.api.mana.ManaItemHandler;
import vazkii.botania.common.item.BotaniaItems;
import vazkii.botania.common.item.equipment.tool.terrasteel.TerraBladeItem;

/**
 * Calls into Vazkii's Botania. Only reached when {@link BotaniaCompat#VAZKII} is true.
 * Only the stable API (ManaItemHandler) and members present in both 455 and 457+ are used here.
 */
final class BotaniaVazkii {
    private BotaniaVazkii() {}

    /** Older Botania: mend one point per tick from the holder's mana, like ManasteelSwordItem.inventoryTick there. */
    static void legacyRepairTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || stack.getDamageValue() <= 0) continue;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!id.getNamespace().equals("spartan_compat")) continue;
            int cost = BotaniaCompat.manaPerDamage(CompatItems.MATERIAL_OF.get(id.getPath()));
            if (cost <= 0) continue;
            if (ManaItemHandler.instance().requestManaExactForTool(stack, player, cost * 2, true))
                stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    static Entity terraBurst(Player player) {
        return TerraBladeItem.getBurst(player, new ItemStack(BotaniaItems.TERRA_BLADE));
    }
}
