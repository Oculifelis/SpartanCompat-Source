package dev.oculifelis.spartancompat.content;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.TraitConfig;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;

/** Applies the original packages once; a grindstone can remove them permanently. */
public final class TwilightEnchantments {
    private static final String APPLIED = SpartanCompat.MOD_ID + ":twilight_enchantments";
    private static final Map<String, String> IRONWOOD = Map.of(
            "minecraft:knockback", "ironwood_knockback_level", "minecraft:fortune", "ironwood_fortune_level",
            "spartanweaponry:propel", "ironwood_propel_level", "minecraft:punch", "ironwood_punch_level");
    private static final Map<String, String> STEELEAF = Map.of(
            "minecraft:looting", "steeleaf_looting_level", "minecraft:efficiency", "steeleaf_efficiency_level",
            "spartanweaponry:lucky_throw", "steeleaf_lucky_throw_level", "minecraft:quick_charge", "steeleaf_quick_charge_level");

    private TwilightEnchantments() {}

    public static void initialize(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals(SpartanCompat.MOD_ID)) return;
        String material = CompatItems.MATERIAL_OF.get(id.getPath());
        Map<String, String> pack = "ironwood".equals(material) ? IRONWOOD : "steeleaf".equals(material) ? STEELEAF : Map.of();
        if (pack.isEmpty() || (stack.hasTag() && stack.getTag().getBoolean(APPLIED))) return;
        Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(stack);
        pack.forEach((key, setting) -> {
            Enchantment e = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(key));
            int level = TraitConfig.integer(setting);
            if (e != null && level > 0 && e.canEnchant(stack)) enchants.merge(e, level, Math::max);
        });
        EnchantmentHelper.setEnchantments(enchants, stack);
        stack.getOrCreateTag().putBoolean(APPLIED, true);
    }
}
