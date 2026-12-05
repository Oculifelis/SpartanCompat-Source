package dev.oculifelis.spartancompat.content;

import com.oblivioussp.spartanweaponry.util.WeaponFactory;
import com.oblivioussp.spartanweaponry.util.WeaponType;
import net.minecraft.world.item.Item;

/** The 24 Spartan weapon types, with their item id suffix, factory and the trait group they use. */
public enum WeaponKind {
    DAGGER("dagger", WeaponFactory.DAGGER, WeaponType.MELEE),
    PARRYING_DAGGER("parrying_dagger", WeaponFactory.PARRYING_DAGGER, WeaponType.MELEE),
    LONGSWORD("longsword", WeaponFactory.LONGSWORD, WeaponType.MELEE),
    KATANA("katana", WeaponFactory.KATANA, WeaponType.MELEE),
    SABER("saber", WeaponFactory.SABER, WeaponType.MELEE),
    RAPIER("rapier", WeaponFactory.RAPIER, WeaponType.MELEE),
    GREATSWORD("greatsword", WeaponFactory.GREATSWORD, WeaponType.MELEE),
    BATTLE_HAMMER("battle_hammer", WeaponFactory.BATTLE_HAMMER, WeaponType.MELEE),
    WARHAMMER("warhammer", WeaponFactory.WARHAMMER, WeaponType.MELEE),
    SPEAR("spear", WeaponFactory.SPEAR, WeaponType.MELEE),
    HALBERD("halberd", WeaponFactory.HALBERD, WeaponType.MELEE),
    PIKE("pike", WeaponFactory.PIKE, WeaponType.MELEE),
    LANCE("lance", WeaponFactory.LANCE, WeaponType.MELEE),
    LONGBOW("longbow", WeaponFactory.LONGBOW, WeaponType.RANGED),
    HEAVY_CROSSBOW("heavy_crossbow", WeaponFactory.HEAVY_CROSSBOW, WeaponType.RANGED),
    THROWING_KNIFE("throwing_knife", WeaponFactory.THROWING_KNIFE, WeaponType.THROWING),
    TOMAHAWK("tomahawk", WeaponFactory.TOMAHAWK, WeaponType.THROWING),
    JAVELIN("javelin", WeaponFactory.JAVELIN, WeaponType.THROWING),
    BOOMERANG("boomerang", WeaponFactory.BOOMERANG, WeaponType.THROWING),
    BATTLEAXE("battleaxe", WeaponFactory.BATTLEAXE, WeaponType.MELEE),
    FLANGED_MACE("flanged_mace", WeaponFactory.FLANGED_MACE, WeaponType.MELEE),
    GLAIVE("glaive", WeaponFactory.GLAIVE, WeaponType.MELEE),
    QUARTERSTAFF("quarterstaff", WeaponFactory.QUARTERSTAFF, WeaponType.MELEE),
    SCYTHE("scythe", WeaponFactory.SCYTHE, WeaponType.MELEE);

    private final String id;
    private final WeaponFactory.WeaponFunction<? extends Item> factory;
    private final WeaponType type;

    WeaponKind(String id, WeaponFactory.WeaponFunction<? extends Item> factory, WeaponType type) {
        this.id = id;
        this.factory = factory;
        this.type = type;
    }

    public String id() { return id; }
    public WeaponFactory.WeaponFunction<? extends Item> factory() { return factory; }
    public WeaponType type() { return type; }

    public static WeaponKind fromItemPath(String path) {
        WeaponKind best = null;
        for (WeaponKind k : values()) {
            if (path.endsWith("_" + k.id) && (best == null || k.id.length() > best.id.length())) best = k;
        }
        return best;
    }
}
