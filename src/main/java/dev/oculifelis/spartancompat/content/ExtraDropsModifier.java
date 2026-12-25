package dev.oculifelis.spartancompat.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.trait.AddonTraits;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Bountiful and Double Drops. Works on what the mob's loot table rolled, so cargo, saddles, worn gear and a player's
 * inventory never come twice.
 */
public final class ExtraDropsModifier extends LootModifier {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, SpartanCompat.MOD_ID);
    public static final Codec<ExtraDropsModifier> CODEC =
            RecordCodecBuilder.create(i -> codecStart(i).apply(i, ExtraDropsModifier::new));

    static {
        SERIALIZERS.register("extra_drops", () -> CODEC);
    }

    public ExtraDropsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim) || victim instanceof Player) return loot;
        if (!(context.getParamOrNull(LootContextParams.KILLER_ENTITY) instanceof LivingEntity killer)) return loot;
        ItemStack weapon = killer.getMainHandItem();
        boolean bountiful = CompatTraits.has(weapon, CompatTraits.BOUNTIFUL);
        boolean twice = CompatTraits.has(weapon, AddonTraits.DOUBLE_DROPS) && !victim.getType().is(AddonTraits.NO_DOUBLE_DROPS);
        if (!bountiful && !twice) return loot;
        float chance = bountiful ? CompatTraits.BOUNTIFUL.get().getMagnitude() : 0;
        ObjectArrayList<ItemStack> extra = new ObjectArrayList<>();
        for (ItemStack stack : loot) {
            if (bountiful && context.getRandom().nextFloat() < chance) extra.add(stack.copy());
            if (twice && !stack.is(AddonTraits.NO_DOUBLE_ITEMS)) extra.add(stack.copy());
        }
        loot.addAll(extra);
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
