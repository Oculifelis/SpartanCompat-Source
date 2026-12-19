package dev.oculifelis.spartancompat.trait;

import dev.oculifelis.spartancompat.compat.DarkSteelEnergy;
import dev.oculifelis.spartancompat.config.TraitConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait.TraitQuality;

/** Traits that copy what the source mods' own weapons do (Ender IO dark steel, Botania). */
public final class SourceTraits {
    private static final net.neoforged.neoforge.registries.DeferredRegister<WeaponTrait> R = CompatTraits.TRAITS;

    private SourceTraits() {}

    /** Called from the mod constructor so the holders below are registered. */
    public static void init() {}

    /** Dark steel's Beheading: kills have a chance to drop the victim's head. Handled in SourceEvents.onDrops. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> BEHEADING = R.register("beheading",
            () -> new CompatTrait("beheading", TraitQuality.POSITIVE).setMagnitude(0.07f).setMelee());

    /** Mends from the wielder's mana like Botania's tools. Botania Revived does the mending through its
     *  botania:mana_repairable item tag, which our data fills. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> MANA_REPAIR = R.register("mana_repair",
            () -> new CompatTrait("mana_repair", TraitQuality.POSITIVE).setMagnitude(0).setUniversal());

    /** Like the Elementium Sword: +5% chance to summon a pixie when hurt. Attribute added in SourceEvents. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> PIXIE_AFFINITY = R.register("pixie_affinity",
            () -> new CompatTrait("pixie_affinity", TraitQuality.POSITIVE).setMagnitude(0.05f).setMelee());

    /** Stores Forge Energy; stored energy takes durability loss and charged hits strike harder. */
    public static final DeferredHolder<WeaponTrait, WeaponTrait> EMPOWERED = R.register("empowered",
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

    public static boolean flag(String key) {
        return TraitConfig.number(key) >= 0.5f;
    }
}
