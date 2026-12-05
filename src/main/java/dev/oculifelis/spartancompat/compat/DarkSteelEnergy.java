package dev.oculifelis.spartancompat.compat;

import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.content.CompatItems;
import dev.oculifelis.spartancompat.trait.SourceTraits;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Forge Energy for dark steel weapons (the "empowered" trait): the weapon holds FE, stored FE takes durability loss,
 * and charged hits strike harder. Charge it in any FE charger. Turned off with dark_steel_energy_enabled = 0 in
 * traits.json. The charge is kept in the stack's NBT.
 */
public final class DarkSteelEnergy {
    public static final String ENERGY = SpartanCompat.MOD_ID + ":energy";
    private static final net.minecraft.resources.ResourceLocation CAP_ID = SpartanCompat.id("energy");

    private DarkSteelEnergy() {}

    public static int capacity() {
        return SourceTraits.EMPOWERED.isPresent() ? (int) SourceTraits.EMPOWERED.get().getMagnitude() : 100000;
    }

    public static boolean isDarkSteel(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(SpartanCompat.MOD_ID)
                && "dark_steel".equals(CompatItems.MATERIAL_OF.get(id.getPath()));
    }

    public static void attachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (!isDarkSteel(stack) || !SourceTraits.flag("dark_steel_energy_enabled")) return;
        event.addCapability(CAP_ID, new Provider(stack));
    }

    public static int get(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, stack.getTag().getInt(ENERGY)) : 0;
    }

    public static void set(ItemStack stack, int fe) {
        stack.getOrCreateTag().putInt(ENERGY, Math.max(0, Math.min(fe, capacity())));
    }

    /** Takes {@code fe} from the stack if it holds that much. */
    public static boolean drain(ItemStack stack, int fe) {
        if (stack.isEmpty() || fe <= 0) return false;
        int have = get(stack);
        if (have < fe) return false;
        set(stack, have - fe);
        return true;
    }

    /** IEnergyStorage over the stack's NBT. */
    public static final class Storage implements IEnergyStorage {
        private final ItemStack stack;

        public Storage(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int have = get(stack);
            int got = Math.max(0, Math.min(maxReceive, capacity() - have));
            if (!simulate && got > 0) set(stack, have + got);
            return got;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int have = get(stack);
            int out = Math.max(0, Math.min(maxExtract, have));
            if (!simulate && out > 0) set(stack, have - out);
            return out;
        }

        @Override
        public int getEnergyStored() {
            return get(stack);
        }

        @Override
        public int getMaxEnergyStored() {
            return capacity();
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }

    private static final class Provider implements ICapabilityProvider {
        private final LazyOptional<IEnergyStorage> energy;

        Provider(ItemStack stack) {
            Storage storage = new Storage(stack);
            this.energy = LazyOptional.of(() -> storage);
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return ForgeCapabilities.ENERGY.orEmpty(cap, energy);
        }
    }
}
