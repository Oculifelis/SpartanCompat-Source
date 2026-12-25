package dev.oculifelis.spartancompat.content;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Bountiful and Double Drops. Works on what the mob's loot table rolled, so cargo, saddles, worn gear and a player's
 * inventory never come twice.
 */
public final class ExtraDropsModifier extends LootModifier {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, SpartanCompat.MOD_ID);
    public static final MapCodec<ExtraDropsModifier> CODEC =
            RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ExtraDropsModifier::new));
    private static final TagKey<EntityType<?>> NO_DOUBLE_DROPS = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("aether", "no_skyroot_double_drops"));

    static {
        SERIALIZERS.register("extra_drops", () -> CODEC);
    }

    public ExtraDropsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim) || victim instanceof Player) return loot;
        if (!(context.getParamOrNull(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity killer)) return loot;
        ItemStack weapon = killer.getMainHandItem();
        boolean bountiful = CompatTraits.has(weapon, CompatTraits.BOUNTIFUL);
        boolean twice = CompatTraits.has(weapon, CompatTraits.DOUBLE_DROPS) && !victim.getType().is(NO_DOUBLE_DROPS);
        if (!bountiful && !twice) return loot;
        float chance = bountiful ? CompatTraits.BOUNTIFUL.get().getMagnitude() : 0;
        ObjectArrayList<ItemStack> extra = new ObjectArrayList<>();
        for (ItemStack stack : loot) {
            if (bountiful && context.getRandom().nextFloat() < chance) extra.add(stack.copy());
            if (twice) extra.add(stack.copy());
        }
        loot.addAll(extra);
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
