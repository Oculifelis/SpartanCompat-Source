package dev.oculifelis.spartancompat.client;

import dev.oculifelis.spartancompat.config.MetalSourceConfig;
import dev.oculifelis.spartancompat.config.MetalSourceConfig.Metal;
import dev.oculifelis.spartancompat.config.MetalSourceConfig.Version;
import dev.oculifelis.spartancompat.content.MetalSources;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Shared metals screen (layout C, two panes). Left: every metal that two or more loaded mods define. Right: the
 * versions of the selected metal as cards, Auto first. Clicking a card saves the pick and applies it to a running
 * single player world at once.
 */
public class MetalSourceScreen extends Screen {
    private static final int PAD = 10, GAP = 8, ROW = 22, CARD_PAD = 5;
    private static final int PANE = 0xA0101010, PANE_EDGE = 0xFF5A5A5A;
    private static final int SEL = 0xFF3A3A50, HOVER = 0x40FFFFFF, SEL_EDGE = 0xFFE0E0E0;
    private static final int WHITE = 0xFFFFFF, GREY = 0xA0A0A0, GOLD = 0xFFD37F;

    private final Screen parent;
    private final List<Metal> metals = MetalSourceConfig.overlapping();
    private int selected;

    /** No-arg form so the screen can be opened by name (parent is then none). */
    public MetalSourceScreen() {
        this(null);
    }

