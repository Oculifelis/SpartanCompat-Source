package dev.oculifelis.spartancompat.content;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.util.WeaponFactory;

/** Builds one Spartan weapon of every type for each material whose module is active. Ids are material_type. */
public final class CompatItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpartanCompat.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SpartanCompat.MOD_ID);

    public static final DeferredItem<Item> BLAZE_POLE = ITEMS.registerItem("blaze_pole", Item::new);

    /** The 24 weapon types, in the base mod's order. */
    public static final List<Map.Entry<String, WeaponFactory.WeaponFunction<?>>> TYPES = List.of(
            Map.entry("dagger", WeaponFactory.DAGGER),
            Map.entry("parrying_dagger", WeaponFactory.PARRYING_DAGGER),
            Map.entry("longsword", WeaponFactory.LONGSWORD),
            Map.entry("katana", WeaponFactory.KATANA),
            Map.entry("saber", WeaponFactory.SABER),
            Map.entry("rapier", WeaponFactory.RAPIER),
            Map.entry("greatsword", WeaponFactory.GREATSWORD),
            Map.entry("battle_hammer", WeaponFactory.BATTLE_HAMMER),
            Map.entry("warhammer", WeaponFactory.WARHAMMER),
            Map.entry("spear", WeaponFactory.SPEAR),
            Map.entry("halberd", WeaponFactory.HALBERD),
            Map.entry("pike", WeaponFactory.PIKE),
            Map.entry("lance", WeaponFactory.LANCE),
            Map.entry("longbow", WeaponFactory.LONGBOW),
            Map.entry("heavy_crossbow", WeaponFactory.HEAVY_CROSSBOW),
            Map.entry("throwing_knife", WeaponFactory.THROWING_KNIFE),
            Map.entry("tomahawk", WeaponFactory.TOMAHAWK),
            Map.entry("javelin", WeaponFactory.JAVELIN),
            Map.entry("boomerang", WeaponFactory.BOOMERANG),
            Map.entry("battleaxe", WeaponFactory.BATTLEAXE),
            Map.entry("flanged_mace", WeaponFactory.FLANGED_MACE),
            Map.entry("glaive", WeaponFactory.GLAIVE),
            Map.entry("quarterstaff", WeaponFactory.QUARTERSTAFF),
            Map.entry("scythe", WeaponFactory.SCYTHE));

    /** Built materials by name, for the active modules only. */
    public static final Map<String, WeaponMaterial> MATERIALS = new LinkedHashMap<>();
    /** Settings of each built material, by name. */
    public static final Map<String, CompatConfig.Material> SETTINGS = new LinkedHashMap<>();
    /** Every registered weapon, in registration order. */
    public static final List<DeferredItem<Item>> WEAPONS = new ArrayList<>();
    /** Material name of each registered weapon id path. */
    public static final Map<String, String> MATERIAL_OF = new LinkedHashMap<>();

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("weapons", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.spartan_compat"))
            .icon(() -> WEAPONS.isEmpty() ? new ItemStack(Items.IRON_SWORD) : new ItemStack(WEAPONS.getFirst().get()))
            .build());

    private CompatItems() {}

    /** A material that mines like the tool tier named in its settings. */
    private static final class CompatMaterial extends WeaponMaterial {
        private final TagKey<Block> incorrect;

        CompatMaterial(CompatConfig.Material m) {
            super(m.name(), SpartanCompat.MOD_ID, m.primaryColour(), m.secondaryColour(), m.durability(), m.speed(),
                    m.damage(), m.enchantability(),
                    TagKey.create(Registries.ITEM, SpartanCompat.id("repair/" + m.name())),
                    TagKey.create(WeaponTraits.REGISTRY_KEY, SpartanCompat.id("materials/" + m.name())));
            this.incorrect = TagKey.create(Registries.BLOCK, Identifier.parse(m.incorrectFor()));
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return incorrect;
        }
    }

    public static void register(IEventBus modBus) {
        for (CompatConfig.Material m : CompatConfig.materials()) {
            CompatConfig.Module module = CompatConfig.module(m.module());
            if (module == null || !module.active() || !m.enabled()) continue;
            WeaponMaterial material = new CompatMaterial(m);
            MATERIALS.put(m.name(), material);
            SETTINGS.put(m.name(), m);
            for (var type : TYPES) {
                String id = m.name() + "_" + type.getKey();
                WeaponFactory.WeaponFunction<?> fn = type.getValue();
                boolean fireproof = m.fireproof();
                WEAPONS.add(ITEMS.registerItem(id, props -> (Item) fn.create(material, fireproof ? props.fireResistant() : props)));
                MATERIAL_OF.put(id, m.name());
            }
        }
        SpartanCompat.LOG.info("Registering {} weapons for {} materials", WEAPONS.size(), MATERIALS.size());
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    public static List<DeferredItem<Item>> weapons() {
        return Collections.unmodifiableList(WEAPONS);
    }

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == TAB.getKey()) {
            for (DeferredItem<Item> item : WEAPONS) event.accept(item.get());
            if (MATERIALS.containsKey("fiery")) event.accept(BLAZE_POLE.get());
        }
    }
}
