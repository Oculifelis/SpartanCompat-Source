package dev.oculifelis.spartancompat.gametest;

import com.mojang.authlib.GameProfile;
import dev.oculifelis.spartancompat.SpartanCompat;
import dev.oculifelis.spartancompat.trait.CompatTraits;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * What a kill drops with Bountiful (forced to always hit) and Double Drops: loot table drops come twice, while
 * anything the victim carried comes once. Every case runs, and each one logs a DROPCASE line.
 */
final class DropCases {
    private DropCases() {}

    /** Set only while a case runs. */
    private static LivingEntity watched;
    private static Collection<ItemEntity> dropped;
    private static boolean listening;

    /** Runs every case and returns the ones that went wrong. doubleDrops is null where no weapon has that trait. */
    static List<String> run(ServerLevel level, Vec3 at, Player killer, ItemStack bountiful, ItemStack doubleDrops) {
        if (!listening) {
            // The last listener sees what really reaches the world.
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDropsEvent e) -> {
                // A player who is not a ServerPlayer drops twice on death, so add up every event.
                if (e.getEntity() != watched) return;
                if (dropped == null) dropped = new java.util.ArrayList<>();
                dropped.addAll(e.getDrops());
            });
            listening = true;
        }
        List<String> fails = new ArrayList<>();
        float chance = CompatTraits.BOUNTIFUL.get().getMagnitude();
        CompatTraits.BOUNTIFUL.get().setMagnitude(1f);
        try {
            all(fails, level, at, killer, "bountiful", bountiful);
            if (doubleDrops != null) all(fails, level, at, killer, "double_drops", doubleDrops);
        } finally {
            CompatTraits.BOUNTIFUL.get().setMagnitude(chance);
        }
        golem(fails, level, at, killer, "plain_sword", new ItemStack(Items.IRON_SWORD), 1);
        return fails;
    }

    private static void all(List<String> fails, ServerLevel level, Vec3 at, Player killer, String trait, ItemStack weapon) {
        for (String type : new String[] {"donkey", "llama"}) {
            LivingEntity mob = mob(level, at, type);
            slot(mob, 499, new ItemStack(Items.CHEST));
            slot(mob, 500, new ItemStack(Items.DIAMOND, 7));
            slot(mob, 501, new ItemStack(Items.NETHER_STAR));
            kill(level, mob, killer, weapon);
            check(fails, trait, type + " cargo stack", Items.DIAMOND, 7);
            check(fails, trait, type + " cargo single", Items.NETHER_STAR, 1);
            check(fails, trait, type + " chest", Items.CHEST, 1);
        }

        AbstractHorse horse = (AbstractHorse) mob(level, at, "horse");
        horse.setTamed(true);
        slot(horse, 400, new ItemStack(Items.SADDLE));
        horse.setBodyArmorItem(new ItemStack(Items.DIAMOND_HORSE_ARMOR));
        kill(level, horse, killer, weapon);
        check(fails, trait, "horse saddle", Items.SADDLE, 1);
        check(fails, trait, "horse armor", Items.DIAMOND_HORSE_ARMOR, 1);

        Mob zombie = (Mob) mob(level, at, "zombie");
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        zombie.setGuaranteedDrop(EquipmentSlot.CHEST);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        zombie.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        kill(level, zombie, killer, weapon);
        check(fails, trait, "picked up armor", Items.DIAMOND_CHESTPLATE, 1);
        check(fails, trait, "picked up weapon", Items.NETHERITE_SWORD, 1);

        Player victim = victim(level);
        victim.setPos(at.x, at.y, at.z);
        victim.getInventory().add(new ItemStack(Items.DIAMOND_BLOCK, 5));
        victim.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        kill(level, victim, killer, weapon);
        check(fails, trait, "player inventory", Items.DIAMOND_BLOCK, 5);
        check(fails, trait, "player armor", Items.NETHERITE_HELMET, 1);

        golem(fails, level, at, killer, trait, weapon, 2);
    }

    /** An iron golem drops 3 to 5 ingots, all from its loot table. */
    private static void golem(List<String> fails, ServerLevel level, Vec3 at, Player killer, String trait, ItemStack weapon, int times) {
        for (int i = 0; i < 5; i++) {
            kill(level, mob(level, at, "iron_golem"), killer, weapon);
            int n = count(Items.IRON_INGOT);
            boolean ok = n >= 3 * times && n <= 5 * times && n % times == 0;
            report(fails, ok, trait + ", loot table drops x" + times + " (golem ingots): " + n);
        }
    }

    private static void check(List<String> fails, String trait, String what, Item item, int want) {
        int n = count(item);
        report(fails, n == want, trait + ", " + what + ": " + n + ", should be " + want);
    }

    private static void report(List<String> fails, boolean ok, String line) {
        SpartanCompat.LOG.info("DROPCASE {} {}", ok ? "ok" : "WRONG", line);
        if (!ok) fails.add("drops: " + line);
    }

    private static int count(Item item) {
        int n = 0;
        if (dropped == null) return -1;
        for (ItemEntity e : dropped) if (e.getItem().is(item)) n += e.getItem().getCount();
        return n;
    }

    private static void kill(ServerLevel level, LivingEntity victim, Player killer, ItemStack weapon) {
        killer.setItemSlot(EquipmentSlot.MAINHAND, weapon.copy());
        dropped = null;
        watched = victim;
        try {
            victim.die(level.damageSources().playerAttack(killer));
        } finally {
            watched = null;
            if (dropped != null) dropped.forEach(ItemEntity::discard);
            victim.discard();
        }
    }

    private static LivingEntity mob(ServerLevel level, Vec3 at, String type) {
        LivingEntity e = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(type)).create(level);
        // A llama only gets its strength, and so its cargo slots, from a real spawn.
        if ("llama".equals(type)) {
            ((net.minecraft.world.entity.Mob) e).finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
        }
        e.setPos(at.x, at.y, at.z);
        return e;
    }

    private static void slot(LivingEntity mob, int slot, ItemStack stack) {
        if (!mob.getSlot(slot).set(stack)) throw new IllegalStateException("no slot " + slot + " on " + mob);
    }

    private static Player victim(ServerLevel level) {
        return new Player(level, BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "sc_victim")) {
            @Override
            public ItemEntity drop(ItemStack stack, boolean around, boolean thrower) {
                // Only a ServerPlayer adds what it drops to the drops list or the world, so do what it does.
                ItemEntity item = super.drop(stack, around, thrower);
                if (item != null) {
                    if (captureDrops() != null) captureDrops().add(item);
                    else level().addFreshEntity(item);
                }
                return item;
            }

            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }
}
