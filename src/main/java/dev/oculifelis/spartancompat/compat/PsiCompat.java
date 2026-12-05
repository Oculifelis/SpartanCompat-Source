package dev.oculifelis.spartancompat.compat;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.content.CompatItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.registries.ForgeRegistries;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.tool.IPsimetalTool;
import vazkii.psi.common.item.tool.ToolSocketable;

/**
 * Psimetal weapons behave like Psi's own psimetal tools: three bullet sockets (CAD Assembler and the socket radial
 * menu work on them), the selected spell is cast on every melee hit, and they regenerate while not held.
 * Only loaded when Psi is present.
 */
public final class PsiCompat {
    public static final int SOCKETS = 3;
    private static final ResourceLocation CAP_ID = SpartanCompat.id("psi_sockets");

    private PsiCompat() {}

    public static boolean isPsimetal(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(SpartanCompat.MOD_ID)
                && "psimetal".equals(CompatItems.MATERIAL_OF.get(id.getPath()));
    }

    /** Psi's ToolSocketable provides the socket, Psi bar and spell acceptor capabilities, as on psimetal tools. */
    public static void attachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (isPsimetal(stack)) event.addCapability(CAP_ID, new ToolSocketable(stack, SOCKETS));
    }

    /** The psimetal sword's hurtEnemy: cast the selected bullet through the player's CAD, with the target set. */
    public static void castOnHit(ItemStack stack, LivingEntity target, Player player) {
        if (player.level().isClientSide() || !enabled(stack)) return;
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (cad.isEmpty() || !ISocketable.isSocketable(stack)) return;
        ItemStack bullet = ISocketable.socketable(stack).getSelectedBullet();
        if (bullet.isEmpty()) return;
        ItemCAD.cast(player.level(), player, PlayerDataHandler.get(player), bullet, cad, 5, 10, 0.05F, ctx -> {
            ctx.attackedEntity = target;
            ctx.tool = stack;
        });
    }

    /** Like psimetal tools: casting stops one point before breaking. */
    public static boolean enabled(ItemStack stack) {
        return stack.getDamageValue() < stack.getMaxDamage() - 1;
    }

    public static void regen(ItemStack stack, Entity holder) {
        IPsimetalTool.regen(stack, holder);
    }
}