    public MetalSourceScreen(Screen parent) {
        super(Component.translatable("spartan_compat.metal_sources.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(width - PAD - 100, height - PAD - 20, 100, 20).build());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // Layout -----------------------------------------------------------------------------------------------------

    private int top() { return PAD + 18; }
    private int bottom() { return height - PAD - 20 - GAP; }
    private int leftW() { return Math.max(96, Math.min(150, width * 3 / 10)); }
    private int rightX() { return PAD + leftW() + GAP; }
    private int rightW() { return width - PAD - rightX(); }

    /** One choice card: the pick it stands for and its text lines (first line is the title). */
    private record Card(String pick, List<Component> lines, int y, int h) {}

    private List<Card> cards() {
        List<Card> out = new ArrayList<>();
        if (metals.isEmpty()) return out;
        Metal m = metals.get(selected);
        List<Version> loaded = m.loadedVersions();
        int y = top() + 22;
        List<Component> auto = List.of(
                Component.translatable("spartan_compat.metal_sources.auto"),
                Component.translatable("spartan_compat.metal_sources.auto.desc", modName(loaded.get(0))),
                Component.translatable("spartan_compat.metal_sources.auto.current",
                        modName(find(m, MetalSourceConfig.resolveAuto(m.name())))).withStyle(s -> s.withColor(GOLD)));
        y = add(out, MetalSourceConfig.AUTO, auto, y);
        for (Version v : loaded) {
            List<Component> lines = List.of(modName(v), Component.translatableWithFallback(
                    "spartan_compat.metal_sources.version." + m.name() + "." + v.id(), v.description()));
            y = add(out, v.id(), lines, y);
        }
        return out;
    }

    private int add(List<Card> out, String pick, List<Component> lines, int y) {
        int textW = rightW() - 12 - 2 * CARD_PAD - 16;
        int rows = 0;
        for (int i = 0; i < lines.size(); i++) rows += i == 0 ? 1 : font.split(lines.get(i), textW).size();
        int h = 2 * CARD_PAD + rows * 10;
        out.add(new Card(pick, lines, y, h));
        return y + h + 4;
    }

    private static Version find(Metal m, String id) {
        for (Version v : m.versions()) if (v.id().equals(id)) return v;
        return m.versions().get(0);
    }

    private static Component modName(Version v) {
        String name = ModList.get().getModContainerById(v.modId()).map(c -> c.getModInfo().getDisplayName()).orElse(v.modId());
        return Component.literal(name);
    }

    private static ItemStack icon(Metal m) {
        for (String id : m.icons()) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null) continue;
            var item = ForgeRegistries.ITEMS.getValue(rl);
            if (item != null && item != Items.AIR) return new ItemStack(item);
        }
        return ItemStack.EMPTY;
    }

    // Drawing ----------------------------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, PAD, WHITE);
        int top = top(), bottom = bottom(), lw = leftW(), rx = rightX(), rw = rightW();
        pane(g, PAD, top, lw, bottom - top);
        pane(g, rx, top, rw, bottom - top);

        if (metals.isEmpty()) {
            int y = top + 12;
            for (FormattedCharSequence line : font.split(Component.translatable("spartan_compat.metal_sources.none"), rw - 16)) {
                g.drawString(font, line, rx + 8, y, WHITE);
                y += 10;
            }
            y += 6;
            for (FormattedCharSequence line : font.split(Component.translatable("spartan_compat.metal_sources.none.desc"), rw - 16)) {
                g.drawString(font, line, rx + 8, y, GREY);
                y += 10;
            }
        } else {
            for (int i = 0; i < metals.size(); i++) {
                int y = top + 3 + i * ROW;
                boolean hover = inside(mouseX, mouseY, PAD + 2, y, lw - 4, ROW - 2);
                if (i == selected) g.fill(PAD + 2, y, PAD + lw - 2, y + ROW - 2, SEL);
                else if (hover) g.fill(PAD + 2, y, PAD + lw - 2, y + ROW - 2, HOVER);
                g.renderItem(icon(metals.get(i)), PAD + 5, y + 2);
                g.drawString(font, metalName(metals.get(i)), PAD + 25, y + 6, i == selected ? WHITE : GREY);
            }
            Metal m = metals.get(selected);
            g.drawString(font, Component.translatable("spartan_compat.metal_sources.follows", metalName(m)), rx + 8, top + 8, WHITE);
            String current = MetalSourceConfig.choice(m.name());
            for (Card c : cards()) {
                boolean on = c.pick().equals(current) || (!pickLoaded(m, current) && c.pick().equals(MetalSourceConfig.AUTO));
                int cx = rx + 6, cw = rw - 12;
                if (on) g.fill(cx, c.y(), cx + cw, c.y() + c.h(), SEL);
                else if (inside(mouseX, mouseY, cx, c.y(), cw, c.h())) g.fill(cx, c.y(), cx + cw, c.y() + c.h(), HOVER);
                g.renderOutline(cx, c.y(), cw, c.h(), on ? SEL_EDGE : PANE_EDGE);
                radio(g, cx + CARD_PAD, c.y() + CARD_PAD, on);
                int ty = c.y() + CARD_PAD + 1, tx = cx + CARD_PAD + 14, tw = cw - 2 * CARD_PAD - 16;
                for (int i = 0; i < c.lines().size(); i++) {
                    if (i == 0) {
                        g.drawString(font, c.lines().get(0), tx, ty, WHITE);
                        ty += 10;
                        continue;
                    }
                    for (FormattedCharSequence line : font.split(c.lines().get(i), tw)) {
                        g.drawString(font, line, tx, ty, GREY);
                        ty += 10;
                    }
                }
            }
        }
        g.drawString(font, Component.translatable("spartan_compat.metal_sources.footer"), PAD, height - PAD - 14, GREY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static Component metalName(Metal m) {
        return Component.translatable("spartan_compat.metal_sources.metal." + m.name());
    }

    private static boolean pickLoaded(Metal m, String pick) {
        for (Version v : m.loadedVersions()) if (v.id().equals(pick)) return true;
        return false;
    }

    private static void pane(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANE);
        g.renderOutline(x, y, w, h, PANE_EDGE);
    }

    private static final String[] RING = {"..xxxxx..", ".x.....x.", "x.......x", "x.......x", "x.......x", "x.......x", "x.......x", ".x.....x.", "..xxxxx.."};

    private static void radio(GuiGraphics g, int x, int y, boolean on) {
        for (int j = 0; j < RING.length; j++)
            for (int i = 0; i < RING[j].length(); i++)
                if (RING[j].charAt(i) == 'x') g.fill(x + i, y + j, x + i + 1, y + j + 1, 0xFFC0C0C0);
        if (!on) return;
        g.fill(x + 3, y + 2, x + 6, y + 7, 0xFFFFFFFF);
        g.fill(x + 2, y + 3, x + 7, y + 6, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // Input ------------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && !metals.isEmpty()) {
            for (int i = 0; i < metals.size(); i++) {
                if (inside(mx, my, PAD + 2, top() + 3 + i * ROW, leftW() - 4, ROW - 2)) {
                    selected = i;
                    return true;
                }
            }
            int cx = rightX() + 6, cw = rightW() - 12;
            for (Card c : cards()) {
                if (inside(mx, my, cx, c.y(), cw, c.h())) {
                    pick(metals.get(selected).name(), c.pick());
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    /** Saves the pick and, in single player, applies it to the running world straight away. */
    public static void pick(String metal, String pick) {
        MetalSourceConfig.set(metal, pick);
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.execute(MetalSources::apply);
    }
}
