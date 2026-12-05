package dev.oculifelis.spartancompat.compat;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import vazkii.botania.api.mana.ManaItemHandler;
import vazkii.botania.common.entity.ManaBurstEntity;
import vazkii.botania.common.handler.BotaniaSounds;
import vazkii.botania.common.item.BotaniaItems;
import vazkii.botania.common.item.equipment.tool.terrasteel.TerraBladeItem;

/**
 * Botania behaviour for manasteel, elementium and terrasteel weapons. Only loaded when Botania is present.
 * Mana repair works like Botania's own tools: each tick a damaged weapon in the inventory mends one point from the
 * holder's mana (same costs as Botania's tools).
 */
public final class BotaniaCompat {
    private BotaniaCompat() {}

    /** Mana per point of durability, as Botania's tools charge; 0 for other materials. */
    public static int manaPerDamage(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals(SpartanCompat.MOD_ID)) return 0;
        String mat = CompatItems.MATERIAL_OF.get(id.getPath());
        return switch (mat == null ? "" : mat) {
            case "manasteel", "elementium" -> 60;
            case "terrasteel" -> 100;
            default -> 0;
        };
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
        Player player = event.player;
        for (ItemStack stack : player.getInventory().items) repair(stack, player);
        for (ItemStack stack : player.getInventory().offhand) repair(stack, player);
    }

    private static void repair(ItemStack stack, Player player) {
        if (!stack.isDamaged()) return;
        int cost = manaPerDamage(stack);
        if (cost > 0 && ManaItemHandler.instance().requestManaExactForTool(stack, player, cost * 2, true))
            stack.setDamageValue(stack.getDamageValue() - 1);
    }

    /** The Terra Blade's beam: at full swing strength, fire a burst with the Terra Blade's own lens behaviour. */
    public static boolean trySpawnBeam(Player player, float strength) {
        if (player.level().isClientSide() || strength < 1.0F || !SourceTraits.flag("terra_beam_enabled")) return false;
        ItemStack stack = player.getMainHandItem();
        if (!CompatTraits.has(stack, SourceTraits.TERRA_BEAM)) return false;
        ManaBurstEntity burst = TerraBladeItem.getBurst(player, new ItemStack(BotaniaItems.terraSword));
        player.level().addFreshEntity(burst);
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), BotaniaSounds.terraBlade, SoundSource.PLAYERS, 1, 1);
        return true;
    }
}
