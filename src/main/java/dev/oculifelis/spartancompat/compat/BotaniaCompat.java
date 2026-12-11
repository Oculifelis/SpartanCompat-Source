package dev.oculifelis.spartancompat.compat;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Botania behaviour for manasteel, elementium and terrasteel weapons. Only loaded when a mod with id "botania" is present.
 * This class holds no Botania types, so it loads with either flavour:
 * <ul>
 * <li>Vazkii's Botania ({@code vazkii.botania.*}): calls go through {@link BotaniaVazkii} / {@link BotaniaManaRepair}.
 *     Mana repair: 457+ mends any stack carrying its MANA_REPAIR component, so the weapons get that component; older
 *     builds (455 and before) have no such component, and there the weapons mend themselves each tick.</li>
 * <li>Botania Revived ({@code velrondevs.botania.*}): its own player tick mends everything in the item tag
 *     {@code botania:mana_repairable}, which our data fills (Vazkii's Botania has no such tag and nothing reads it).
 *     The Terra beam is reached by reflection.</li>
 * </ul>
 */
public final class BotaniaCompat {
    private BotaniaCompat() {}

    private static final ResourceLocation TERRABLADE_SOUND = ResourceLocation.fromNamespaceAndPath("botania", "terrablade");

    /** Vazkii's Botania is loaded. */
    public static final boolean VAZKII = classExists("vazkii.botania.api.mana.ManaItemHandler");
    /** Botania Revived (velrondevs packages) is loaded. */
    public static final boolean REVIVED = !VAZKII && classExists("velrondevs.botania.api.mana.ManaItemHandler");
    /** True when this Botania build has Vazkii's MANA_REPAIR data component (457 and later). */
    public static final boolean HAS_REPAIR_COMPONENT = VAZKII && classExists("vazkii.botania.common.component.ManaRepair");
    /** Vazkii's Botania without the component: our own player tick does the mending. */
    public static final boolean LEGACY_REPAIR = VAZKII && !HAS_REPAIR_COMPONENT;

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, BotaniaCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Mana per point of durability, as Botania's tools of the same metal; 0 = no mana repair. */
    static int manaPerDamage(String material) {
        return switch (material == null ? "" : material) {
            case "manasteel", "elementium" -> 60;
            case "terrasteel" -> 100;
            default -> 0;
        };
    }

    public static void modifyComponents(ModifyDefaultComponentsEvent event) {
        if (HAS_REPAIR_COMPONENT) BotaniaManaRepair.modifyComponents(event);
    }

    /** Older Vazkii Botania: mend one point per tick from the holder's mana. Only registered when {@link #LEGACY_REPAIR}. */
    public static void legacyRepairTick(PlayerTickEvent.Post event) {
        if (LEGACY_REPAIR) BotaniaVazkii.legacyRepairTick(event);
    }

    /** The Terra Blade's beam: at full swing strength, fire a burst with the Terra Blade's own lens behaviour. */
    public static boolean trySpawnBeam(Player player, float strength) {
        if (player.level().isClientSide() || strength < 1.0F || !SourceTraits.flag("terra_beam_enabled")) return false;
        ItemStack stack = player.getMainHandItem();
        if (!CompatTraits.has(stack, SourceTraits.TERRA_BEAM)) return false;
        Entity burst;
        if (VAZKII) burst = BotaniaVazkii.terraBurst(player);
        else if (REVIVED) burst = RevivedBeam.burst(player);
        else return false;
        if (burst == null) return false;
        player.level().addFreshEntity(burst);
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        // By id: the sound field was renamed between Botania builds (terraBlade -> TERRABLADE).
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(TERRABLADE_SOUND);
        if (sound != null) player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1, 1);
        return true;
    }

    /** Botania Revived's TerraBladeItem.getBurst(Player, ItemStack), looked up once. A failed lookup turns the beam off. */
    private static final class RevivedBeam {
        private static final String BLADE_CLASS = "velrondevs.botania.common.item.equipment.tool.terrasteel.TerraBladeItem";
        private static MethodHandle getBurst;
        private static Item blade;
        private static boolean failed;

        static synchronized Entity burst(Player player) {
            if (failed) return null;
            try {
                if (getBurst == null) {
                    // Revived names the item terra_sword; older ids kept as a fallback.
                    for (String id : new String[]{"terra_sword", "terra_blade"}) {
                        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("botania", id));
                        if (item != Items.AIR) {
                            blade = item;
                            break;
                        }
                    }
                    if (blade == null) throw new IllegalStateException("no botania:terra_sword item");
                    Class<?> cls = Class.forName(BLADE_CLASS, true, BotaniaCompat.class.getClassLoader());
                    Method m = cls.getMethod("getBurst", Player.class, ItemStack.class);
                    getBurst = MethodHandles.publicLookup().unreflect(m)
                            .asType(MethodType.methodType(Entity.class, Player.class, ItemStack.class));
                }
                return (Entity) getBurst.invokeExact(player, new ItemStack(blade));
            } catch (Throwable t) {
                failed = true;
                SpartanCompat.LOG.warn("Botania Revived Terra beam unavailable, turning it off: {}", t.toString());
                return null;
            }
        }
    }
}
