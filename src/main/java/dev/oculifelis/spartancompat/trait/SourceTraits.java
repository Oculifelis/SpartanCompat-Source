package dev.oculifelis.spartancompat.trait;

import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.compat.DarkSteelEnergy;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.MobType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.RegistryObject;
import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait.TraitQuality;

/**
 * Traits that copy what the source mods' own swords do (Botania, Ender IO, Psi, Nature's Aura,
 * L2 Complements). Behaviour that needs the source mod's classes lives in compat.BotaniaCompat and compat.PsiCompat,
 * which only load when that mod is present.
 */
public final class SourceTraits {
    private static final net.minecraftforge.registries.DeferredRegister<WeaponTrait> R = CompatTraits.TRAITS;

    private SourceTraits() {}

    /** Called from the mod constructor so the holders below are registered. */
    public static void init() {}

    private static RegistryObject<WeaponTrait> marker(String id, float magnitude, boolean melee) {
        return R.register(id, () -> {
            WeaponTrait t = new CompatTrait(id, TraitQuality.POSITIVE).setMagnitude(magnitude);
            return melee ? t.setMelee() : t.setUniversal();
        });
    }

    public static final RegistryObject<WeaponTrait> SHINERITE = R.register("shinerite",
            () -> new CompatTrait("shinerite", TraitQuality.POSITIVE) {
                @Override
                public void onProjectileSpawn(WeaponMaterial material, net.minecraft.world.entity.projectile.AbstractArrow arrow) {
                    super.onProjectileSpawn(material, arrow);
                    if (ModList.get().isLoaded("jaams_shinerite")) {
                        dev.oculifelis.spartancompat.compat.ShineriteCompat.chargeShot(arrow);
                    }
                }
            }.setUniversal());

    // ---- Botania ----
    /** Mends from the wielder's mana like Botania's tools. The repair itself runs in BotaniaCompat. */
    public static final RegistryObject<WeaponTrait> MANA_REPAIR = marker("mana_repair", 0, false);
    /** Like the Elementium Sword: +5% chance to summon a pixie when hurt. Attribute added in SourceEvents. */
    public static final RegistryObject<WeaponTrait> PIXIE_AFFINITY = marker("pixie_affinity", 0.05f, true);
    /** Like the Terra Blade: a full-strength swing fires a mana beam. Handled in BotaniaCompat. */
    public static final RegistryObject<WeaponTrait> TERRA_BEAM = marker("terra_beam", 7, true);

