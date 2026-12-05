package dev.oculifelis.spartancompat.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.oculifelis.spartancompat.config.TraitConfig;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** A datapack file under data/<ns>/spartan_compat/traits/ overrides trait values. */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class DataPackTests {
    private DataPackTests() {}

    /** The test mod ships data/spartan_compat_gametest/spartan_compat/traits/override_test.json (800 -> 801). */
    @GameTest(template = "arena")
    public static void datapackOverridesTraitValue(GameTestHelper helper) {
        helper.assertTrue(TraitConfig.integer("mecha_pulse_cooldown_ticks") == 801,
                "datapack override of mecha_pulse_cooldown_ticks applied, got " + TraitConfig.integer("mecha_pulse_cooldown_ticks"));
        helper.assertTrue(TraitConfig.integer("numbing_ticks") == 120, "keys not in the pack keep their default");
        try (var in = TraitConfig.class.getResourceAsStream("/spartan_compat/traits_default.json")) {
            var defaults = JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            helper.assertTrue(defaults.get("mecha_pulse_cooldown_ticks").getAsInt() == 800, "shipped pulse cooldown default is 800");
        } catch (java.io.IOException e) {
            helper.fail("traits_default.json unreadable: " + e);
        }
        helper.succeed();
    }

    /** Bad values in a pack are ignored and the earlier value stays; the live layer is restored afterwards. */
    @GameTest(template = "arena")
    public static void datapackRejectsBadValues(GameTestHelper helper) {
        var good = JsonParser.parseString("{\"mecha_pulse_cooldown_ticks\": 801}");
        var bad = JsonParser.parseString("{\"numbing_chance\": 7, \"no_such_key\": 1, \"numbing_ticks\": 90}");
        TraitConfig.applyDatapacks(Map.<ResourceLocation, JsonElement>of(
                new ResourceLocation("a", "good"), good,
                new ResourceLocation("b", "bad"), bad));
        boolean ok = TraitConfig.number("numbing_chance") == 1f && TraitConfig.integer("numbing_ticks") == 90;
        TraitConfig.applyDatapacks(Map.of(new ResourceLocation("a", "good"), good));
        helper.assertTrue(ok, "out-of-range chance rejected, valid ticks applied");
        helper.succeed();
    }
}
