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

    /** Onyx: arrows leave the bow burning, like the Flame enchantment. Magnitude is seconds. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> FLAME = TRAITS.register("flame",
            () -> new CompatTrait("flame", TraitQuality.POSITIVE) {
                @Override
                public void onProjectileSpawn(WeaponMaterial material, AbstractArrow projectile) {
                    super.onProjectileSpawn(material, projectile);
                    projectile.igniteForSeconds(magnitude);
                }
            }.setMagnitude(100.0f).setRanged());

    /** More damage against the Undergarden's rotspawn (its mobs whose ids start with "rot"). */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> ROTBANE = TRAITS.register("rotbane",
            () -> new CompatTrait("rotbane", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    return isRotspawn(victim) ? damage * (1.0f + magnitude) : damage;
                }
            }.setMagnitude(0.5f).setMelee());

    /** Ice and Fire blood: sets the target on fire, like the fire-blooded dragonbone sword. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> DRAGONBLOOD_FLAME = TRAITS.register("dragonblood_flame",
            () -> new CompatTrait("dragonblood_flame", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (target.level() instanceof ServerLevel && !target.fireImmune())
                        target.igniteForSeconds(TraitConfig.number("dragonblood_flame_seconds"));
                }
            }.setMagnitude(TraitConfig.number("dragonblood_flame_seconds")).setUniversal());

    public static final DeferredHolder<WeaponTrait, WeaponTrait> DRAGONBLOOD_FROST = frostTrait("dragonblood_frost");
    public static final DeferredHolder<WeaponTrait, WeaponTrait> DRAGONSTEEL_FROST = frostTrait("dragonsteel_frost");

    private static final net.minecraft.resources.Identifier FROZEN = net.minecraft.resources.Identifier.fromNamespaceAndPath("iceandfire", "frozen");

    /** Some Ice and Fire builds keep the freeze in entity data and register no effect for it. */
    private static void freezeThroughData(LivingEntity target, int ticks) {
        if (!net.neoforged.fml.ModList.get().isLoaded("iceandfire")) return;
        try {
            var provider = Class.forName("com.github.alexthe666.iceandfire.entity.props.EntityDataProvider");
            var found = (java.util.Optional<?>) provider.getMethod("getCapability", Entity.class).invoke(null, target);
            if (found.isEmpty()) return;
            var frozen = found.get().getClass().getField("frozenData").get(found.get());
            frozen.getClass().getMethod("setFrozen", LivingEntity.class, int.class).invoke(frozen, target, ticks);
        } catch (ReflectiveOperationException e) {
            // another build without these classes: Slowness and Mining Fatigue still apply
        }
    }

    /** Ice and Fire's freeze: heavy Slowness and Mining Fatigue, plus its own Frozen effect when that mod is present. */
    private static DeferredHolder<WeaponTrait, WeaponTrait> frostTrait(String name) {
        return TRAITS.register(name, () -> new CompatTrait(name, TraitQuality.POSITIVE) {
            @Override
            public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                if (!(target.level() instanceof ServerLevel)) return;
                int ticks = TraitConfig.integer(name + "_ticks");
                int amp = TraitConfig.integer(name + "_amplifier");
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, amp), attacker);
                target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, ticks, amp), attacker);
                var frozen = BuiltInRegistries.MOB_EFFECT.get(FROZEN);
                if (frozen.isPresent()) target.addEffect(new MobEffectInstance(frozen.get(), ticks, 0), attacker);
                else freezeThroughData(target, ticks);
            }
        }.setMagnitude(TraitConfig.number(name + "_ticks")).setUniversal());
    }

    /** Tag on bolts from Thunderstrike; the wielder's UUID is added beside it so the bolt spares them. */
    public static final String BOLT_TAG = SpartanCompat.MOD_ID + ".thunderstrike";

    /** Calls a lightning bolt onto the target, like the lightning-blooded dragonbone sword. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> THUNDERSTRIKE = TRAITS.register("thunderstrike",
            () -> new CompatTrait("thunderstrike", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (!(target.level() instanceof ServerLevel world) || attacker == null) return;
                    if (projectile == null && attacker instanceof Player && attacker.getSwingAnimation(1.0F) > TraitConfig.number("thunderstrike_swing_fraction")) return;
                    var bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(world, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                    if (bolt == null) return;
                    bolt.addTag(BOLT_TAG);
                    bolt.addTag("iceandfire.bolt_skip_loot");
                    bolt.addTag(attacker.getStringUUID());
                    if (attacker instanceof net.minecraft.server.level.ServerPlayer sp) bolt.setCause(sp);
                    bolt.snapTo(target.getX(), target.getY(), target.getZ());
                    world.addFreshEntity(bolt);
                }
            }.setUniversal());

    private static final ThreadLocal<Boolean> ARCING = ThreadLocal.withInitial(() -> false);

    /** Arcs part of each hit to nearby mobs the target can see, like Ice and Fire's lightning dragonsteel. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> CHAIN_LIGHTNING = TRAITS.register("chain_lightning",
            () -> new CompatTrait("chain_lightning", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (!(target.level() instanceof ServerLevel world) || attacker == null || ARCING.get()) return;
                    if (!(target instanceof net.minecraft.world.entity.Mob)) return;
                    double range = TraitConfig.number("chain_lightning_range");
                    int max = TraitConfig.integer("chain_lightning_targets");
                    float damage = (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * TraitConfig.number("chain_lightning_fraction"));
                    var source = attacker instanceof Player p ? world.damageSources().playerAttack(p) : world.damageSources().mobAttack(attacker);
                    var near = new java.util.ArrayList<>(world.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                            target.getBoundingBox().inflate(range),
                            m -> m != target && m.isAlive() && target.hasLineOfSight(m) && !ownedBy(m, attacker)));
                    near.sort(java.util.Comparator.comparingDouble(target::distanceToSqr));
                    ARCING.set(true);
                    try {
                        for (int i = 0; i < Math.min(max, near.size()); i++) {
                            var m = near.get(i);
                            m.hurtServer(world, source, damage);
                            var a = target.getEyePosition();
                            var b = m.getEyePosition();
                            for (int k = 1; k < 8; k++) {
                                double f = k / 8.0;
                                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, Mth.lerp(f, a.x, b.x), Mth.lerp(f, a.y, b.y),
                                        Mth.lerp(f, a.z, b.z), 1, 0, 0, 0, 0);
                            }
                        }
                    } finally {
                        ARCING.set(false);
                    }
                }
            }.setMagnitude(TraitConfig.number("chain_lightning_fraction")).setMelee());

    private static boolean ownedBy(Entity e, LivingEntity attacker) {
        return e instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwnerReference() != null
                && o.getOwnerReference().getUUID().equals(attacker.getUUID());
    }

    public static final DeferredHolder<WeaponTrait, WeaponTrait> ICE_DRAGON_BANE = baneTrait("ice_dragon_bane", "ice_dragons");
    public static final DeferredHolder<WeaponTrait, WeaponTrait> FIRE_DRAGON_BANE = baneTrait("fire_dragon_bane", "fire_dragons");
    public static final DeferredHolder<WeaponTrait, WeaponTrait> DRAGON_BANE = baneTrait("dragon_bane", "fire_dragons", "ice_dragons");

    /** Flat extra damage against the entity type tags spartan_compat:&lt;tag&gt;, which packs can fill. */
    private static DeferredHolder<WeaponTrait, WeaponTrait> baneTrait(String name, String... tags) {
        return TRAITS.register(name, () -> new CompatTrait(name, TraitQuality.POSITIVE) {
            @Override
            public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                for (String tag : tags) {
                    if (victim.typeHolder().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, SpartanCompat.id(tag))))
                        return damage + TraitConfig.number(name + "_bonus");
                }
                return damage;
            }
        }.setMagnitude(TraitConfig.number(name + "_bonus")).setUniversal());
    }

    /** Last game tick each attacker warped a foe, for Ender Warping's cooldown. */
    private static final java.util.Map<LivingEntity, Long> LAST_WARP = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * Endium: a hit can blink the target a short way, like a thrown ender pearl, onto a safe spot. Bosses stay put.
     * Chance, range and cooldown come from traits.json.
     */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> ENDER_WARPING = TRAITS.register("ender_warping",
            () -> new CompatTrait("ender_warping", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (!(target.level() instanceof ServerLevel)) return;
                    tryWarp(target, attacker, TraitConfig.number("ender_warping_chance"));
                }
            }.setMagnitude(TraitConfig.number("ender_warping_chance")).setUniversal());

    /**
     * Ender Warping's roll: off cooldown and within the chance, teleports the target. Returns true when it moved.
     * The attacker may be null (a dispenser shot); then only the chance applies.
     */
    public static boolean tryWarp(LivingEntity target, LivingEntity attacker, double chance) {
        if (!(target.level() instanceof ServerLevel world) || !target.isAlive()) return false;
        if (target.typeHolder().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)) return false;
        long now = world.getGameTime();
        if (attacker != null) {
            Long last = LAST_WARP.get(attacker);
            if (last != null && now - last < TraitConfig.integer("ender_warping_cooldown_ticks")) return false;
        }
        if (target.getRandom().nextFloat() >= chance) return false;
        if (!warp(target, TraitConfig.number("ender_warping_range"))) return false;
        if (attacker != null) LAST_WARP.put(attacker, now);
        return true;
    }

    /** Forgets an attacker's cooldown (tests). */
    public static void resetWarpCooldown(LivingEntity attacker) {
        LAST_WARP.remove(attacker);
    }

    /**
     * Teleports the target up to range blocks sideways onto solid, dry ground with room to stand, trying a few
     * spots like an enderman does. Plays the enderman teleport sound and portal particles at both ends.
     */
    public static boolean warp(LivingEntity target, double range) {
        if (!(target.level() instanceof ServerLevel world)) return false;
        double ox = target.getX(), oy = target.getY(), oz = target.getZ();
        var rand = target.getRandom();
        for (int i = 0; i < 16; i++) {
            double x = ox + (rand.nextDouble() - 0.5) * 2.0 * range;
            double y = Mth.clamp(oy + (rand.nextInt((int) range * 2 + 1) - (int) range) * 0.5,
                    world.getMinY(), world.getMinY() + world.getLogicalHeight() - 1);
            double z = oz + (rand.nextDouble() - 0.5) * 2.0 * range;
            if (Math.abs(x - ox) < 1.5 && Math.abs(z - oz) < 1.5) continue;
            var event = net.neoforged.neoforge.event.EventHooks.onEnderTeleport(target, x, y, z);
            if (event.isCanceled()) return false;
            if (target.isPassenger()) target.stopRiding();
            if (target.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), false,
                    (java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState>) state -> false)) {
                var from = new net.minecraft.world.phys.Vec3(ox, oy, oz);
                world.gameEvent(net.minecraft.world.level.gameevent.GameEvent.TELEPORT, from,
                        net.minecraft.world.level.gameevent.GameEvent.Context.of(target));
                world.playSound(null, ox, oy, oz, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                        target.getSoundSource(), 1.0f, 1.0f);
                target.playSound(net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.0f);
                world.sendParticles(ParticleTypes.PORTAL, ox, oy + target.getBbHeight() / 2, oz, 32,
                        target.getBbWidth() / 2, target.getBbHeight() / 2, target.getBbWidth() / 2, 0.2);
                world.sendParticles(ParticleTypes.PORTAL, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 32,
                        target.getBbWidth() / 2, target.getBbHeight() / 2, target.getBbWidth() / 2, 0.2);
                return true;
            }
        }
        return false;
    }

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
