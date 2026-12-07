package dev.oculifelis.spartancompat.gametest;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.config.TraitConfig;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.content.TwilightEnchantments;
import dev.oculifelis.spartancompat.effect.CompatEffects;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import dev.oculifelis.spartancompat.content.WeaponKind;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class ParityTests {
    private ParityTests() {}

    private static net.minecraft.nbt.CompoundTag shineriteData(ItemStack stack) {
        return stack.getOrCreateTag();
    }

    private static ItemStack craft(GameTestHelper h, int width, int height, ItemStack... stacks) {
        var input = grid(width, height, java.util.List.of(stacks));
        var level = h.getLevel();
        var match = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        return match.map(recipe -> recipe.assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "arena")
    public static void shineriteCraftingAndColor(GameTestHelper h) {
        if (!CompatItems.MATERIALS.containsKey("shinerite") || !net.minecraftforge.fml.ModList.get().isLoaded("jaams_shinerite")) {
            h.succeed();
            return;
        }
        var ingot = BuiltInRegistries.ITEM.get(new ResourceLocation("jaams_shinerite:shinerite_ingot"));
        var handle = BuiltInRegistries.ITEM.get(new ResourceLocation("spartanweaponry:handle"));
        var red = craft(h, 2, 1, new ItemStack(ingot), new ItemStack(Items.RED_DYE));
        var blue = craft(h, 2, 1, new ItemStack(ingot), new ItemStack(Items.BLUE_DYE));
        h.assertTrue(red.is(ingot) && blue.is(ingot), "Jaam's ingot dye recipes");
        int a = shineriteData(red).getInt("color"), b = shineriteData(blue).getInt("color");
        int mix = 0;
        for (int shift : new int[]{0, 8, 16}) mix |= (((a >> shift & 255) + (b >> shift & 255)) / 2) << shift;
        var e = ItemStack.EMPTY;
        var sword = craft(h, 3, 3, e, e, red, e, blue, e, new ItemStack(handle), e, e);
        h.assertTrue(sword.is(BuiltInRegistries.ITEM.get(SpartanCompat.id("shinerite_katana"))) && a != b
                && shineriteData(sword).getInt("color") == mix, "katana inherits the mixed ingot color");
        sword.setDamageValue(19);
        var dyed = craft(h, 2, 1, sword, new ItemStack(Items.GREEN_DYE));
        h.assertTrue(dyed.is(sword.getItem()) && dyed.getDamageValue() == 19 && shineriteData(dyed).getInt("color") != mix, "dyeing preserves wear");
        var coated = craft(h, 2, 1, dyed, new ItemStack(Items.HONEYCOMB));
        h.assertTrue(coated.is(sword.getItem()) && craft(h, 2, 1, coated, new ItemStack(Items.YELLOW_DYE)).isEmpty(), "coating protects dye");
        var pot = net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.LINGERING_POTION), net.minecraft.world.item.alchemy.Potions.POISON);
        var water = net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.WATER);
        var washed = craft(h, 2, 1, dyed, water);
        h.assertTrue(washed.is(sword.getItem()) && !shineriteData(washed).contains("color"), "water removes dye");
        var imbued = craft(h, 2, 1, washed, pot);
        h.assertTrue(imbued.is(sword.getItem()) && shineriteData(imbued).getInt("ImbuedUses") > 0, "lingering potion imbues cleaned weapon");
        var bow = new ItemStack(BuiltInRegistries.ITEM.get(SpartanCompat.id("shinerite_longbow")));
        var charged = craft(h, 2, 1, bow, pot);
        charged.enchant(BuiltInRegistries.ENCHANTMENT.get(new ResourceLocation("jaams_shinerite:lightbringer")), 1);
        var owner = net.minecraftforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ShineriteTest"));
        owner.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        owner.setPos(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        owner.getInventory().add(new ItemStack(Items.ARROW, 3));
        var target = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 4));
        owner.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, charged);
        owner.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        int uses = shineriteData(charged).getInt("ImbuedUses");
        charged.getItem().releaseUsing(charged, h.getLevel(), owner, charged.getUseDuration() - 80);
        var shots = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class,
                owner.getBoundingBox().inflate(4), shot -> shot.getOwner() == owner);
        h.assertTrue(shots.size() == 1, "Spartan longbow fired one arrow");
        var arrow = shots.get(0);
        h.assertTrue(uses > 0 && shineriteData(charged).getInt("ImbuedUses") < uses, "offhand longbow spends a potion charge");
        owner.stopUsingItem();
        owner.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
        arrow.setPos(target.getX() - 1.5, target.getY() + 0.65, target.getZ());
        arrow.setDeltaMovement(2.5, 0, 0);
        arrow.tick();
        h.assertTrue(target.hasEffect(MobEffects.POISON), "shot retains imbuement after the bow leaves the hand");
        h.assertTrue(target.hasEffect(MobEffects.GLOWING), "Lightbringer applies on a projectile hit after switching hands");
        target.removeEffect(MobEffects.POISON);
        var knife = craft(h, 2, 1, new ItemStack(BuiltInRegistries.ITEM.get(SpartanCompat.id("shinerite_throwing_knife"))), pot);
        var thrown = new ThrownProbe(owner, knife);
        int knifeUses = shineriteData(knife).getInt("ImbuedUses");
        target.invulnerableTime = 0;
        thrown.setPos(target.getX() - 1.5, target.getY() + 0.65, target.getZ());
        thrown.setDeltaMovement(2.5, 0, 0);
        h.getLevel().addFreshEntity(thrown);
        thrown.tick();
        h.assertTrue(target.hasEffect(MobEffects.POISON) && shineriteData(thrown.getWeaponItem()).getInt("ImbuedUses") < knifeUses,
                "recoverable thrown weapon applies poison and spends a charge");
        h.succeed();
    }

    private static final class ThrownProbe extends com.oblivioussp.spartanweaponry.entity.projectile.ThrowingWeaponEntity {
        ThrownProbe(net.minecraft.world.entity.LivingEntity owner, ItemStack stack) {
            super(com.oblivioussp.spartanweaponry.init.ModEntities.THROWING_WEAPON.get(), owner, owner.level());
            setWeapon(stack);
            setBaseDamage(4);
        }

        void strike(net.minecraft.world.entity.LivingEntity target) {
            super.onHitEntity(new net.minecraft.world.phys.EntityHitResult(target));
        }
    }

    @GameTest(template = "arena")
    public static void thrownNeptuniumDamage(GameTestHelper h) {
        if (!CompatItems.MATERIALS.containsKey("neptunium")) { h.succeed(); return; }
        var owner = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
        var dry = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 2));
        var wet = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 4));
        for (var target : new net.minecraft.world.entity.LivingEntity[]{dry, wet}) {
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            target.setNoGravity(true);
        }
        h.setBlock(new BlockPos(4, 2, 4), net.minecraft.world.level.block.Blocks.WATER);
        h.setBlock(new BlockPos(4, 3, 4), net.minecraft.world.level.block.Blocks.WATER);
        h.runAfterDelay(5, () -> {
            h.assertTrue(wet.isEyeInFluid(net.minecraft.tags.FluidTags.WATER), "Thrown test victim's eyes are dry");
            var knife = BuiltInRegistries.ITEM.get(SpartanCompat.id("neptunium_throwing_knife"));
            new ThrownProbe(owner, new ItemStack(knife)).strike(dry);
            new ThrownProbe(owner, new ItemStack(knife)).strike(wet);
            float dryDamage = 100 - dry.getHealth(), wetDamage = 100 - wet.getHealth();
            h.assertTrue(dryDamage > 0 && Math.abs(wetDamage - dryDamage * 1.5f) < 0.001f,
                    "Actual thrown damage: dry=" + dryDamage + ", wet=" + wetDamage);
            h.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void rangedTraitsUseFiringMaterial(GameTestHelper h) {
        var material = CompatItems.MATERIALS.get("necromium");
        if (material == null) { h.succeed(); return; }
        var attacker = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
        var target = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 2));
        var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), attacker);
        CompatTraits.NUMBING.get().getRangedCallback().orElseThrow().onProjectileSpawn(material, arrow);
        attacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        target.hurt(h.getLevel().damageSources().arrow(arrow, attacker), 4);
        var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(slow != null && slow.getAmplifier() == 1 && slow.getDuration() == 120,
                "Ranged trait lost after switching the held weapon");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void enchantmentPackages(GameTestHelper h) {
        for (String material : new String[]{"ironwood", "steeleaf"}) {
            if (!CompatItems.MATERIALS.containsKey(material)) continue;
            var keys = material.equals("ironwood")
                    ? new String[]{"minecraft:knockback", "minecraft:fortune", "spartanweaponry:propel", "minecraft:punch"}
                    : new String[]{"minecraft:looting", "minecraft:efficiency", "spartanweaponry:lucky_throw", "minecraft:quick_charge"};
            for (WeaponKind type : WeaponKind.values()) {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(SpartanCompat.id(CompatItems.itemId(material, type))));
                TwilightEnchantments.initialize(stack);
                int supported = 0;
                for (String key : keys) {
                    var enchantment = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(key));
                    h.assertTrue(enchantment != null, "missing enchantment " + key);
                    if (!enchantment.canEnchant(stack)) continue;
                    supported++;
                    h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack) == (material.equals("ironwood") ? 1 : 2),
                            material + " " + type + " missing " + key);
                }
                boolean noApplicableEnchantment = material.equals("ironwood") && type == WeaponKind.HEAVY_CROSSBOW
                        || material.equals("steeleaf") && type == WeaponKind.LONGBOW;
                h.assertTrue(supported > 0 || noApplicableEnchantment, "No package enchantment supports " + material + " " + type);
                EnchantmentHelper.setEnchantments(java.util.Map.of(), stack);
                TwilightEnchantments.initialize(stack);
                h.assertTrue(EnchantmentHelper.getEnchantments(stack).isEmpty(), "Grindstone removal did not persist");
            }
        }
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void universalCallbacksAndCataclysm(GameTestHelper h) {
        var attacker = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 2, 2));
        var target = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 2, 2));
        var material = CompatItems.MATERIALS.values().iterator().next();
        var source = h.getLevel().damageSources().mobAttack(attacker);
        for (var trait : new com.oblivioussp.spartanweaponry.api.trait.WeaponTrait[]{
                CompatTraits.NUMBING.get(), CompatTraits.IGNITE.get(), CompatTraits.ARMORED_DAMAGE_BONUS.get(),
                CompatTraits.BLAZING_BRAND.get(), CompatTraits.ACCURSED_RAGE.get(), CompatTraits.MECHA_SMITE.get(), CompatTraits.MECHA_PULSE.get()}) {
            h.assertTrue(trait.isMeleeTrait() && trait.isRangedTrait() && trait.isThrowingTrait(), trait + " not universal");
        }
        CompatTraits.NUMBING.get().getMeleeCallback().orElseThrow().onHitEntity(material, ItemStack.EMPTY, target, attacker, null);
        var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(slow != null && slow.getAmplifier() == 1 && slow.getDuration() == 120, "Slowness II / 120 ticks missing");
        var brand = CompatTraits.BLAZING_BRAND.get().getMeleeCallback().orElseThrow();
        attacker.getRandom().setSeed(0); // first roll is below 0.75
        attacker.setHealth(5);
        brand.modifyDamageDealt(material, 5, source, attacker, target);
        var effect = target.getEffect(CompatEffects.BLAZING_BRAND.get());
        h.assertTrue(effect != null && effect.getDuration() == 240 && effect.getAmplifier() == 0, "Brand default differs from checked source");
        h.assertTrue(Math.abs(attacker.getHealth() - 6.25f) < 0.001, "Brand healing is not per stack");
        double attackBeforeRage = attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        var rage = CompatTraits.ACCURSED_RAGE.get().getMeleeCallback().orElseThrow();
        attacker.getRandom().setSeed(4096); // first roll is below 0.66
        float rageDamage = rage.modifyDamageDealt(material, 5, source, attacker, target);
        h.assertTrue(attacker.hasEffect(CompatEffects.ACCURSED_RAGE.get()) && rageDamage == 6, "Rage did not add weapon-specific damage");
        h.assertTrue(attacker.getEffect(CompatEffects.ACCURSED_RAGE.get()).getDuration() == 110, "Rage duration");
        h.assertTrue(attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) == attackBeforeRage, "Rage affects unrelated weapons");
        // Zombies resist regeneration; use a living animal to verify all Smite effects.
        var living = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 4));
        var victim = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 4));
        living.setHealth(2);
        living.getRandom().setSeed(2);
        CompatTraits.MECHA_SMITE.get().getMeleeCallback().orElseThrow().onHitEntity(material, ItemStack.EMPTY, victim, living, null);
        h.assertTrue(victim.getEffect(MobEffects.WITHER).getAmplifier() == 1 && victim.getEffect(MobEffects.WITHER).getDuration() == 100, "Smite Wither II / 100 ticks");
        h.assertTrue(victim.getRemainingFireTicks() == 100, "Smite fire is not five seconds");
        var regen = living.getEffect(MobEffects.REGENERATION);
        h.assertTrue(regen != null && regen.getAmplifier() == 1 && regen.getDuration() == 100, "Smite regeneration chance/duration/amplifier");
        CompatTraits.IGNITE.get().getMeleeCallback().orElseThrow().onHitEntity(material, ItemStack.EMPTY, victim, living, null);
        h.assertTrue(victim.getRemainingFireTicks() == 300, "Fiery ignition is not fifteen seconds");
        var pulse = CompatTraits.MECHA_PULSE.get().getMeleeCallback().orElseThrow();
        for (int i = 0; i < 9; i++) {
            attacker.getRandom().setSeed(0);
            h.assertTrue(pulse.modifyDamageDealt(material, 5, source, attacker, target) == 5, "Pulse fired before ten charges");
        }
        h.assertTrue(attacker.getEffect(CompatEffects.PULSE_CHARGE.get()).getAmplifier() == 8, "Charge amplifier");
        attacker.getRandom().setSeed(0);
        h.assertTrue(pulse.modifyDamageDealt(material, 5, source, attacker, target) == 9, "Pulse damage");
        h.assertTrue(attacker.hasEffect(CompatEffects.PULSE_COOLDOWN.get()) && !attacker.hasEffect(CompatEffects.PULSE_CHARGE.get()), "Pulse reset and cooldown");
        h.assertTrue(attacker.getEffect(CompatEffects.PULSE_COOLDOWN.get()).getDuration() == TraitConfig.integer("mecha_pulse_cooldown_ticks"), "Pulse cooldown length");
        h.assertTrue(pulse.modifyDamageDealt(material, 5, source, attacker, target) == 5 && !attacker.hasEffect(CompatEffects.PULSE_CHARGE.get()), "Pulse charged during cooldown");
        var stun = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("cataclysm", "stun"));
        h.assertTrue(stun != null ? target.hasEffect(stun) : target.hasEffect(CompatEffects.STUN.get()), "Pulse stun missing");
        h.succeed();
    }

    private static TransientCraftingContainer grid(int w, int hgt, java.util.List<ItemStack> stacks) {
        var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                return true;
            }
        };
        var grid = new TransientCraftingContainer(menu, w, hgt);
        for (int i = 0; i < stacks.size() && i < w * hgt; i++) grid.setItem(i, stacks.get(i));
        return grid;
    }

    /** Rarity, explosion immunity, Cataclysm templates, smelting and the Mecha Smite switches. */
    @GameTest(template = "arena")
    public static void cataclysmExtras(GameTestHelper h) {
        var level = h.getLevel();
        boolean cataclysm = net.minecraftforge.fml.ModList.get().isLoaded("cataclysm");
        if (CompatItems.MATERIALS.containsKey("fiery"))
            h.assertTrue(new ItemStack(BuiltInRegistries.ITEM.get(SpartanCompat.id("fiery_dagger"))).getRarity() == net.minecraft.world.item.Rarity.UNCOMMON, "Fiery rarity");
        for (String mat : new String[]{"ignitium", "cursium", "witherite"}) {
            if (!CompatItems.MATERIALS.containsKey(mat)) continue;
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(SpartanCompat.id(mat + "_dagger")));
            h.assertTrue(stack.getRarity() == net.minecraft.world.item.Rarity.EPIC, mat + " is not Epic");
            var immune = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation("cataclysm", "explosion_immune_item"));
            h.assertTrue(stack.is(immune), mat + " weapons are not explosion immune");
        }
        for (String mat : new String[]{"ignitium", "cursium"}) {
            if (!cataclysm || !CompatItems.MATERIALS.containsKey(mat)) continue;
            var recipe = (SmithingTransformRecipe) level.getRecipeManager().byKey(SpartanCompat.id(mat + "_dagger")).orElseThrow();
            var template = BuiltInRegistries.ITEM.get(new ResourceLocation("cataclysm", mat + "_upgrade_smithing_template"));
            h.assertTrue(recipe.isTemplateIngredient(new ItemStack(template)), mat + " template");
            h.assertFalse(recipe.isTemplateIngredient(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)), mat + " takes a netherite template");
        }
        int cooked = 0;
        for (var recipe : level.getRecipeManager().getRecipes()) {
            if (!recipe.getId().getNamespace().equals(SpartanCompat.MOD_ID)
                    || !(recipe instanceof net.minecraft.world.item.crafting.AbstractCookingRecipe cooking)) continue;
            var input = new SimpleContainer(cooking.getIngredients().get(0).getItems()[0].copy());
            h.assertTrue(cooking.matches(input, level) && !cooking.assemble(input, level.registryAccess()).isEmpty(), recipe.getId() + " does not smelt");
            if (!recipe.getId().getPath().startsWith("horizonite_")) cooked++;
        }
        if (cataclysm && CompatItems.MATERIALS.containsKey("black_steel")) h.assertTrue(cooked == 6, "Expected six smelting recipes, got " + cooked);

        var material = CompatItems.MATERIALS.values().iterator().next();
        var smite = CompatTraits.MECHA_SMITE.get().getMeleeCallback().orElseThrow();
        var living = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
        var victim = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 2));
        var restore = java.util.Map.<ResourceLocation, com.google.gson.JsonElement>of(new ResourceLocation("spartan_compat_gametest", "override_test"),
                com.google.gson.JsonParser.parseString("{\"mecha_pulse_cooldown_ticks\": 801}"));
        try {
            TraitConfig.applyDatapacks(java.util.Map.of(new ResourceLocation("t", "smite"), com.google.gson.JsonParser.parseString(
                    "{\"mecha_smite_regen_uses_fraction\": 0, \"mecha_smite_regen_health\": 3, \"mecha_smite_regen_chance\": 1,"
                    + " \"mecha_smite_chance\": 1, \"mecha_smite_wither_ticks\": 0, \"mecha_smite_fire_seconds\": 0, \"cataclysm_sounds_enabled\": 0}")));
            living.setHealth(4); // below half of 10, above the fixed 3
            smite.onHitEntity(material, ItemStack.EMPTY, victim, living, null);
            h.assertFalse(living.hasEffect(MobEffects.REGENERATION), "Fixed regen threshold ignored");
            h.assertFalse(victim.hasEffect(MobEffects.WITHER) || victim.getRemainingFireTicks() > 0, "Zero wither or fire length still applied");
            living.setHealth(2);
            smite.onHitEntity(material, ItemStack.EMPTY, victim, living, null);
            h.assertTrue(living.hasEffect(MobEffects.REGENERATION), "Fixed regen threshold did not heal");
        } finally {
            TraitConfig.applyDatapacks(restore);
        }
        h.succeed();
    }

    /** Resolve ingredients, match a filled grid and assemble every loaded weapon recipe. */
    @GameTest(template = "arena")
    public static void craftEveryLoadedRecipe(GameTestHelper h) {
        var level = h.getLevel();
        int checked = 0;
        var shadowed = new java.util.ArrayList<String>();
        for (var recipe : level.getRecipeManager().getRecipes()) {
            if (!recipe.getId().getNamespace().equals(SpartanCompat.MOD_ID)) continue;
            var id = recipe.getId();
            var ingredients = recipe.getIngredients();
            var stacks = ingredients.stream().map(i -> i.isEmpty() ? ItemStack.EMPTY : i.getItems()[0].copy()).toList();
            ItemStack result;
            if (recipe instanceof ShapedRecipe shaped) {
                var input = grid(shaped.getWidth(), shaped.getHeight(), stacks);
                h.assertTrue(shaped.matches(input, level), id + " shaped match failed");
                var winner = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
                if (winner.isPresent() && !winner.get().getId().equals(id)) shadowed.add(id + " (taken by " + winner.get().getId() + ")");
                result = shaped.assemble(input, level.registryAccess());
            } else if (recipe instanceof ShapelessRecipe shapeless) {
                var input = grid(3, 3, stacks);
                h.assertTrue(shapeless.matches(input, level), id + " shapeless match failed");
                result = shapeless.assemble(input, level.registryAccess());
            } else if (recipe instanceof SmithingTransformRecipe smithing) {
                ItemStack template = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(smithing::isTemplateIngredient).findFirst().orElseThrow();
                ItemStack base = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(smithing::isBaseIngredient).findFirst().orElseThrow();
                ItemStack addition = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(smithing::isAdditionIngredient).findFirst().orElseThrow();
                base.setHoverName(net.minecraft.network.chat.Component.literal("Tempered"));
                var input = new SimpleContainer(template, base, addition);
                h.assertTrue(smithing.matches(input, level), id + " smithing match failed");
                result = smithing.assemble(input, level.registryAccess());
                h.assertTrue(result.getHoverName().getString().equals("Tempered"), id + " lost the base weapon name");
            } else continue;
            h.assertTrue(!result.isEmpty() && result.getItem() == recipe.getResultItem(level.registryAccess()).getItem(), id + " assemble failed");
            checked++;
        }
        SpartanCompat.LOG.info("[test] matched and assembled {} recipes", checked);
        h.assertTrue(shadowed.isEmpty(), shadowed.size() + " recipes are taken by another recipe with the same grid: " + shadowed);
        h.succeed();
    }
}
