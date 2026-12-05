package dev.oculifelis.spartancompat.effect;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.TraitConfig;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CompatEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SpartanCompat.MOD_ID);

    public static final RegistryObject<MobEffect> BLAZING_BRAND = EFFECTS.register("blazing_brand",
            () -> new CompatEffect(MobEffectCategory.HARMFUL, 0xF2A23A)
                    .addAttributeModifier(Attributes.ARMOR, "5d0a1c0e-6a51-4f43-9a8e-2b1f1b6a0c01",
                            -TraitConfig.number("blazing_brand_armor_fraction"), AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, "5d0a1c0e-6a51-4f43-9a8e-2b1f1b6a0c02",
                            -TraitConfig.number("blazing_brand_toughness_fraction"), AttributeModifier.Operation.MULTIPLY_TOTAL));

    // Rage only affects Cursium damage through its trait, not every item the wielder holds.
    public static final RegistryObject<MobEffect> ACCURSED_RAGE = EFFECTS.register("accursed_rage",
            () -> new CompatEffect(MobEffectCategory.BENEFICIAL, 0x39D2B2));
    public static final RegistryObject<MobEffect> PULSE_CHARGE = EFFECTS.register("pulse_charge",
            () -> new CompatEffect(MobEffectCategory.BENEFICIAL, 0xAE2334));
    public static final RegistryObject<MobEffect> PULSE_COOLDOWN = EFFECTS.register("pulse_cooldown",
            () -> new CompatEffect(MobEffectCategory.NEUTRAL, 0x575757) {
                @Override
                public List<ItemStack> getCurativeItems() {
                    return new java.util.ArrayList<>();
                }
            });
    public static final RegistryObject<MobEffect> STUN = EFFECTS.register("stun",
            () -> new CompatEffect(MobEffectCategory.HARMFUL, 0x575757)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5d0a1c0e-6a51-4f43-9a8e-2b1f1b6a0c03", -1,
                            AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "5d0a1c0e-6a51-4f43-9a8e-2b1f1b6a0c04", -1,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));

    private CompatEffects() {}

    static class CompatEffect extends MobEffect {
        CompatEffect(MobEffectCategory category, int colour) {
            super(category, colour);
        }
    }
}
