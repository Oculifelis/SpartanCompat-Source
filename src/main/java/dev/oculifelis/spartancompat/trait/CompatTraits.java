package dev.oculifelis.spartancompat.trait;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.content.TwilightEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.util.Mth;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.xiyu.spartanweaponryunofficial.api.IWeaponTraitContainer;
import org.xiyu.spartanweaponryunofficial.util.WeaponType;
import dev.oculifelis.spartancompat.content.CompatItems;
import net.minecraft.core.registries.BuiltInRegistries;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait.TraitQuality;

/**
 * The traits this mod adds. Materials pick them up through the weapon_traits tags in data, so a datapack can move
 * them between materials. Balance settings live in config/spartan_compat/traits.json.
 */
public final class CompatTraits {
    public static final DeferredRegister<WeaponTrait> TRAITS = DeferredRegister.create(WeaponTraits.REGISTRY_KEY, SpartanCompat.MOD_ID);

    /** Tag on projectiles fired or thrown by a weapon with Neptune's Strike. */
    public static final String NEPTUNE_TAG = SpartanCompat.MOD_ID + ":neptunes_strike";
    /** Material captured at firing time, so changing the held weapon cannot change an arrow's traits. */
    public static final String RANGED_MATERIAL = SpartanCompat.MOD_ID + ":ranged_material";

