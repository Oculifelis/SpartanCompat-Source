package dev.oculifelis.spartancompat.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Metals that more than one supported mod defines, each with its own behaviour. For every such metal the player
 * picks which mod's behaviour the Spartan weapons follow. "auto" picks the first listed version whose mod is loaded,
 * so the most specific mod wins by default.
 *
 * Stored in config/spartan_compat/metal_sources.toml (common config). Changes apply on the next /reload or world load.
 */
public final class MetalSourceConfig {
    public static final String AUTO = "auto";

    /** One mod's take on a metal. */
    public record Version(String id, String modId, String description) {
        public boolean loaded() {
            return ModList.get() == null || ModList.get().isLoaded(modId);
        }
    }

    /** A metal with more than one version. Versions are in auto order, most specific first. */
    public record Metal(String name, List<Version> versions, List<String> icons) {
        public List<Version> loadedVersions() {
            List<Version> out = new ArrayList<>();
            for (Version v : versions) if (v.loaded()) out.add(v);
            return out;
        }

        /** Overlapping in this game: at least two versions are loaded. */
        public boolean overlaps() {
            return loadedVersions().size() > 1;
        }
    }

    public static final String SPARTAN = "spartan";
    public static final String CAVERNS_AND_CHASMS = "caverns_and_chasms";

    /** Every overlapping metal Spartan Compat knows how to switch. */
    public static final Map<String, Metal> METALS = new LinkedHashMap<>();

    static {
        METALS.put("silver", new Metal("silver", List.of(
                new Version(CAVERNS_AND_CHASMS, "caverns_and_chasms", "Magic damage on hit, three times against withers"),
                new Version(SPARTAN, "spartan_weaponry_unofficial", "Bonus damage against undead")),
                List.of("caverns_and_chasms:silver_ingot", "spartan_weaponry_unofficial:silver_longsword")));
    }

    public static final ModConfigSpec SPEC;
    private static final Map<String, ModConfigSpec.ConfigValue<String>> CHOICES = new LinkedHashMap<>();

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Which mod's version of a shared metal the Spartan weapons follow.",
                "auto uses the first listed version whose mod is loaded. Applies on the next /reload or world load.")
                .push("metals");
        for (Metal m : METALS.values()) {
            List<String> allowed = new ArrayList<>();
            allowed.add(AUTO);
            StringBuilder help = new StringBuilder("auto");
            for (Version v : m.versions()) {
                allowed.add(v.id());
                help.append(", ").append(v.id()).append(" (").append(v.description()).append(")");
            }
            CHOICES.put(m.name(), b.comment(m.name() + ": " + help)
                    .translation("spartan_compat.configuration.metal." + m.name())
                    .defineInList(m.name(), AUTO, allowed));
        }
        b.pop();
        SPEC = b.build();
    }

    private MetalSourceConfig() {}

    /** Raw setting for a metal, or auto when the config is not loaded yet. */
    public static String choice(String metal) {
        ModConfigSpec.ConfigValue<String> v = CHOICES.get(metal);
        if (v == null) return AUTO;
        try {
            return v.get();
        } catch (IllegalStateException notLoaded) {
            return AUTO;
        }
    }

    /** Saves a pick (auto or a version id) to the config file. */
    public static void set(String metal, String pick) {
        var v = CHOICES.get(metal);
        if (v == null) return;
        v.set(pick);
        v.save();
    }

    /** Shared metals with two or more versions loaded in this game, in table order. */
    public static List<Metal> overlapping() {
        List<Metal> out = new ArrayList<>();
        for (Metal m : METALS.values()) if (m.overlaps()) out.add(m);
        return out;
    }

    /** The version auto picks for a metal: the first listed version whose mod is loaded. */
    public static String resolveAuto(String metal) {
        Metal m = METALS.get(metal);
        if (m == null) return SPARTAN;
        for (Version v : m.versions()) if (v.loaded()) return v.id();
        return SPARTAN;
    }

    /** The version a metal follows right now. A pick whose mod is missing falls back to auto. */
    public static String resolve(String metal) {
        Metal m = METALS.get(metal);
        if (m == null) return SPARTAN;
        String pick = choice(metal);
        for (Version v : m.versions()) if (v.id().equals(pick) && v.loaded()) return v.id();
        for (Version v : m.versions()) if (v.loaded()) return v.id();
        return SPARTAN;
    }
}
