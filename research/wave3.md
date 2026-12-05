# Wave 3 research

Wave 3 adds weapons only for materials the source mod really makes tools from, and each one copies what
that mod's own sword does. Everything is a soft dependency; each module loads only when its mod and items exist.
All seven new modules stay in `review_pending_modules` until the art is marked Good.

## Materials and their abilities

| Mod | Material | Source tool | What the source sword does | Our trait |
|---|---|---|---|---|
| Botania | manasteel | Manasteel Sword | Repairs from mana in the inventory | `mana_repair` |
| Botania | elementium | Elementium Sword | Mana repair, +pixie spawn chance when hurt | `mana_repair` + `pixie_affinity` (adds `botania:pixie_spawn_chance` 0.05) |
| Botania | terrasteel | Terra Blade | Mana repair (the beam was cut 2026-11-13) | `mana_repair`; `terra_beam` stays in code, off and unassigned |
| Ender IO | dark_steel | Dark Steel sword ("Ender") | Beheading; 1.21.1 EIO has no powered tools yet | `beheading` (7% head) + `empowered` (own energy design, below) |
| Psi | psimetal | Psimetal Sword | 3 bullet sockets, casts selected spell on hit, regen from psi, never breaks fully | `psi_programmable` (native Psi socket capability) |
| Eternal Starlight | amaramber | Amaramber sword | No sword ability | none |
| Eternal Starlight | deepsilver | Deepsilver sword | No sword ability | none |
| Eternal Starlight | flowglaze | Flowglaze sword | Repeated hits on one target build up | `concentration` (+25% at full focus, resets after 100 ticks) |
| Eternal Starlight | glacite | Glacite sword | Freezes the target | `frostbite` (adds frozen ticks per hit) |
| Eternal Starlight | malarite | Malarite sword | Poisons | `malarite_poison` (3 s) |
| Eternal Starlight | starfire | Starfire sword | Sets alight | `starfire` (3 s) |
| Eternal Starlight | starlit_diamond | Starlit diamond sword | No sword ability | none |
| Eternal Starlight | thermal_springstone | Thermal springstone sword | Long burn | `scorching` (+10 s fire) |
| Eternal Starlight | unrealium | Unrealium sword | Less knockback | `unrealium_heft` (attack knockback modifier) |
| Nature's Aura | infused_iron | Botanist's Blade | Slowness on hit | `na_slowing` (heavy, 3 s) |
| Nature's Aura | sky | Skyseeker's Blade | Levitation on hit | `na_levitating` (3 s) |
| Nature's Aura | depth | Soulstrider's Blade | Sweeps every hit | `depth_sweep` (75% of attack damage around the target) |
| Eidolon Repraised | silver | Silver sword | Bonus vs undead | Spartan `undead_damage_bonus` |
| L2 Complements | eternium | Eternium sword | Unbreakable | `eternium` (never takes damage) |
| L2 Complements | poseidite | Poseidite sword | Stronger and faster in rain or water, vs water mobs | `tidal` (+20% attack speed in rain/water, bonus vs water mobs) |
| L2 Complements | sculkium | Sculkium sword | No sword ability | none (stats only) |
| L2 Complements | shulkerate | Shulkerate sword | Durable, more reach | `shulker_reach` (reach attributes) |
| L2 Complements | totemic_gold | Totemic gold sword | Heals the user, bonus vs undead | `totemic` |

L2 Complements tooltips are copied word for word from L2's own lang file.

## Dropped
Thermal, Iron's Spellbooks, Astral Sorcery, Fieldframe, Eternal Starlight aethersent and golem_steel,
Eidolon pewter and arcane_gold. Draconic Evolution is on hold until powered and upgradeable weapons are designed.

## Design picks (dashboard round `spartan-wave3-design`)
Option A of each is built and on by default; each sits behind a flag in `traits.json`.
- Psi: native Psi `SOCKETABLE` capability, so the CAD Assembler and socket wheel work as they do for Psi tools.
  Flag `psi_cast_enabled`.
- Ender IO: 100,000 FE per weapon, 250 FE per durability point absorbed, 500 FE per charged hit for +1 damage.
  Flags `dark_steel_energy_enabled`, `empowered_*`.
- Terra beam: cut ("C: no beam" was picked). Terrasteel keeps mana repair only. The trait and the
  `terra_beam_enabled` flag (default 0) stay in code for pack makers.

## Gaps
- amaramber, deepsilver, starlit_diamond and sculkium have no sword ability (stats only).
- Ender IO 1.21.1 has no tool energy, so the dark steel energy is our own design.
- The empty-swing beam packet is only checked by GameTest on the server path; no client run.
