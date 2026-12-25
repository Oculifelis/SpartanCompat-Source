package dev.oculifelis.spartancompat.content;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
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
 * Bountiful. Works on what the mob's loot table rolled, so cargo, saddles, worn gear and a player's
 * inventory never come twice.
 */
public final class ExtraDropsModifier extends LootModifier {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, SpartanCompat.MOD_ID);
    public static final MapCodec<ExtraDropsModifier> CODEC =
            RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ExtraDropsModifier::new));

    static {
        SERIALIZERS.register("extra_drops", () -> CODEC);
    }

    public ExtraDropsModifier(Optional<Holder<LootItemCondition>> condition, int priority) {
        super(condition, priority);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim) || victim instanceof Player) return loot;
        if (!(context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity killer)) return loot;
        ItemStack weapon = killer.getMainHandItem();
        boolean bountiful = CompatTraits.has(weapon, CompatTraits.BOUNTIFUL);
        if (!bountiful) return loot;
        float chance = CompatTraits.BOUNTIFUL.get().getMagnitude();
        ObjectArrayList<ItemStack> extra = new ObjectArrayList<>();
        for (ItemStack stack : loot) {
            if (context.getRandom().nextFloat() < chance) extra.add(stack.copy());
        }
        loot.addAll(extra);
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
