package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.compat.BotaniaCompat;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import vazkii.botania.common.entity.ManaBurstEntity;

/** Botania-only calls for SourceTraitTests; loaded only when Botania is present. */
final class BotaniaChecks {
    private BotaniaChecks() {}

    static boolean beam(Player player, float strength) {
        return BotaniaCompat.trySpawnBeam(player, strength);
    }

    static int manaPerDamage(ItemStack stack) {
        return BotaniaCompat.manaPerDamage(stack);
    }

    static int burstsNear(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ManaBurstEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(16)).size();
    }
}
