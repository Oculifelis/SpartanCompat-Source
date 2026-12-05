package dev.oculifelis.spartancompat.content;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.MetalSourceConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import com.oblivioussp.spartanweaponry.entity.projectile.ThrowingWeaponEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import com.oblivioussp.spartanweaponry.api.IReloadable;
import com.oblivioussp.spartanweaponry.api.IWeaponTraitContainer;
import com.oblivioussp.spartanweaponry.api.ReloadableHandler;
import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import com.oblivioussp.spartanweaponry.api.WeaponTraits;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;

/**
 * Applies the metal versions picked in {@link MetalSourceConfig}. Silver following Caverns and Chasms loses the
 * Spartan undead bonus and gets the Caverns and Chasms magic damage attribute instead (same values as C&C's own
 * silver: 4 on swords and axes, 2 on everything else, main hand). C&C itself then deals the magic damage, the
 * triple damage against withers, and the hit sound and particles.
 *
 * Spartan Weaponry rebuilds material traits from tags at HIGH priority on TagsUpdatedEvent; this runs at LOWEST,
 * so it always sees the fresh lists and every /reload or world load re-applies the pick.
 *
 * C&C only reads the attacker's main hand when an arrow or thrown weapon lands. A silver arrow or silver weapon
 * thrown with something else in the main hand (the last throwing knife, a bow swapped away) gets the same magic hit
 * from {@link #onDamage}.
 */
public final class MetalSources {
    public static final ResourceLocation CC_MAGIC_DAMAGE = new ResourceLocation("caverns_and_chasms", "magic_damage");
    public static final UUID MODIFIER_ID = UUID.fromString("5c1f3a7e-2d4b-4e8a-9b61-0f7d3c2a8e15");
    private static final TagKey<EntityType<?>> SILVER_HURTS_EXTRA = TagKey.create(Registries.ENTITY_TYPE,
            new ResourceLocation("caverns_and_chasms", "silver_hurts_extra_types"));
    /** Magic damage an arrow carries from the silver bow or crossbow that fired it. */
    public static final String ARROW_TAG = "spartan_compat:silver_magic";
    private static Method effects;
    private static boolean effectsLooked;
    private static final String[] TRAIT_FIELDS = {"traits", "meleeTraits", "rangedTraits", "throwingTraits"};

    /** Weapons whose silver follows Caverns and Chasms right now. */
    private static volatile Set<Item> magicSilver = Collections.emptySet();