    // ---- Ender IO ----
    /** Dark steel's Beheading: kills have a chance to drop the victim's head. Handled in CompatAttributes.onDrops. */
    public static final RegistryObject<WeaponTrait> BEHEADING = marker("beheading", 0.07f, true);
    /** Stores Forge Energy; stored energy takes durability loss and charged hits strike harder. */
    public static final RegistryObject<WeaponTrait> EMPOWERED = R.register("empowered",
            () -> new CompatTrait("empowered", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (!flag("dark_steel_energy_enabled") || attacker == null) return damage;
                    ItemStack held = attacker.getMainHandItem();
                    int cost = TraitConfig.integer("empowered_hit_fe");
                    return DarkSteelEnergy.drain(held, cost) ? damage + TraitConfig.number("empowered_hit_damage") : damage;
                }

                @Override
                public <T extends LivingEntity> int onDamageItem(ItemStack stack, T entity, int amount) {
                    if (!flag("dark_steel_energy_enabled") || amount <= 0) return amount;
                    int per = TraitConfig.integer("empowered_fe_per_durability");
                    int absorbed = Math.min(amount, DarkSteelEnergy.get(stack) / Math.max(1, per));
                    if (absorbed > 0) DarkSteelEnergy.drain(stack, absorbed * per);
                    return amount - absorbed;
                }
            }.setMagnitude(100000).setUniversal());

    // ---- Psi ----
    /** Socketable like Psimetal tools; casts the selected spell bullet on hit and regenerates while not held. */
    public static final RegistryObject<WeaponTrait> PSI_PROGRAMMABLE = R.register("psi_programmable",
            () -> new CompatTrait("psi_programmable", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (projectile == null && flag("psi_cast_enabled") && attacker instanceof Player p && ModList.get().isLoaded("psi"))
                        dev.oculifelis.spartancompat.compat.PsiCompat.castOnHit(stack, target, p);
                }

                @Override
                public void onItemUpdate(WeaponMaterial material, ItemStack stack, Level level, LivingEntity holder, int slot, boolean selected) {
                    if (!level.isClientSide() && ModList.get().isLoaded("psi"))
                        dev.oculifelis.spartancompat.compat.PsiCompat.regen(stack, holder);
                }

                /** Psimetal never breaks: it stops one point short and stops casting until mended. */
                @Override
                public <T extends LivingEntity> int onDamageItem(ItemStack stack, T entity, int amount) {
                    int room = stack.getMaxDamage() - 1 - stack.getDamageValue();
                    return Math.max(0, Math.min(amount, room));
                }
            }.setUniversal());

    // ---- Nature's Aura ----
    /** Botanist's Blade: Slowness III for 3 seconds. */
    public static final RegistryObject<WeaponTrait> NA_SLOWING = R.register("na_slowing",
            () -> new CompatTrait("na_slowing", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) magnitude, 2), attacker);
                }
            }.setMagnitude(60).setMelee());

    /** Skyseeker's Blade: Levitation III for 3 seconds. */
    public static final RegistryObject<WeaponTrait> NA_LEVITATING = R.register("na_levitating",
            () -> new CompatTrait("na_levitating", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, (int) magnitude, 2), attacker);
                }
            }.setMagnitude(60).setMelee());

    /** Soulstrider's Blade: every hit sweeps the foes around the target for 75% of attack damage. */
    public static final RegistryObject<WeaponTrait> DEPTH_SWEEP = R.register("depth_sweep",
            () -> new CompatTrait("depth_sweep", TraitQuality.POSITIVE) {
                @Override
                public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
                    if (projectile != null || !(attacker instanceof Player player) || player.level().isClientSide()) return;
                    if (player.getPersistentData().getBoolean("spartan_compat:sweeping")) return;
                    player.getPersistentData().putBoolean("spartan_compat:sweeping", true);
                    try {
                        float dmg = (float) (magnitude * player.getAttributeValue(Attributes.ATTACK_DAMAGE));
                        double range = player.getEntityReach();
                        for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2, 1, 2))) {
                            if (other == player || other == target || player.isAlliedTo(other)) continue;
                            if (other instanceof ArmorStand stand && stand.isMarker()) continue;
                            if (player.distanceToSqr(other) > range * range) continue;
                            other.knockback(0.4, Math.sin(Math.toRadians(player.getYRot())), -Math.cos(Math.toRadians(player.getYRot())));
                            other.hurt(player.damageSources().playerAttack(player), dmg);
                        }
                        player.sweepAttack();
                    } finally {
                        player.getPersistentData().remove("spartan_compat:sweeping");
                    }
                }
            }.setMagnitude(0.75f).setMelee());

    // ---- L2 Complements ----
    /** Totemic gold: durability lost heals the wielder; double damage against undead. */
    public static final RegistryObject<WeaponTrait> TOTEMIC = R.register("totemic",
            () -> new CompatTrait("totemic", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    return victim.getMobType() == MobType.UNDEAD ? damage * (1 + magnitude) : damage;
                }

                @Override
                public <T extends LivingEntity> int onDamageItem(ItemStack stack, T entity, int amount) {
                    if (entity != null && amount > 0) entity.heal(amount);
                    return amount;
                }
            }.setMagnitude(1.0f).setMelee());

    /** Poseidite: +50% damage and +20% attack speed in rain or water; double damage against water mobs. */
    public static final RegistryObject<WeaponTrait> TIDAL = R.register("tidal",
            () -> new CompatTrait("tidal", TraitQuality.POSITIVE) {
                @Override
                public float modifyDamageDealt(WeaponMaterial material, float damage, DamageSource source, LivingEntity attacker, LivingEntity victim) {
                    if (attacker != null && attacker.isInWaterRainOrBubble()) damage *= 1 + magnitude;
                    if (isWaterMob(victim)) damage *= 2;
                    return damage;
                }
            }.setMagnitude(0.5f).setMelee());

    /** Shulkerate: loses at most one durability per use, +1 block and entity reach (attributes in CompatAttributes). */
    public static final RegistryObject<WeaponTrait> SHULKER_REACH = R.register("shulker_reach",
            () -> new CompatTrait("shulker_reach", TraitQuality.POSITIVE) {
                @Override
                public <T extends LivingEntity> int onDamageItem(ItemStack stack, T entity, int amount) {
                    return Math.min(amount, 1);
                }
            }.setMagnitude(1).setMelee());

    /** Eternium: never breaks. The Unbreakable component comes from the material's "unbreakable" flag. */
    public static final RegistryObject<WeaponTrait> ETERNIUM = R.register("eternium",
            () -> new CompatTrait("eternium", TraitQuality.POSITIVE) {
                @Override
                public <T extends LivingEntity> int onDamageItem(ItemStack stack, T entity, int amount) {
                    return 0;
                }
            }.setUniversal());

    public static boolean isWaterMob(LivingEntity e) {
        return e.isSensitiveToWater() || e.getMobType() == MobType.WATER;
    }

    public static boolean flag(String key) {
        return TraitConfig.number(key) >= 0.5f;
    }
}