    /** Kills have a chance to drop each item twice. Handled in CompatEvents. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> BOUNTIFUL = TRAITS.register("bountiful",
            () -> new CompatTrait("bountiful", TraitQuality.POSITIVE).setMagnitude(0.25f).setUniversal());

    /** Extra damage against any target wearing armour. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> ARMORED_DAMAGE_BONUS = TRAITS.register("armored_damage_bonus",
            () -> new CompatTrait("armored_damage_bonus", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (!(victim.level() instanceof ServerLevel world) || victim.getArmorValue() <= 0) return damage;
                    world.getChunkSource().sendToTrackingPlayersAndSelf(victim, new net.minecraft.network.protocol.game.ClientboundAnimatePacket(victim, 5));
                    float cover = victim.getArmorCoverPercentage();
                    float bonus = TraitConfig.number("knightmetal_bonus");
                    return damage + (cover > 0 ? (int) (bonus * cover) : bonus);
                }
            }.setMagnitude(TraitConfig.number("knightmetal_bonus")).setUniversal());

    /** Sets foes on fire, or emits flame particles around fire-immune targets. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> IGNITE = TRAITS.register("ignite",
            () -> new CompatTrait("ignite", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (!(target.level() instanceof ServerLevel world)) return;
                    if (!target.fireImmune()) target.igniteForSeconds(TraitConfig.number("fiery_seconds"));
                    else world.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + target.getBbHeight() / 2,
                            target.getZ(), TraitConfig.integer("fiery_immune_particles"), target.getBbWidth(),
                            target.getBbHeight() / 2, target.getBbWidth(), 0.02);
                }
            }.setMagnitude(TraitConfig.number("fiery_seconds")).setUniversal());

    /** Original Neptune's Might checks the eyes, including on thrown hits. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> NEPTUNES_MIGHT = TRAITS.register("neptunes_might",
            () -> new CompatTrait("neptunes_might", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    return victim.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)
                            ? damage * (1.0f + TraitConfig.number("neptunes_might_bonus")) : damage;
                }
            }.setMagnitude(TraitConfig.number("neptunes_might_bonus")).setMelee().setThrowing());

    /** Arrows and thrown weapons keep their speed underwater. The drag fix runs in CompatEvents. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> NEPTUNES_STRIKE = TRAITS.register("neptunes_strike",
            () -> new CompatTrait("neptunes_strike", TraitQuality.POSITIVE) {
                @Override
                public void onProjectileSpawn(WeaponMaterial material, AbstractArrow projectile) {
                    projectile.getPersistentData().putBoolean(NEPTUNE_TAG, true);
                }

                @Override
                public void onThrowingProjectileSpawn(WeaponMaterial material, AbstractArrow projectile) {
                    projectile.getPersistentData().putBoolean(NEPTUNE_TAG, true);
                }
            }.setRanged().setThrowing());

    public static final DeferredHolder<WeaponTrait, WeaponTrait> NUMBING = TRAITS.register("numbing",
            () -> new CompatTrait("numbing", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (roll(attacker == null ? target : attacker, "numbing_chance"))
                        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,
                                TraitConfig.integer("numbing_ticks"), TraitConfig.integer("numbing_amplifier")), attacker);
                }
            }.setUniversal());

    public static final DeferredHolder<WeaponTrait, WeaponTrait> IRONWOOD_ENCHANTMENTS = enchantmentTrait("ironwood_enchantments");
    public static final DeferredHolder<WeaponTrait, WeaponTrait> STEELEAF_ENCHANTMENTS = enchantmentTrait("steeleaf_enchantments");

    private static DeferredHolder<WeaponTrait, WeaponTrait> enchantmentTrait(String name) {
        return TRAITS.register(name, () -> new CompatTrait(name, TraitQuality.POSITIVE) {
            @Override
            public void onItemUpdate(WeaponMaterial material, ItemStack stack, net.minecraft.world.level.Level level,
                                     LivingEntity holder, int slot, boolean selected) {
                if (!level.isClientSide()) TwilightEnchantments.initialize(stack, level.registryAccess());
            }
        }.setUniversal());
    }

    private static boolean roll(LivingEntity entity, String key) {
        return entity.getRandom().nextFloat() < TraitConfig.number(key);
    }

    /** Weapons slowly mend themselves while carried. Handled in CompatEvents; magnitude is ticks per point. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> SELF_REPAIR = TRAITS.register("self_repair",
            () -> new CompatTrait("self_repair", TraitQuality.POSITIVE).setMagnitude(200.0f).setUniversal());

    /** Weakens the target for a few seconds. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> WEAKENING = TRAITS.register("weakening",
            () -> new CompatTrait("weakening", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) magnitude, 0), attacker);
                }
            }.setMagnitude(60.0f).setMelee());

    /** Wraps the target in darkness and blindness for a few seconds. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> DARKENING = TRAITS.register("darkening",
            () -> new CompatTrait("darkening", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, (int) magnitude, 0), attacker);
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) magnitude, 0), attacker);
                }
            }.setMagnitude(60.0f).setMelee());

    /** Flings the target upwards. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> GRAVITY_STRIKE = TRAITS.register("gravity_strike",
            () -> new CompatTrait("gravity_strike", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.push(0.0, magnitude, 0.0);
                    target.syncVelocity = true;
                }
            }.setMagnitude(0.8f).setMelee());

    /** Makes the target glow through walls for a while. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> GLOW_MARK = TRAITS.register("glow_mark",
            () -> new CompatTrait("glow_mark", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) magnitude, 0), attacker);
                }
            }.setMagnitude(200.0f).setMelee());

    /** More damage against the Undergarden's rotspawn (its mobs whose ids start with "rot"). */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> ROTBANE = TRAITS.register("rotbane",
            () -> new CompatTrait("rotbane", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    return isRotspawn(victim) ? damage * (1.0f + magnitude) : damage;
                }
            }.setMagnitude(0.5f).setMelee());

    private CompatTraits() {}

    public static boolean isRotspawn(Entity entity) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return key.getNamespace().equals("undergarden") && key.getPath().startsWith("rot");
    }

    /** True when the stack is a Spartan weapon whose material carries the trait. */
    public static boolean has(ItemStack stack, DeferredHolder<WeaponTrait, WeaponTrait> trait) {
        if (stack.isEmpty() || !trait.isBound()) return false;
        if (stack.getItem() instanceof IWeaponTraitContainer<?> c) return c.hasWeaponTrait(trait.get());
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(SpartanCompat.MOD_ID)) return false;
        WeaponMaterial m = CompatItems.MATERIALS.get(CompatItems.MATERIAL_OF.get(id.getPath()));
        return m != null && m.getBonusTraits(WeaponType.RANGED).contains(trait.get());
    }
}