    private MetalSources() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        apply();
    }

    /** Re-reads every silver material from its tag, then applies the current pick and rebuilds the weapons. */
    public static void apply() {
        applySilver(MetalSourceConfig.CAVERNS_AND_CHASMS.equals(MetalSourceConfig.resolve("silver")));
    }

    /** Applies one silver version directly; true follows Caverns and Chasms. */
    public static synchronized void applySilver(boolean cnc) {
        Set<WeaponMaterial> silver = new HashSet<>();
        for (WeaponMaterial m : ReloadableHandler.getMaterialReloadList()) {
            if (!"silver".equals(m.getMaterialName())) continue;
            m.reload();
            if (cnc) stripUndeadBonus(m);
            silver.add(m);
        }
        Set<Item> items = new HashSet<>();
        for (IReloadable r : ReloadableHandler.getItemReloadList()) {
            if (r instanceof IWeaponTraitContainer<?> c && silver.contains(c.getMaterial())) {
                r.reload();
                items.add(c.getAsItem());
            }
        }
        // Longbows and heavy crossbows carry a material but are not trait containers.
        for (IReloadable r : ReloadableHandler.getItemReloadList()) {
            if (r instanceof IWeaponTraitContainer<?> || !(r instanceof Item item) || !silver.contains(materialOf(r))) continue;
            r.reload();
            items.add(item);
        }
        // Spartan Compat's own silver weapons, if a pack adds a silver material to it.
        for (var entry : CompatItems.WEAPONS) {
            if (!"silver".equals(CompatItems.MATERIAL_OF.get(entry.getId().getPath()))) continue;
            Item item = entry.get();
            if (items.add(item) && item instanceof IReloadable r) r.reload();
        }
        magicSilver = cnc ? Collections.unmodifiableSet(items) : Collections.emptySet();
        SpartanCompat.LOG.debug("Silver follows {} on {} weapons", cnc ? "Caverns and Chasms" : "Spartan Weaponry", items.size());
    }

    public static boolean followsCavernsAndChasms(Item item) {
        return magicSilver.contains(item);
    }

    public static boolean isUndeadBonus(WeaponTrait t) {
        return t == WeaponTraits.DAMAGE_BONUS_UNDEAD.get() || WeaponTraits.TYPE_DAMAGE_BONUS_UNDEAD.equals(t.getType());
    }

    @SuppressWarnings("unchecked")
    private static void stripUndeadBonus(WeaponMaterial m) {
        for (String name : TRAIT_FIELDS) {
            try {
                Field f = WeaponMaterial.class.getDeclaredField(name);
                f.setAccessible(true);
                List<WeaponTrait> list = (List<WeaponTrait>) f.get(m);
                if (list == null) continue;
                List<WeaponTrait> kept = new ArrayList<>();
                for (WeaponTrait t : list) if (!isUndeadBonus(t)) kept.add(t);
                if (kept.size() != list.size()) f.set(m, List.copyOf(kept));
            } catch (ReflectiveOperationException | RuntimeException e) {
                SpartanCompat.LOG.warn("Could not change silver traits ({}): {}", name, e.toString());
            }
        }
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) return;
        Item item = event.getItemStack().getItem();
        if (!followsCavernsAndChasms(item)) return;
        Attribute magic = ForgeRegistries.ATTRIBUTES.getValue(CC_MAGIC_DAMAGE);
        if (magic == null) return;
        event.addModifier(magic, new AttributeModifier(MODIFIER_ID, "Silver magic damage", magicAmount(item), AttributeModifier.Operation.ADDITION));
    }

    private static WeaponMaterial materialOf(Object item) {
        for (Class<?> c = item.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("material");
                if (!WeaponMaterial.class.isAssignableFrom(f.getType())) return null;
                f.setAccessible(true);
                return (WeaponMaterial) f.get(item);
            } catch (NoSuchFieldException e) {
                // try the superclass
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    /** C&C's own silver numbers: 4 on swords and axes, 2 on everything else. */
    public static double magicAmount(Item item) {
        return item instanceof SwordItem || item instanceof AxeItem ? 4.0 : 2.0;
    }

    /** Marks an arrow or bolt fired from a silver bow or crossbow, so it keeps the magic hit after the bow leaves the hand. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (magicSilver.isEmpty() || event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof AbstractArrow arrow) || arrow instanceof ThrowingWeaponEntity) return;
        if (arrow.getPersistentData().contains(ARROW_TAG) || !(arrow.getOwner() instanceof LivingEntity owner)) return;
        for (ItemStack stack : new ItemStack[]{owner.getUseItem(), owner.getMainHandItem(), owner.getOffhandItem()}) {
            if (stack.getItem() instanceof ProjectileWeaponItem && followsCavernsAndChasms(stack.getItem())) {
                arrow.getPersistentData().putFloat(ARROW_TAG, (float) magicAmount(stack.getItem()));
                return;
            }
        }
    }

    /** Magic a silver projectile carries, or 0. */
    public static float projectileMagic(Entity direct) {
        if (direct instanceof ThrowingWeaponEntity thrown) {
            ItemStack weapon = thrown.getWeaponItem();
            return !weapon.isEmpty() && followsCavernsAndChasms(weapon.getItem()) ? (float) magicAmount(weapon.getItem()) : 0.0F;
        }
        return direct instanceof AbstractArrow ? direct.getPersistentData().getFloat(ARROW_TAG) : 0.0F;
    }

    /** Magic hit for a silver projectile when the attacker's main hand gives none (C&C covers that case). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (magicSilver.isEmpty() || event.getAmount() <= 0.0F) return;
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        if (direct == null || !(source.getEntity() instanceof LivingEntity attacker) || direct == attacker) return;
        float amount = projectileMagic(direct);
        if (amount <= 0.0F) return;
        Attribute magic = ForgeRegistries.ATTRIBUTES.getValue(CC_MAGIC_DAMAGE);
        if (magic == null) return;
        if (!attacker.getMainHandItem().getAttributeModifiers(EquipmentSlot.MAINHAND).get(magic).isEmpty()) return;
        LivingEntity target = event.getEntity();
        if (target.getType().is(SILVER_HURTS_EXTRA)) amount *= 3.0F;
        target.invulnerableTime = 0;
        target.hurt(target.damageSources().magic(), amount);
        magicEffects(attacker, target);
    }

    /** C&C's hit sound and particles, looked up by name so C&C stays an optional runtime mod. */
    private static void magicEffects(LivingEntity attacker, LivingEntity target) {
        if (!effectsLooked) {
            effectsLooked = true;
            try {
                effects = Class.forName("com.teamabnormals.caverns_and_chasms.common.item.silver.SilverItem")
                        .getMethod("causeMagicDamageEffects", LivingEntity.class, LivingEntity.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                SpartanCompat.LOG.debug("No Caverns and Chasms silver effects: {}", e.toString());
            }
        }
        if (effects == null) return;
        try {
            effects.invoke(null, attacker, target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            SpartanCompat.LOG.debug("Caverns and Chasms silver effects failed: {}", e.toString());
        }
    }
}
