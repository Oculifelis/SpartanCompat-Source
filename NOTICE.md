# Notice

Spartan Compat by Oculifelis. The 0.2.0 parity work adapts behavior and code from the MIT add-ons below to Minecraft 1.21.1 and the modern Spartan API.

## Weapon textures

The weapon textures come from the earlier 1.20.1 Spartan add-ons, used under the MIT License:

- Spartan Twilight Forest by KreloX (ironwood, steeleaf, knightmetal, fiery)
- Spartan Cataclysm by Cephelo (ignitium, cursium, witherite, ancient metal, black steel)
- Spartan Aquaculture by denispionicul (neptunium)
- Spartan Caverns and Chasms by denispionicul (necromium)
- Spartan Skies by KreloX (pyrope, aquite, diopside, charoite, horizonite)
- Spartan Gobber by KreloX (gobber, nether gobber, end gobber)
- Spartan Aether by KreloX (skyroot, holystone, skyjade, stratus, aetherite)
- Spartan Undergarden by KreloX, from texture concepts by El Zers (cloggrum, froststeel, utherium, forgotten metal)
- Spartan Weaponry: Ice and Fire by KreloX, textures by ChoglixVT (dragonbone, flamed dragonbone, iced dragonbone,
  shocked dragonbone, fire dragonsteel, ice dragonsteel, lightning dragonsteel), Copyright (c) 2022 KreloX,
  source github.com/KreloX/SpartanFire. Its sprites are copied unchanged. Only the file names are changed to this
  mod's material names.

Those textures are modified versions of artwork from Spartan Weaponry by ObliviousSpartan, used under the Apache
License 2.0. This mod changes them: the fiery animation files drop their connected-textures block, and nothing else
is altered from the add-ons' copies.

The other materials (thaumium, void metal, starsteel, eclipse, resonarium, warden, zanite, gravitite, allthemodium, vibranium, unobtainium, osmium, refined obsidian, refined
glowstone, lapis, soul stained steel, hallowed gold, deorum, draco arcanus) had no earlier add-on. Their textures are
Spartan Weaponry's own iron weapon sprites, recoloured by this mod: each metal pixel's brightness is mapped onto that
material's colours, and for most materials the wooden grip and copper bindings are moved onto colours that suit the
material's mod (its wood, its trim metal). Only colours were read from those mods; no file of theirs is copied.
Outlines and shading are Spartan's. Mythril, adamantium and onyx follow the colours of Simple Ores' swords, and rose
gold follows the rose gold sword of Golden Glitter, the same way. Endium, blaze and ice are recoloured the same way, as are the Eternal Starlight, Eidolon,
Embers, Create: Deep Dark, Legendary Monsters and Iron's Spells 'n Spellbooks materials.

The licence texts are in `licenses/`. CREDITS.md lists which add-on each material's sprites come from and how each licence was checked.

## Other thanks

To the authors above, whose material lists and trait ideas this mod follows, to ObliviousSpartan for Spartan
Weaponry, which this 1.20.1 build runs on, and to the authors of its unofficial NeoForge port, which the 1.21.1 build
runs on.

Blue Skies, Gobber, Simple Ores, Golden Glitter, Deep Aether, Aether Gear Expansion, Twilight Forest, Aquaculture 2, L_Ender's Cataclysm, Caverns and Chasms, Thaumaturge, The Undergarden, Deeper and
Darker, The Aether, Allthemodium, Mekanism Tools, Malum, Forbidden Arcanus, Eternal Starlight, Eidolon: Repraised,
Embers Rekindled, Create: Deep Dark, Legendary Monsters, Iron's Spells 'n Spellbooks, Ice and Fire and Gany's Collection belong to their authors. This mod refers
to their items by id only and copies none of their files.

## Parity code in 0.2.0

- Spartan Twilight Forest, Copyright (c) 2022 KreloX, supplies the enchantment packages, armor coverage, Fiery callbacks and recipe choices. Source commit 78ace7c63b90cf6f13f8e124beda5e8ae6ce6d89.
- Spartan Cataclysm, Copyright (c) 2025 Cephelo, supplies the chance, stacking, duration, lifesteal and pulse behavior. Source commit b46756438e24937fc7e5d60e2647847526e8cc8e.
- Spartan Aquaculture, Copyright (c) 2026 denispionicul, supplies Neptune's Might immersion and weapon categories. Source commit 8013cfa2c51d99893fa82ce7305de9d20304f15a.
- Spartan Caverns and Chasms, Copyright (c) 2026 denispionicul, supplies the universal Slowness II and smithing path. Source commit 89673373c8ee2ef8f4195ef9fbd4d7a9daf8a66b.

- Spartan Skies, Spartan Gobber, Spartan Aether and Spartan Undergarden, Copyright (c) 2024 KreloX, supply the material stats and trait choices for their materials. Source commits 8ec012b76fa4ae885bc393ae15210e36bd2a1acf, 91e11e371888aa26108e6c4280ac5ddf8f7d573b, a4f522c80d58657a055051b6b49e1c4a70646c88 and 21333b7edc9d97e7f2a927de14df63ad66e91367. Their weapon textures are used unchanged.

Full MIT notices are preserved in licenses/. Changes include NeoForge callbacks, startup JSON settings, registry-based enchantment lookup, a ranged projectile bridge and a standalone stun fallback. Cataclysm's own stun is used when installed. Its sound and particle assets are not copied; the traits play them by id when Cataclysm is installed. The Accursed Rage, Pulse Charge and Pulse Cooldown effect icons come from Spartan Cataclysm (MIT).

Create, Ars Nouveau, Occultism and Applied Energistics 2 belong to their authors. New modules reference their item IDs; only palette colors are sampled. Their six recolours derive from Spartan Weaponry's Apache-2.0 iron sprites.
