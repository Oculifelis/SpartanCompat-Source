package dev.oculifelis.spartancompat.gametest;

import net.minecraft.world.item.ItemStack;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ISocketable;

/** Psi-only calls for SourceTraitTests; loaded only when Psi is present. */
final class PsiChecks {
    private PsiChecks() {}

    /** Null when the psimetal weapon exposes three bullet sockets and the Psi bar, else the problem. */
    static String sockets(ItemStack stack) {
        ISocketable s = stack.getCapability(PsiAPI.SOCKETABLE_CAPABILITY).resolve().orElse(null);
        if (s == null) return "psimetal has no socketable capability";
        if (!ISocketable.isSocketable(stack)) return "Psi does not see psimetal as socketable";
        if (!s.isSocketSlotAvailable(2) || s.isSocketSlotAvailable(3)) return "psimetal does not have exactly 3 sockets";
        if (!stack.getCapability(PsiAPI.PSI_BAR_DISPLAY_CAPABILITY).isPresent()) return "psimetal has no Psi bar";
        return null;
    }
}
