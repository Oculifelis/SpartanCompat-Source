package dev.oculifelis.spartancompat.selftest;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.CompatConfig;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Dev-only: with Twilight Forest, Forbidden Arcanus, Ice and Fire, Mekanism Tools, Create, SimpleOres, Auroral or Gany's Collection loaded, crafts every recipe and hits with traits. */
final class PartnerTest {
    private static final Set<String> MODULES = Set.of("twilightforest", "forbidden_arcanus", "iceandfire", "mekanismtools", "create", "simpleores", "auroral", "ganyscollection");
    private static float lastDamage;
    private static int checks;
    private static List<String> fails;
    private static ServerLevel level;
    private static int floorY;

    private PartnerTest() {}

    static int run(List<String> out, MinecraftServer server) {
        fails = out;
        checks = 0;
        level = server.overworld();
        List<String> materials = CompatItems.SETTINGS.values().stream().filter(m -> MODULES.contains(m.module()))
                .map(CompatConfig.Material::name).toList();
        if (materials.isEmpty()) return 0;
        registered(materials);
        recipes(server, materials);
        traits(materials);
        SpartanCompat.LOG.info("SELFTEST partner materials={} checks={}", materials, checks);
        return checks;
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) fails.add(what);
    }

    private static void registered(List<String> materials) {
        for (String m : materials) for (var type : CompatItems.TYPES) {
            String id = m + "_" + type.getKey();
            check(BuiltInRegistries.ITEM.containsKey(SpartanCompat.id(id)), "not registered: " + id);
        }
    }

    private static ItemStack pick(Ingredient ingredient) {
        var items = ingredient.items().map(h -> h.value()).toList();
        // prefer the partner's own item over anything else sharing a tag
        for (Item i : items) if (MODULES.contains(BuiltInRegistries.ITEM.getKey(i).getNamespace())) return new ItemStack(i);
        return items.isEmpty() ? ItemStack.EMPTY : new ItemStack(items.getFirst());
    }

    private static void recipes(MinecraftServer server, List<String> materials) {
        java.util.Set<String> made = new java.util.HashSet<>();
        int total = 0;
        for (var holder : server.getRecipeManager().getRecipes()) {
            Identifier id = holder.id().identifier();
            if (!id.getNamespace().equals(SpartanCompat.MOD_ID)) continue;
            String path = id.getPath();
            if (materials.stream().noneMatch(m -> path.startsWith(m + "_")) && !path.equals("blaze_pole")) continue;
            total++;
            ItemStack result = ItemStack.EMPTY;
            var recipe = holder.value();
            if (recipe instanceof SmithingTransformRecipe s) {
                var input = new SmithingRecipeInput(s.templateIngredient().map(PartnerTest::pick).orElse(ItemStack.EMPTY),
                        pick(s.baseIngredient()), s.additionIngredient().map(PartnerTest::pick).orElse(ItemStack.EMPTY));
                var found = server.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level);
                if (found.isPresent()) result = found.get().value().assemble(input);
            } else {
                int w, h;
                List<ItemStack> grid = new ArrayList<>();
                if (recipe instanceof ShapedRecipe s) {
                    w = s.getWidth();
                    h = s.getHeight();
                    for (Optional<Ingredient> i : s.getIngredients()) grid.add(i.map(PartnerTest::pick).orElse(ItemStack.EMPTY));
                } else if (recipe instanceof ShapelessRecipe s) {
                    w = 3;
                    h = 3;
                    for (Ingredient i : s.placementInfo().ingredients()) grid.add(pick(i));
                    while (grid.size() < 9) grid.add(ItemStack.EMPTY);
                } else {
                    check(false, "unexpected recipe class " + path + " " + recipe.getClass().getSimpleName());
                    continue;
                }
                var input = CraftingInput.of(w, h, grid);
                var found = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
                if (found.isPresent()) result = found.get().value().assemble(input);
            }
            String got = result.isEmpty() ? "nothing" : BuiltInRegistries.ITEM.getKey(result.getItem()).toString();
            String want = SpartanCompat.MOD_ID + ":" + (path.endsWith("_vial") ? path.substring(0, path.length() - 5) : path);
            check(got.equals(want), "craft " + path + " gave " + got);
            if (got.equals(want)) made.add(want.substring(want.indexOf(':') + 1));
        }
        for (String m : materials) for (var type : CompatItems.TYPES) {
            String id = m + "_" + type.getKey();
            check(made.contains(id), "no working recipe: " + id);
        }
        SpartanCompat.LOG.info("SELFTEST partner recipes={}", total);
    }

    private static Mob spawn(EntityType<?> type, double x, double z) {
        var e = type.create(level, EntitySpawnReason.COMMAND);
        if (!(e instanceof Mob mob)) throw new IllegalStateException("not a mob: " + type);
        mob.snapTo(x, floorY, z, 0, 0);
        mob.setNoAi(true);
        level.addFreshEntity(mob);
        return mob;
    }

    private static ItemStack weapon(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(SpartanCompat.id(id)));
    }

    /** One hit by a zombie holding the weapon on a fresh target; returns the target for the caller to inspect and discard. */
    private static Mob hit(String id, EntityType<?> type, boolean armored) {
        Mob target = spawn(type, 8.5, 9.5);
        if (armored) {
            target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(20);
            target.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        }
        Mob attacker = spawn(EntityTypes.ZOMBIE, 8.5, 7.5);
        attacker.setItemSlot(EquipmentSlot.MAINHAND, weapon(id));
        lastDamage = -1;
        capture = target;
        attacker.doHurtTarget(level, target);
        capture = null;
        attacker.discard();
        return target;
    }

    private static LivingEntity capture;

    private static float damage(String id, EntityType<?> type, boolean armored) {
        hit(id, type, armored).discard();
        return lastDamage;
    }

    private static void traits(List<String> materials) {
        level.getChunk(0, 0);
        floorY = 200;
        for (int dx = -6; dx <= 22; dx++) for (int dz = -6; dz <= 22; dz++)
            level.setBlockAndUpdate(new BlockPos(dx, floorY - 1, dz), Blocks.STONE.defaultBlockState());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingIncomingDamageEvent.class, e -> {
            if (e.getEntity() == capture) lastDamage = e.getAmount();
        });

        for (String id : List.of("fiery_longsword", "draco_arcanus_longsword", "fire_dragonsteel_longsword", "flamed_dragonbone_longsword")) {
            if (!materials.contains(id.replace("_longsword", ""))) continue;
            Mob t = hit(id, EntityTypes.PIG, false);
            check(t.getRemainingFireTicks() > 0, id + " did not set the target on fire");
            t.discard();
        }
        for (String id : List.of("ice_dragonsteel_longsword", "iced_dragonbone_longsword")) {
            if (!materials.contains(id.replace("_longsword", ""))) continue;
            Mob t = hit(id, EntityTypes.PIG, false);
            check(t.hasEffect(MobEffects.SLOWNESS) && t.hasEffect(MobEffects.MINING_FATIGUE), id + " did not slow");
            var frozen = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse("iceandfire:frozen"));
            check(frozen.isPresent() ? t.hasEffect(frozen.get()) : frozenByData(t), id + " did not apply the Ice and Fire freeze");
            t.discard();
        }
        if (materials.contains("knightmetal")) {
            float plain = damage("knightmetal_longsword", EntityTypes.PIG, false);
            float armored = damage("knightmetal_longsword", EntityTypes.PIG, true);
            SpartanCompat.LOG.info("SELFTEST knightmetal plain={} armored={}", plain, armored);
            check(plain > 0 && armored > plain, "knightmetal armor bonus: plain " + plain + " armored " + armored);
        }
        if (materials.contains("shocked_dragonbone")) {
            bane("flamed_dragonbone_longsword", "ice_dragon", true);
            bane("flamed_dragonbone_longsword", "fire_dragon", false);
            bane("iced_dragonbone_longsword", "fire_dragon", true);
            bane("iced_dragonbone_longsword", "ice_dragon", false);
            bane("shocked_dragonbone_longsword", "fire_dragon", true);
            bane("shocked_dragonbone_longsword", "ice_dragon", true);

            var area = new net.minecraft.world.phys.AABB(-6, floorY - 2, -6, 22, floorY + 40, 22);
            level.getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class, area).forEach(e -> e.discard());
            hit("shocked_dragonbone_longsword", EntityTypes.PIG, false).discard();
            // entities added this tick are looked up across all loaded entities, not by area
            boolean bolt = false;
            for (var e : level.getAllEntities()) if (e.entityTags().contains(CompatTraits.BOLT_TAG)) bolt = true;
            check(bolt, "shocked dragonbone called no lightning bolt");

            Mob other = spawn(EntityTypes.PIG, 10.5, 9.5);
            float before = other.getHealth();
            hit("lightning_dragonsteel_longsword", EntityTypes.PIG, false).discard();
            check(other.getHealth() < before, "lightning dragonsteel did not arc to a nearby mob");
            other.discard();
        }
        for (String m : materials) {
            for (var type : CompatItems.TYPES) {
                ItemStack stack = weapon(m + "_" + type.getKey());
                var unbreaking = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                        .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING);
                if (stack.isDamageableItem()) check(unbreaking.value().isSupportedItem(stack), m + "_" + type.getKey() + " cannot be enchanted");
            }
        }
        {
            var base = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("spartan_weaponry_unofficial:diamond_longsword")));
            var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            for (var key : List.of(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, net.minecraft.world.item.enchantment.Enchantments.LOOTING))
                SpartanCompat.LOG.info("SELFTEST enchant base {} {} supported={}", base.getItem(), key.identifier(), reg.getOrThrow(key).value().isSupportedItem(base));
        }
        for (String m : List.of("ironwood", "steeleaf")) {
            if (!materials.contains(m)) continue;
            var holder = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
            for (var type : CompatItems.TYPES) {
                ItemStack stack = weapon(m + "_" + type.getKey());
                holder.getInventory().setItem(0, stack);
                dev.oculifelis.spartancompat.content.CompatEvents.enchantCarried(holder);
                var enchants = stack.getEnchantments();
                SpartanCompat.LOG.info("SELFTEST enchant {}_{} {}", m, type.getKey(), enchants);
                if (!(m.equals("steeleaf") && type.getKey().equals("longbow")) && !(m.equals("ironwood") && type.getKey().equals("heavy_crossbow")))
                    check(!enchants.isEmpty(), m + "_" + type.getKey() + " got no built-in enchantment");
            }
            holder.getInventory().clearContent();
        }
        for (String m : List.of("fiery", "draco_arcanus")) {
            if (!materials.contains(m)) continue;
            check(weapon(m + "_longsword").has(DataComponents.DAMAGE_RESISTANT), m + " longsword is not fireproof");
        }
    }

    private static void bane(String id, String dragon, boolean bonus) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse("iceandfire:" + dragon));
        if (type.isEmpty()) {
            check(false, "no entity iceandfire:" + dragon);
            return;
        }
        float pig = damage(id, EntityTypes.PIG, false);
        float on = damage(id, type.get(), false);
        SpartanCompat.LOG.info("SELFTEST bane {} {} pig={} dragon={}", id, dragon, pig, on);
        check(bonus ? on > pig : Math.abs(on - pig) < 0.01f, id + " on " + dragon + ": pig " + pig + " dragon " + on);
    }
    private static boolean frozenByData(Object target) {
        try {
            var provider = Class.forName("com.github.alexthe666.iceandfire.entity.props.EntityDataProvider");
            var found = (java.util.Optional<?>) provider.getMethod("getCapability", net.minecraft.world.entity.Entity.class).invoke(null, target);
            var data = found.orElseThrow();
            var frozen = data.getClass().getField("frozenData").get(data);
            return frozen.getClass().getField("isFrozen").getBoolean(frozen);
        } catch (ReflectiveOperationException | java.util.NoSuchElementException e) {
            return false;
        }
    }
}
