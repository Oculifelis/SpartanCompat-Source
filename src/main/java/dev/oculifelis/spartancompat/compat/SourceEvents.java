package dev.oculifelis.spartancompat.compat;

import com.mojang.authlib.GameProfile;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

/** Game-bus handlers for the source-mod traits that are not plain hit callbacks. */
public final class SourceEvents {
    private SourceEvents() {}

    private static final UUID PIXIE_ID = UUID.fromString("8e3c1f52-2b7d-4a49-9d6e-1f0b7c5a3d01");
    private static final UUID REACH_ID = UUID.fromString("8e3c1f52-2b7d-4a49-9d6e-1f0b7c5a3d02");
    private static final UUID BLOCK_REACH_ID = UUID.fromString("8e3c1f52-2b7d-4a49-9d6e-1f0b7c5a3d03");
    public static final UUID TIDAL_ID = UUID.fromString("8e3c1f52-2b7d-4a49-9d6e-1f0b7c5a3d04");
    private static final UUID HEFT_ID = UUID.fromString("8e3c1f52-2b7d-4a49-9d6e-1f0b7c5a3d05");

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(SpartanCompat.id("main"),
            () -> PROTOCOL, v -> PROTOCOL.equals(v) || NetworkRegistry.ABSENT.version().equals(v) || NetworkRegistry.ACCEPTVANILLA.equals(v),
            v -> PROTOCOL.equals(v) || NetworkRegistry.ABSENT.version().equals(v) || NetworkRegistry.ACCEPTVANILLA.equals(v));

    public static void commonSetup(FMLCommonSetupEvent event) {
        CHANNEL.registerMessage(0, BeamPayload.class, (msg, buf) -> {}, buf -> BeamPayload.INSTANCE, BeamPayload::handle);
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) return;
        ItemStack stack = event.getItemStack();
        if (CompatTraits.has(stack, SourceTraits.PIXIE_AFFINITY)) {
            Attribute pixie = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("botania", "pixie_spawn_chance"));
            if (pixie != null) event.addModifier(pixie, new AttributeModifier(PIXIE_ID, "Pixie affinity",
                    SourceTraits.PIXIE_AFFINITY.get().getMagnitude(), AttributeModifier.Operation.ADDITION));
        }
        if (CompatTraits.has(stack, SourceTraits.SHULKER_REACH)) {
            double add = SourceTraits.SHULKER_REACH.get().getMagnitude();
            event.addModifier(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_ID, "Shulker reach", add, AttributeModifier.Operation.ADDITION));
            event.addModifier(ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_ID, "Shulker reach", add, AttributeModifier.Operation.ADDITION));
        }
        if (CompatTraits.has(stack, SourceTraits.UNREALIUM_HEFT)) {
            event.addModifier(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(HEFT_ID, "Unreal heft",
                    -SourceTraits.UNREALIUM_HEFT.get().getMagnitude(), AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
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
        if (t == EntityType.SKELETON || t == EntityType.STRAY) return new ItemStack(Items.SKELETON_SKULL);
        if (t == EntityType.WITHER_SKELETON) return new ItemStack(Items.WITHER_SKELETON_SKULL);
        if (t == EntityType.ZOMBIE || t == EntityType.HUSK || t == EntityType.DROWNED || t == EntityType.ZOMBIE_VILLAGER)
            return new ItemStack(Items.ZOMBIE_HEAD);
        if (t == EntityType.CREEPER) return new ItemStack(Items.CREEPER_HEAD);
        if (t == EntityType.ENDER_DRAGON) return new ItemStack(Items.DRAGON_HEAD);
        if (t == EntityType.PIGLIN || t == EntityType.PIGLIN_BRUTE) return new ItemStack(Items.PIGLIN_HEAD);
        if (t == EntityType.ENDERMAN) {
            Item eh = ForgeRegistries.ITEMS.getValue(new ResourceLocation("enderio", "enderman_head"));
            return eh == null || eh == Items.AIR ? ItemStack.EMPTY : new ItemStack(eh);
        }
        if (victim instanceof Player p) {
            ItemStack s = new ItemStack(Items.PLAYER_HEAD);
            GameProfile profile = p.getGameProfile();
            s.getOrCreateTag().put("SkullOwner", NbtUtils.writeGameProfile(new CompoundTag(), profile));
            return s;
        }
        return ItemStack.EMPTY;
    }

    /** Poseidite: faster swings in rain or water (transient modifier while it applies). */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide() || !SourceTraits.TIDAL.isPresent()) return;
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) return;
        boolean want = player.isInWaterRainOrBubble() && CompatTraits.has(player.getMainHandItem(), SourceTraits.TIDAL);
        boolean has = speed.getModifier(TIDAL_ID) != null;
        if (want && !has) speed.addTransientModifier(new AttributeModifier(TIDAL_ID, "Tidal speed", TraitConfig.number("tidal_attack_speed"),
                AttributeModifier.Operation.MULTIPLY_BASE));
        else if (!want && has) speed.removeModifier(TIDAL_ID);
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

    // ---- Terra beam: server on entity hits, client sends a packet on empty swings, as Botania does ----
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player p = event.getEntity();
        if (!p.level().isClientSide() && ModList.get().isLoaded("botania"))
            BotaniaCompat.trySpawnBeam(p, p.getAttackStrengthScale(0));
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (ModList.get().isLoaded("botania") && SourceTraits.flag("terra_beam_enabled")
                && CompatTraits.has(event.getItemStack(), SourceTraits.TERRA_BEAM))
            CHANNEL.sendToServer(BeamPayload.INSTANCE);
    }

    public static final class BeamPayload {
        public static final BeamPayload INSTANCE = new BeamPayload();

        private BeamPayload() {}

        static void handle(BeamPayload msg, java.util.function.Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer player = c.getSender();
                if (player != null && ModList.get().isLoaded("botania"))
                    BotaniaCompat.trySpawnBeam(player, player.getAttackStrengthScale(0));
            });
            c.setPacketHandled(true);
        }

        @SuppressWarnings("unused")
        static void write(BeamPayload msg, FriendlyByteBuf buf) {}
    }
}
