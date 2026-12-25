package dev.oculifelis.spartancompat.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Bountiful and Double Drops copy what a mob drops, never what it carried. */
@GameTestHolder(SpartanCompatGameTestMod.ID)
@PrefixGameTestTemplate(false)
public final class CarriedDropsTests {
    private CarriedDropsTests() {}

    @GameTest(template = "arena")
    public static void carriedThingsDropOnce(GameTestHelper helper) {
        List<String> wrong = DropCases.run(helper.getLevel(), helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(3, 2, 3))),
                SourceTraitTests.player(helper, net.minecraft.world.item.ItemStack.EMPTY),
                SourceTraitTests.weapon(helper, "lapis"), SourceTraitTests.weapon(helper, "skyroot"));
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }
}
