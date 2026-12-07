package dev.oculifelis.spartancompat.compat;

import dev.oculifelis.spartancompat.SpartanCompat;
import net.jaams.shinerite.configuration.common.EnchantmentsConfig;
import net.jaams.shinerite.configuration.common.InteractionsConfig;
import net.jaams.shinerite.handler.mechanic.ShineriteAttackHandler;
import net.jaams.shinerite.init.ModEnchantments;
import net.jaams.shinerite.util.ModUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.xiyu.spartanweaponryunofficial.entity.projectile.ThrowingWeaponEntity;

/** Jaam's projectile handler consumes a serialized WeaponItem. Spartan stores its returning weapon separately. */
public final class ShineriteCompat {
    private static final String SHOT_COLOR = "spartan_compat:shinerite_shot_color";
    private static final String WEAPON = "WeaponItem";
    private static final TagKey<Item> WEAPONS = TagKey.create(Registries.ITEM, SpartanCompat.id("shinerite_weapons"));

    private ShineriteCompat() {}

    public static void chargeShot(AbstractArrow arrow) {
        if (arrow.level().isClientSide() || !(arrow.getOwner() instanceof LivingEntity shooter)) return;
        // The callback is invoked by the firing weapon. Respect the active hand when both hands hold bows.
        var bow = shooter.getUseItem();
        if (bow.isEmpty()) bow = shooter.getItemInHand(shooter.getUsedItemHand());
        if (!(bow.getItem() instanceof ProjectileWeaponItem) || !bow.is(WEAPONS)) return;
        arrow.getPersistentData().putInt(SHOT_COLOR, ModUtils.getCurrentColor(bow));
        arrow.getPersistentData().put(WEAPON, bow.save(arrow.registryAccess()));
        if (!InteractionsConfig.PROJECTILE_IMPACT_IMBUING.get() || !ModUtils.isImbued(bow)) return;
        CompoundTag tag = ModUtils.getOrCreateTag(bow);
        if (tag == null) return;
        int uses = tag.getInt("ImbuedUses");
        int maxUses = tag.getInt("MaxImbuedUses");
        if (uses <= 0 || uses > maxUses) return;
        if (shooter instanceof Player player && player.isCreative()) return;
        if (!InteractionsConfig.PROJECTILE_IMPACT_IMBUING_CONSUME_ON_ENTITY_HIT.get()) return;
        int remaining = uses - InteractionsConfig.PROJECTILE_IMPACT_IMBUING_USES_PER_HIT.get();
        if (remaining <= 0) {
            ModUtils.removeImbuement(bow);
            ModUtils.removeColor(bow);
        } else {
            tag.putInt("ImbuedUses", remaining);
            ModUtils.updateImbuedUseColor(bow, tag, remaining, maxUses);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrowingWeaponEntity thrown) || thrown.level().isClientSide()) return;
        ItemStack weapon = thrown.getWeaponItem();
        if (!weapon.is(WEAPONS)) return;
        thrown.getPersistentData().putInt(SHOT_COLOR, ModUtils.getCurrentColor(weapon));
        thrown.getPersistentData().put(WEAPON, weapon.save(thrown.registryAccess()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void afterImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrowingWeaponEntity thrown) || thrown.level().isClientSide()) return;
        if (!thrown.getWeaponItem().is(WEAPONS) || !thrown.getPersistentData().contains(WEAPON, Tag.TAG_COMPOUND)) return;
        CompoundTag saved = thrown.getPersistentData().getCompound(WEAPON);
        ItemStack updated = ItemStack.parseOptional(thrown.registryAccess(), saved);
        if (updated.is(thrown.getWeaponItem().getItem())) thrown.setWeapon(updated);
        thrown.getPersistentData().remove(WEAPON);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onProjectileDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)
                || !(arrow.getOwner() instanceof LivingEntity owner) || arrow.level().isClientSide()) return;
        if (!arrow.getPersistentData().contains(SHOT_COLOR)) return;
        ItemStack weapon;
        if (arrow instanceof ThrowingWeaponEntity thrown) {
            weapon = thrown.getWeaponItem();
        } else {
            var saved = arrow.getPersistentData().getCompound(WEAPON);
            weapon = ItemStack.parseOptional(arrow.registryAccess(), saved);
        }
        if (!weapon.is(WEAPONS)) return;
        var target = event.getEntity();
        int color = arrow.getPersistentData().getInt(SHOT_COLOR);
        int lightbringer = EnchantmentsConfig.LIGHTBRINGER.get() ? ModEnchantments.level(weapon, ModEnchantments.LIGHTBRINGER) : 0;
        if (lightbringer > 0) {
            ShineriteAttackHandler.applyGlowEffect(target, target.level(), color == -1 ? 0xffffff : color, lightbringer);
        } else if (color != -1 && target.hasEffect(MobEffects.GLOWING)) {
            ShineriteAttackHandler.updateGlowColor(target, target.level(), color);
        }
        if (target.hasEffect(MobEffects.GLOWING)) ShineriteAttackHandler.applyLightsteal(weapon, target, owner, target.level());
    }
}
