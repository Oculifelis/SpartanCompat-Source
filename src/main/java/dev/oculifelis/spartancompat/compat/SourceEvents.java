package dev.oculifelis.spartancompat.compat;

import com.mojang.authlib.GameProfile;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Game-bus handlers for the source-mod traits that are not plain hit callbacks. */
public final class SourceEvents {
    private SourceEvents() {}

    private static final Identifier PIXIE_ID = Identifier.fromNamespaceAndPath("spartan_compat", "pixie_affinity");

    /** Pixie Affinity: adds to Botania's pixie spawn chance while held, like the Elementium Sword. */
    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CompatTraits.has(stack, SourceTraits.PIXIE_AFFINITY)) return;
        BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("botania:pixie_spawn_chance")).ifPresent(h ->
                event.addModifier(h, new AttributeModifier(PIXIE_ID, SourceTraits.PIXIE_AFFINITY.get().getMagnitude(),
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND));
    }

    /** Beheading: the victim's head, if it has one. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity killer)) return;
        if (!CompatTraits.has(killer.getMainHandItem(), SourceTraits.BEHEADING)) return;
        if (killer.getRandom().nextFloat() >= SourceTraits.BEHEADING.get().getMagnitude()) return;
        ItemStack head = headOf(event.getEntity());
        if (head.isEmpty()) return;
        LivingEntity v = event.getEntity();
        event.getDrops().add(new ItemEntity(v.level(), v.getX(), v.getY(), v.getZ(), head));
    }

    public static ItemStack headOf(LivingEntity victim) {
        EntityType<?> t = victim.getType();
        if (t == EntityType.SKELETON || t == EntityType.STRAY || t == EntityType.BOGGED) return new ItemStack(Items.SKELETON_SKULL);
        if (t == EntityType.WITHER_SKELETON) return new ItemStack(Items.WITHER_SKELETON_SKULL);
        if (t == EntityType.ZOMBIE || t == EntityType.HUSK || t == EntityType.DROWNED || t == EntityType.ZOMBIE_VILLAGER)
            return new ItemStack(Items.ZOMBIE_HEAD);
        if (t == EntityType.CREEPER) return new ItemStack(Items.CREEPER_HEAD);
        if (t == EntityType.ENDER_DRAGON) return new ItemStack(Items.DRAGON_HEAD);
        if (t == EntityType.PIGLIN || t == EntityType.PIGLIN_BRUTE) return new ItemStack(Items.PIGLIN_HEAD);
        if (t == EntityType.ENDERMAN) {
            return BuiltInRegistries.ITEM.get(Identifier.parse("enderio:enderman_head"))
                    .map(h -> new ItemStack(h.value())).orElse(ItemStack.EMPTY);
        }
        if (victim instanceof Player p) {
            ItemStack s = new ItemStack(Items.PLAYER_HEAD);
            GameProfile profile = p.getGameProfile();
            s.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
            return s;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (SourceTraits.flag("dark_steel_energy_enabled") && CompatTraits.has(stack, SourceTraits.EMPOWERED)) {
            event.getToolTip().add(Component.translatable("tooltip.spartan_compat.energy",
                    String.format("%,d", DarkSteelEnergy.get(stack)), String.format("%,d", DarkSteelEnergy.capacity()))
                    .withStyle(ChatFormatting.RED));
        }
    }
}
