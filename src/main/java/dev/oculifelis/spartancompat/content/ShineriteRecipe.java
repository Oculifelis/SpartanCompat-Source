package dev.oculifelis.spartancompat.content;

import com.mojang.serialization.MapCodec;
import dev.oculifelis.spartancompat.SpartanCompat;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The stained ingots can occupy any cell in a Spartan pattern, including its mirrored form. */
public final class ShineriteRecipe extends ShapedRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SpartanCompat.MOD_ID);
    private static final Supplier<Serializer> SERIALIZER = SERIALIZERS.register("shinerite_weapon", Serializer::new);
    private static final TagKey<Item> INGOTS = TagKey.create(Registries.ITEM, SpartanCompat.id("repair/shinerite"));
    private static final List<String> IMBUEMENT = List.of("ImbuedEffects", "ImbuedUses", "MaxImbuedUses", "ImbuedColor");

    private ShineriteRecipe(ShapedRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(RegistryAccess.EMPTY), recipe.showNotification());
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack weapon = super.assemble(input, registries);
        CompoundTag finish = new CompoundTag();
        int red = 0, green = 0, blue = 0, colors = 0;
        for (ItemStack stack : input.items()) {
            if (!stack.is(INGOTS)) continue;
            var custom = stack.get(DataComponents.CUSTOM_DATA);
            if (custom == null) continue;
            var tag = custom.copyTag();
            if (tag.getBoolean("Coated")) finish.putBoolean("Coated", true);
            if (!finish.contains("ImbuedEffects") && tag.contains("ImbuedEffects", Tag.TAG_LIST)) {
                for (String key : IMBUEMENT) {
                    if (tag.contains(key)) finish.put(key, tag.get(key).copy());
                }
            }
            if (!tag.contains("color", Tag.TAG_INT)) continue;
            int rgb = tag.getInt("color");
            red += rgb >> 16 & 255;
            green += rgb >> 8 & 255;
            blue += rgb & 255;
            colors++;
        }
        if (colors > 0) finish.putInt("color", (red / colors << 16) | (green / colors << 8) | blue / colors);
        if (!finish.isEmpty()) CustomData.update(DataComponents.CUSTOM_DATA, weapon, tag -> tag.merge(finish));
        return weapon;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    private static final class Serializer implements RecipeSerializer<ShineriteRecipe> {
        @Override
        public MapCodec<ShineriteRecipe> codec() {
            return ShapedRecipe.Serializer.CODEC.xmap(ShineriteRecipe::new, recipe -> recipe);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ShineriteRecipe> streamCodec() {
            return ShapedRecipe.Serializer.STREAM_CODEC.map(ShineriteRecipe::new, recipe -> recipe);
        }
    }
}
