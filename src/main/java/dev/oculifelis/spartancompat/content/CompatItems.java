package dev.oculifelis.spartancompat.content;

import com.oblivioussp.spartanweaponry.api.WeaponMaterial;
import com.oblivioussp.spartanweaponry.api.trait.WeaponTrait;
import com.oblivioussp.spartanweaponry.api.WeaponTraits;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Builds one Spartan weapon of every type for each material whose module is active. Ids are <material>_<type>. */
public final class CompatItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SpartanCompat.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SpartanCompat.MOD_ID);

    public static final RegistryObject<Item> BLAZE_POLE = ITEMS.register("blaze_pole", () -> new Item(new Item.Properties()));

    /** Built materials by name, for the active modules only. */
    public static final Map<String, WeaponMaterial> MATERIALS = new LinkedHashMap<>();
    /** Settings of each built material, by name. */
    public static final Map<String, CompatConfig.Material> SETTINGS = new LinkedHashMap<>();
    /** Every registered weapon, in registration order. */
    public static final List<RegistryObject<Item>> WEAPONS = new ArrayList<>();
    /** Material name of each registered weapon id path. */
    public static final Map<String, String> MATERIAL_OF = new LinkedHashMap<>();
    /** Weapon kind of each registered weapon id path. */
    public static final Map<String, WeaponKind> KIND_OF = new LinkedHashMap<>();

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("weapons", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.spartan_compat"))
            .icon(() -> WEAPONS.isEmpty() ? new ItemStack(Items.IRON_SWORD) : new ItemStack(WEAPONS.get(0).get()))
            .build());

    private CompatItems() {}

    public static String itemId(String material, WeaponKind kind) {
        return material + "_" + kind.id();
    }

    public static void register(IEventBus modBus) {
        for (CompatConfig.Material m : CompatConfig.materials()) {
            CompatConfig.Module module = CompatConfig.module(m.module());
            if (module == null || !module.active() || !m.enabled()) continue;
            TagKey<Item> repair = TagKey.create(Registries.ITEM, SpartanCompat.id("repair/" + m.name()));
            TagKey<WeaponTrait> traits = TagKey.create(WeaponTraits.REGISTRY_KEY, SpartanCompat.id("materials/" + m.name()));
            WeaponMaterial material = new WeaponMaterial(m.name(), SpartanCompat.MOD_ID, m.primaryColour(), m.secondaryColour(),
                    m.durability(), m.speed(), m.damage(), m.enchantability(), repair, traits);
            MATERIALS.put(m.name(), material);
            SETTINGS.put(m.name(), m);
            for (WeaponKind kind : WeaponKind.values()) {
                String id = itemId(m.name(), kind);
                WEAPONS.add(ITEMS.register(id, () -> kind.factory().create(material, properties(m))));
                MATERIAL_OF.put(id, m.name());
                KIND_OF.put(id, kind);
            }
        }
        SpartanCompat.LOG.info("Registering {} weapons for {} materials", WEAPONS.size(), MATERIALS.size());
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    private static Item.Properties properties(CompatConfig.Material m) {
        Item.Properties p = new Item.Properties();
        if (m.fireproof()) p.fireResistant();
        if (m.rarity() != null) p.rarity(Rarity.valueOf(m.rarity().toUpperCase(java.util.Locale.ROOT)));
        return p;
    }

    public static List<RegistryObject<Item>> weapons() {
        return Collections.unmodifiableList(WEAPONS);
    }

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == TAB.getKey()) {
            for (RegistryObject<Item> item : WEAPONS) event.accept(item.get());
            if (MATERIALS.containsKey("fiery")) event.accept(BLAZE_POLE.get());
        }
    }
}
