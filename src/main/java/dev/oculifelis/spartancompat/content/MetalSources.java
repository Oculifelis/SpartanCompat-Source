package dev.oculifelis.spartancompat.content;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.MetalSourceConfig;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.lang.reflect.Method;
import org.xiyu.spartanweaponryunofficial.api.IReloadable;
import org.xiyu.spartanweaponryunofficial.api.IWeaponTraitContainer;
import org.xiyu.spartanweaponryunofficial.api.ReloadableHandler;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;

/**
 * Applies the metal versions picked in {@link MetalSourceConfig}. Silver following Caverns and Chasms loses the
 * Spartan undead bonus and gets the Caverns and Chasms magic damage attribute instead (same values as C&C's own
 * silver: 4 on swords and axes, 2 on everything else, main hand). C&C itself then deals the magic damage, the
 * triple damage against withers, and the hit sound and particles.
 *
 * Spartan Weaponry rebuilds material traits from tags at HIGH priority on TagsUpdatedEvent; this runs at LOWEST,
 * so it always sees the fresh lists and every /reload or world load re-applies the pick.
 *
 * C&C only reads the attacker's main hand. A silver arrow shot or silver weapon thrown with something else in the
 * main hand (the last throwing knife, a bow swapped away) gets the same magic hit from {@link #onDamagePost}.
 */
public final class MetalSources {
    public static final ResourceLocation CC_MAGIC_DAMAGE = ResourceLocation.fromNamespaceAndPath("caverns_and_chasms", "magic_damage");
    public static final ResourceLocation MODIFIER_ID = SpartanCompat.id("silver_magic_damage");
    private static final TagKey<EntityType<?>> SILVER_HURTS_EXTRA = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("caverns_and_chasms", "silver_hurts_extra_types"));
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
        // Spartan Compat's own silver weapons (bows, crossbows, throwing weapons) are not on Spartan's reload list.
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
        Item item = event.getItemStack().getItem();
        if (!followsCavernsAndChasms(item)) return;
        Holder<Attribute> magic = BuiltInRegistries.ATTRIBUTE.getHolder(CC_MAGIC_DAMAGE).orElse(null);
        if (magic == null) return;
        event.addModifier(magic, new AttributeModifier(MODIFIER_ID, magicAmount(item), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    /** C&C's own silver numbers: 4 on swords and axes, 2 on everything else. */
    public static double magicAmount(Item item) {
        return item instanceof SwordItem || item instanceof AxeItem ? 4.0 : 2.0;
    }

    /** Magic hit for a silver projectile when the attacker's main hand gives no magic damage (C&C covers that case). */
    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (magicSilver.isEmpty()) return;
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        if (direct == null || !(source.getEntity() instanceof LivingEntity attacker) || direct == attacker) return;
        if (source.is(Tags.DamageTypes.IS_MAGIC)) return;
        ItemStack weapon = direct.getWeaponItem();
        if (weapon == null || weapon.isEmpty() || !followsCavernsAndChasms(weapon.getItem())) return;
        Holder<Attribute> magic = BuiltInRegistries.ATTRIBUTE.getHolder(CC_MAGIC_DAMAGE).orElse(null);
        if (magic == null) return;
        if (attacker.getAttribute(magic) != null && attacker.getAttributeValue(magic) > 0.0) return;
        LivingEntity target = event.getEntity();
        float amount = (float) magicAmount(weapon.getItem());
        if (target.getType().is(SILVER_HURTS_EXTRA)) amount *= 3.0F;
        target.invulnerableTime = 0;
        target.hurt(target.damageSources().indirectMagic(attacker, direct), amount);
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
