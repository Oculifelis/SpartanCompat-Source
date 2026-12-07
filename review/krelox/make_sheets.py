"""Review sheets for the Blue Skies, Gobber, Simple Ores, Aether family, Undergarden and rose gold weapons.

    python review/krelox/make_sheets.py

One PNG per material: all 24 weapon types in a 6 x 4 grid, nearest-neighbour upscaled. Plus a side-by-side of the
current zanite and gravitite art against KreloX's Spartan Aether art.
"""
import pathlib
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
TEX = ROOT / "src/main/resources/assets/spartan_compat/textures/item"
KRELOX = ROOT.parent / "_reference/krelox/SpartanAether/src/main/resources/assets/spartanaether/textures/item"
OUT = pathlib.Path(__file__).resolve().parent
KINDS = ["dagger", "parrying_dagger", "longsword", "katana", "saber", "rapier", "greatsword", "battle_hammer",
         "warhammer", "spear", "halberd", "pike", "lance", "longbow_standby", "heavy_crossbow_standby",
         "throwing_knife", "tomahawk", "javelin", "boomerang", "battleaxe", "flanged_mace", "glaive",
         "quarterstaff", "scythe"]
MATS = ["pyrope", "aquite", "diopside", "charoite", "horizonite", "gobber", "nether_gobber", "end_gobber",
        "mythril", "adamantium", "onyx", "skyroot", "holystone", "skyjade", "stratus", "aetherite", "rose_gold",
        "cloggrum", "froststeel", "utherium", "forgotten"]
SCALE, PAD, COLS = 10, 12, 6
BG = (54, 57, 63, 255)


def frame(path):
    im = Image.open(path).convert("RGBA")
    if im.height > im.width:  # animated strip: first frame
        im = im.crop((0, 0, im.width, im.width))
    return im.resize((16 * SCALE, 16 * SCALE), Image.NEAREST)


def grid(tiles, cols):
    cell = 16 * SCALE + PAD
    rows = (len(tiles) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell + PAD, rows * cell + PAD), BG)
    for i, t in enumerate(tiles):
        if t is not None:
            sheet.alpha_composite(t, (PAD + (i % cols) * cell, PAD + (i // cols) * cell))
    return sheet


def main():
    for m in MATS:
        grid([frame(TEX / f"{m}_{k}.png") for k in KINDS], COLS).save(OUT / f"{m}.png")
    for m in ("zanite", "gravitite"):
        cur = [frame(TEX / f"{m}_{k}.png") for k in KINDS]
        kre = [frame(KRELOX / f"{m}_{k}.png") if (KRELOX / f"{m}_{k}.png").exists() else None for k in KINDS]
        tiles = []
        for r in range(4):  # each row of 6: current row, then KreloX row
            tiles += cur[r * 6:(r + 1) * 6] + kre[r * 6:(r + 1) * 6]
        grid(tiles, COLS).save(OUT / f"aether_{m}_compare.png")
    print("sheets written to", OUT)


if __name__ == "__main__":
    main()
