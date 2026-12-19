package dev.oculifelis.spartancompat.content;

import com.oblivioussp.spartanweaponry.util.WeaponType;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.effect.CompatEffects;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class CompatEvents {
    private CompatEvents() {}

    /** Unbreakable materials carry the vanilla Unbreakable flag on every weapon stack. */
    public static void applyMaterialFlags(ItemStack stack) {
        if (stack.isEmpty()) return;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals(SpartanCompat.MOD_ID)) return;
        CompatConfig.Material m = CompatItems.SETTINGS.get(CompatItems.MATERIAL_OF.get(id.getPath()));
        if (m != null && m.unbreakable() && !(stack.hasTag() && stack.getTag().getBoolean("Unbreakable")))
            stack.getOrCreateTag().putBoolean("Unbreakable", true);
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        TwilightEnchantments.initialize(event.getCrafting());
        applyMaterialFlags(event.getCrafting());
    }

    /** A stunned mob cannot attack. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(CompatEffects.STUN.get()))
            event.setCanceled(true);
    }

    /** Spartan's ranged API has spawn callbacks only, so arrow hits run the firing material's melee callbacks here. */
    @SubscribeEvent
    public static void onRangedHit(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)
                || !(arrow.getOwner() instanceof LivingEntity attacker)) return;
        String name = arrow.getPersistentData().getString(CompatTraits.RANGED_MATERIAL);
        var material = CompatItems.MATERIALS.get(name);
        if (material == null) return;
        float damage = event.getAmount();
        for (var trait : material.getBonusTraits(WeaponType.RANGED)) {
            if (!(trait instanceof dev.oculifelis.spartancompat.trait.CompatTrait)) continue;
            var callback = trait.getMeleeCallback().orElse(null);
            if (callback == null) continue;
            damage = callback.modifyDamageDealt(material, damage, event.getSource(), attacker, event.getEntity());
            callback.onHitEntity(material, ItemStack.EMPTY, event.getEntity(), attacker, arrow);
        }
        event.setAmount(damage);
    }

    /** Thunderstrike bolts spare the wielder, whose UUID rides on the bolt as a tag. */
    @SubscribeEvent
    public static void onLightning(net.minecraftforge.event.entity.EntityStruckByLightningEvent event) {
        var tags = event.getLightning().getTags();
        if (tags.contains(CompatTraits.BOLT_TAG) && tags.contains(event.getEntity().getStringUUID())) event.setCanceled(true);
    }

    /** Bountiful: each drop has a chance to come twice. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity killer)) return;
        if (!CompatTraits.has(killer.getMainHandItem(), CompatTraits.BOUNTIFUL)) return;
        float chance = CompatTraits.BOUNTIFUL.get().getMagnitude();
        List<ItemEntity> extra = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            if (killer.getRandom().nextFloat() < chance) {
                extra.add(new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
            }
        }
        event.getDrops().addAll(extra);
    }

    /** Stunned mobs stand still. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living.hasEffect(CompatEffects.STUN.get())) {
            living.setDeltaMovement(0, Math.min(0, living.getDeltaMovement().y), 0);
            if (living instanceof net.minecraft.world.entity.Mob mob) mob.getNavigation().stop();
        }
    }

    /** Marked arrows loaded from disk rejoin the Neptune's Strike set. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof AbstractArrow arrow
                && arrow.getPersistentData().getBoolean(CompatTraits.NEPTUNE_TAG)) CompatTraits.NEPTUNE_ARROWS.add(arrow);
    }

    /** Neptune's Strike: undo water drag on marked projectiles (vanilla slows arrows to 0.6 per tick in water). */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide()) return;
        for (Iterator<AbstractArrow> it = CompatTraits.NEPTUNE_ARROWS.iterator(); it.hasNext(); ) {
            AbstractArrow arrow = it.next();
            if (arrow.isRemoved()) {
                it.remove();
                continue;
            }
            if (arrow.level() == event.level) applyNeptuneDrag(arrow);
        }
    }

    public static void applyNeptuneDrag(AbstractArrow arrow) {
        if (!arrow.isInWater() || !arrow.getPersistentData().getBoolean(CompatTraits.NEPTUNE_TAG)) return;
        if (arrow.onGround() || arrow.getDeltaMovement().lengthSqr() < 1.0E-4) return;
        Vec3 v = arrow.getDeltaMovement();
        arrow.setDeltaMovement(v.scale(0.99 / 0.6));
    }

    /** Self-Repair: every few seconds, each carried weapon with the trait mends one point. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide()) return;
        if (player.tickCount % 20 == 0) {
            for (ItemStack stack : player.getInventory().items) applyMaterialFlags(stack);
            applyMaterialFlags(player.getOffhandItem());
        }
        if (!CompatTraits.SELF_REPAIR.isPresent()) return;
        int every = Math.max(1, (int) CompatTraits.SELF_REPAIR.get().getMagnitude());
        if ((player.level().getGameTime() + player.getId()) % every != 0) return;
        for (ItemStack stack : player.getInventory().items) mend(stack);
        mend(player.getOffhandItem());
    }

    private static void mend(ItemStack stack) {
        if (stack.isDamaged() && CompatTraits.has(stack, CompatTraits.SELF_REPAIR)) stack.setDamageValue(stack.getDamageValue() - 1);
    }
}
