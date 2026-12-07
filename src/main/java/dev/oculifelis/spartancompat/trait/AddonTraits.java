package dev.oculifelis.spartancompat.trait;

import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait.TraitQuality;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Traits for the Blue Skies, Gobber, Simple Ores and Aether family materials. Each follows the matching weapon in
 * the source mod. None of them load the source mod's classes, so they work (or do nothing) with the mod absent.
 */
public final class AddonTraits {
    private static final net.minecraftforge.registries.DeferredRegister<WeaponTrait> R = CompatTraits.TRAITS;

    private AddonTraits() {}

    /** Called from the mod constructor so the holders below are registered. */
    public static void init() {}

    private static final TagKey<EntityType<?>> NO_AMBROSIUM = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("aether", "no_ambrosium_drops"));
    private static final TagKey<EntityType<?>> NO_DOUBLE_DROPS = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("aether", "no_skyroot_double_drops"));
    private static final TagKey<Item> NO_DOUBLE_ITEMS = TagKey.create(Registries.ITEM, new ResourceLocation("aether", "no_skyroot_double_drops"));
    private static final ResourceKey<Level> AETHER = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("aether", "the_aether"));

    /** Horizonite: sets foes on fire for a few seconds. Magnitude is seconds. */
    public static final RegistryObject<WeaponTrait> SEARING = R.register("searing",
            () -> new CompatTrait("searing", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.setSecondsOnFire((int) magnitude);
                }
            }.setMagnitude(3.0f).setUniversal());

    /** Nether Gobber: kills wither skeletons in one hit and always drops their skull. */
    public static final RegistryObject<WeaponTrait> DECAPITATE = R.register("decapitate",
            () -> new CompatTrait("decapitate", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (!(victim instanceof WitherSkeleton) || victim.level().isClientSide()) return damage;
                    victim.spawnAtLocation(Items.WITHER_SKELETON_SKULL, 1);
                    return Math.max(damage, victim.getHealth() + victim.getAbsorptionAmount() + 1000f);
                }
            }.setMelee().setThrowing());

    /** Onyx: arrows leave the bow burning. Magnitude is seconds. */
    public static final RegistryObject<WeaponTrait> FLAME = R.register("flame",
            () -> new CompatTrait("flame", TraitQuality.POSITIVE) {
                @Override
                public void onProjectileSpawn(WeaponMaterial material, AbstractArrow projectile) {
                    super.onProjectileSpawn(material, projectile);
                    projectile.setSecondsOnFire((int) magnitude);
                }
            }.setMagnitude(100.0f).setRanged());

    /** Skyroot: kills drop twice the loot, like the Aether's skyroot sword. Handled in onDrops below. */
    public static final RegistryObject<WeaponTrait> DOUBLE_DROPS = R.register("double_drops",
            () -> new CompatTrait("double_drops", TraitQuality.POSITIVE).setUniversal());

    /** Holystone: full-strength hits have a 1 in 25 chance to drop an ambrosium shard. Magnitude is the chance. */
    public static final RegistryObject<WeaponTrait> PROSPECT = R.register("prospect",
            () -> new CompatTrait("prospect", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (attacker == null || victim.level().isClientSide() || !isFullStrength(attacker)) return damage;
                    if (victim.getType().is(NO_AMBROSIUM) || victim.getRandom().nextFloat() >= magnitude) return damage;
                    Item shard = ForgeRegistries.ITEMS.getValue(new ResourceLocation("aether", "ambrosium_shard"));
                    if (shard != null && shard != Items.AIR) victim.spawnAtLocation(shard);
                    return damage;
                }
            }.setMagnitude(0.04f).setUniversal());

    /** Skyjade: hits hardest when new and weakens as it wears, from 150% down to 50% damage. */
    public static final RegistryObject<WeaponTrait> ETHEREAL = R.register("ethereal",
            () -> new CompatTrait("ethereal", TraitQuality.NEUTRAL) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (attacker == null) return damage;
                    return damage * etherealFactor(attacker.getMainHandItem(), magnitude);
                }
            }.setMagnitude(0.5f).setMelee());

    /** Aetherite: a full-strength hit adds a tenth of the last full-strength hit's damage. */
    public static final RegistryObject<WeaponTrait> REACTIVE = R.register("reactive",
            () -> new CompatTrait("reactive", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (attacker == null || !isFullStrength(attacker)) return damage;
                    LastHit last = LAST_HIT.get(attacker);
                    if (last == null || attacker.tickCount - last.tick() > 100) return damage;
                    return damage + last.amount() * magnitude;
                }
            }.setMagnitude(0.1f).setUniversal());

    /** Aetherite: dropped weapons drift down slowly in the Aether instead of falling into the void. */
    public static final RegistryObject<WeaponTrait> FLOATING = R.register("floating",
            () -> new CompatTrait("floating", TraitQuality.POSITIVE).setUniversal());

    private record LastHit(int tick, float amount) {}

    private static final Map<LivingEntity, LastHit> LAST_HIT = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Player, Integer> FULL_SWING = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<ItemEntity> FLOATERS = Collections.newSetFromMap(new WeakHashMap<>());

    /** Damage factor for Ethereal: 1 + spread when new, 1 - spread at the last point of durability. */
    public static float etherealFactor(ItemStack stack, float spread) {
        if (stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) return 1.0f + spread;
        float used = stack.getDamageValue() / (float) stack.getMaxDamage();
        return 1.0f + spread - 2.0f * spread * used;
    }

    /** Mobs always swing at full strength; players only when the attack bar was full as the swing began. */
    public static boolean isFullStrength(LivingEntity attacker) {
        if (!(attacker instanceof Player player)) return true;
        Integer tick = FULL_SWING.get(player);
        return tick != null && tick == player.tickCount;
    }

    /** Test hook: marks the player's current tick as a full-strength swing. */
    public static void markFullStrength(Player player) {
        FULL_SWING.put(player, player.tickCount);
    }

    public static void forgetLastHit(LivingEntity attacker) {
        LAST_HIT.remove(attacker);
    }

    public static final class Events {
        private Events() {}

        /** The attack bar resets before damage is dealt, so the swing's strength is read here. */
        @SubscribeEvent
        public static void onSwing(AttackEntityEvent event) {
            Player player = event.getEntity();
            if (player.getAttackStrengthScale(0.5f) >= 1.0f) FULL_SWING.put(player, player.tickCount);
            else FULL_SWING.remove(player);
        }

        /** Reactive remembers each full-strength hit's final damage. */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onDamage(LivingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide()) return;
            if (!CompatTraits.has(attacker.getMainHandItem(), REACTIVE) || !isFullStrength(attacker)) return;
            LAST_HIT.put(attacker, new LastHit(attacker.tickCount, Math.min(event.getAmount(), event.getEntity().getHealth())));
        }

        /** Double Drops: every drop comes twice, except what the Aether's own tags leave out. */
        @SubscribeEvent
        public static void onDrops(LivingDropsEvent event) {
            if (!(event.getSource().getEntity() instanceof LivingEntity killer)) return;
            if (!CompatTraits.has(killer.getMainHandItem(), DOUBLE_DROPS)) return;
            if (event.getEntity().getType().is(NO_DOUBLE_DROPS) || event.getEntity() instanceof Player) return;
            List<ItemEntity> extra = new ArrayList<>();
            for (ItemEntity drop : event.getDrops()) {
                if (drop.getItem().is(NO_DOUBLE_ITEMS)) continue;
                extra.add(new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
            }
            event.getDrops().addAll(extra);
        }

        @SubscribeEvent
        public static void onJoin(EntityJoinLevelEvent event) {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)) return;
            if (event.getLevel().dimension() == AETHER && CompatTraits.has(item.getItem(), FLOATING))
                FLOATERS.add(item);
        }

        @SubscribeEvent
        public static void onLevelTick(TickEvent.LevelTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.level.isClientSide() || FLOATERS.isEmpty()) return;
            for (Iterator<ItemEntity> it = FLOATERS.iterator(); it.hasNext(); ) {
                ItemEntity item = it.next();
                if (item.isRemoved()) {
                    it.remove();
                    continue;
                }
                if (item.level() == event.level) applyFloat(item);
            }
        }
    }

    /** Slows a falling item to a drift: it sinks at about a tenth of normal speed while airborne. */
    public static void applyFloat(ItemEntity item) {
        if (item.onGround() || item.isInFluidType()) return;
        var v = item.getDeltaMovement();
        item.setDeltaMovement(v.x, Math.max(v.y + 0.035, -0.08), v.z);
    }

    /** Test hook: starts tracking a floating item outside the join event. */
    public static void track(ItemEntity item) {
        FLOATERS.add(item);
    }
}
