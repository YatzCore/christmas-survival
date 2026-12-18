# Christmas Survival

<p align="center">
  <b>Branches:</b><br />
  <a href="https://github.com/YatzCore/christmas-survival/tree/main">Multi-Loader Source (<code>main</code>)</a> |
  <a href="https://github.com/YatzCore/christmas-survival/tree/neoforge">NeoForge 1.21.1 (<code>neoforge</code>)</a> |
  <a href="https://github.com/YatzCore/christmas-survival/tree/fabric">Fabric 1.21.1 (<code>fabric</code>)</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-brightgreen?style=flat-square" alt="Minecraft 1.21.1" />
  <img src="https://img.shields.io/badge/Loaders-NeoForge%20%7C%20Fabric-orange?style=flat-square" alt="Loaders: NeoForge | Fabric" />
  <img src="https://img.shields.io/badge/Java-21-red?style=flat-square" alt="Java 21" />
  <img src="https://img.shields.io/badge/Shaders-Complementary%20Unbound-blueviolet?style=flat-square" alt="Complementary Unbound" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-CC%20BY--NC--SA%204.0-yellow?style=flat-square" alt="CC BY-NC-SA 4.0 License" /></a>
</p>

Brings the Christmas and winter vibe into Minecraft 1.21.1: dynamic weather, programmable holiday lights, thermal survival, banya, festive food, ice fishing, pond hockey, wildlife, sculpting, and sleds.

---

## Requirements, Mods & Shaders

### Required
- **Minecraft `1.21.1`** and **Java `21`**
- **NeoForge `21.1+`** *(NeoForge)* or **Fabric Loader `>= 0.16.0` + Fabric API** *(Fabric)*

### Recommended Mods
- [**Sodium**](https://modrinth.com/mod/sodium) — smoother chunk meshing with snowy foliage and particles.
- [**Accessories**](https://modrinth.com/mod/accessories) — dedicated slots for festive trinkets and **Santa's Sack** (optional; without it, trinkets can be pinned onto armor).
- [**JEI**](https://modrinth.com/mod/jei) — recipes and info for the **Pech Stove**, **Samovar**, and **Winter Ice Fishing**.
- [**Mod Menu**](https://modrinth.com/mod/modmenu) *(Fabric)* — access to the settings screen (also bound to a keybind on both loaders).

### Shaders — Built for Complementary Unbound
- **Use [Iris](https://modrinth.com/mod/iris) *(Fabric)* or Oculus *(NeoForge)* with Complementary Shaders - Unbound.**
- Other shader packs work, but worse — lighting, sky blending, and garland glow are tuned for **Complementary Unbound**.
- **No manual patching:** garland blocks and lit trees are injected into Complementary's colored-candle voxel IDs in memory at load time. On first launch with an unconfigured pack, `COLORED_LIGHTING` and `COLORED_CANDLE_LIGHT` are switched on automatically (can be disabled anytime in config or shader settings).

---

## Weather & Atmosphere

- **Autumn Prelude:** New worlds start with a 3-day prelude (`winterPreludeDays`) before the first snow falls.
- **6 Weather Phases:** *Crisp Winter → Light Snowfall → Heavy Snowfall → Blizzard → Easing Blizzard → After-Blizzard Calm*.
- **Snow & Ice:** Snow accumulates up to 15 layers, forms windward drifts, and clears in swaths with **Snow Shovels** without breaking paths. Lakes freeze into **Lake Ice** and cracking **Thin Ice**, tree canopies frost over, and **Hanging Icicles** grow under eaves (break size-3 icicles without Silk Touch for an **Icicle Sword**).
- **Audio & Visuals:** Real-time 3D acoustics muffle storms indoors and let wind/snow leak through open doors. Frost patterns grow on real windows and melt near stoves or fires. Clear nights show auroras and 3D sleigh flyovers; new villages spawn with holiday decor.
- **Cold & Hearth:** Track air temperature with a **Thermometer** and toggle `/christmas hardmode on` for lethal frostbite. Warm up indoors using a **Pech Stove**, **Samovar**, or **Russian Banya** (detailed below).

---

## Customization

- **Garland Controller & Lights:** Place lights on walls, ceilings, or drape strands up to 24 blocks apart. Link them to a **Garland Controller** to configure **8 modes** (*Steady, Twinkle, Chase, Fade, Waves, Flash, Cycle, Combo*), **8 presets**, custom 9-color swatches, speed, brightness, and optional password locks. **Reindeer Antlers** can sync with any light group.
- **Festive Fir Trees:** Grow 5 sizes (*Potted Mini* up to 2×2 *Huge* via **Frostbloom Fertilizer**) and fill 7 functional decoration slots (baubles, ornaments, tinsel, garland, lights, bows, and size-matched stars).
- **Wearables & Pets:** Dye **Ugly Sweaters** and apply up to 3 stencil layers (*Snowflake, Reindeer, Creeper, Krampus, Evil Snowman, Christmas Tree*) for themed set bonuses. Dye **Knit Scarves**, **Mittens**, and **Pop-Up Ice Tents**; equip wolves, cats, and mounts with winter outfits, collars, and **Reindeer Tack**.
- **Gift Boxes & Presets:** Pack items, mobs, or prank traps into 4 gift box tiers with colored **Wrapping Paper**. Switch playstyle presets in-game between **Balanced Winter** *(default)*, **Normal**, **Cozy Builder** *(no frost damage, blizzards, or raids)*, **Harsh Survival**, and **Purely Decorative** *(visuals/items only)*.
- **Ice & Snow Sculpting:** Use **Ice & Snow Chisels** on a **Sculpting Workbench** (90 preset sculptures across Small, Medium, and 2×2×2 Large sizes) or carve voxel-by-voxel freehand and paint glowing pigments with the **Aurora Brush**.

---

## Winter Transport & Sledding

- **Sled:** 2-seat dyeable sled with downhill momentum, handbrake drifting, and drift-boost physics. Pull it with a lead or hitch a **dog team** of tamed wolves (equip **Harness Bells** on wolves and tie **Sled Bells** onto the sled).
- **Ledyanka:** Light spinning saucer sled that glides safely over **Thin Ice**.
- **Sleigh & Chest Sleigh:** 2-seat sleighs pulled by up to 2 tamed horses, donkeys, or mules (**Chest Sleigh** adds a built-in chest).
- **Troika Sleigh:** Ornate sleigh pulled by up to 3 abreast horses, donkeys, or mules under a painted duga.
- **Santa's Flying Sleigh:** 4 seats, 54-slot rear trunk, swaying lanterns, and a 5-reindeer V-team led by Rudolph — lift off (`Space`), descend (`Ctrl`), and trigger **Starlight Boost** (`Shift`).
- **Wooden Skis & Reindeer Mounts:** Glide across deep snow and carve downhill with **Wooden Skis & Ski Poles**, or tame **Wild Reindeer** to ride and hitch to sleighs.
- **Gorka Ice Slides:** Build custom sled runs and ramps using **Gorka Ice** blocks, slabs, and stairs.

---

## Food & Drinks

- **Warm Drinks:** **Hot Cocoa**, **Marshmallow Hot Cocoa**, **Mulled Cider** *(shareable with villagers)*, **Peppermint Tea**, **Eggnog**, **Samovar Tea**, and **Uzvar** — clear frost, dry soaked clothes, and grant Hearth Glow. Ceramic mugs can be placed up to 4 per block.
- **Holiday Treats & Table Feast:** **Sugar Cookies**, **Candy Canes**, **Gingerbread Men**, **Mandarins**, **Roasted Chestnuts**, **Dense Fruitcake** *(throwable)*, and **Plate of Milk & Cookies** — plus **Pech Stove** & festive dishes: **Borscht**, **Kasha**, **Pirozhki**, **Karavai**, **Bliny** *(and **Bliny with Caviar**)*, **Kulich**, **Olivier Salad**, **Herring Under a Fur Coat**, **Kutia**, **Pryaniki**, **Cozonac**, **Banitsa** *(gives a New Year fortune)*, **Pitka** *(hidden lucky coin)*, and fish dishes (**Ukha**, **Kulebyaka**, **Zalivnoe**, **Fish Cutlets**, **Smoked/Cured Fish**). Most meals and pots can be placed directly on tables.

---

## Hearth & Russian Banya

- **Pech Stove:** 2×2×2 masonry stove vented with a **Chimney** (no chimney fills the room with smoke and cooks at half speed). Heats sealed rooms, bakes clay-pot dishes, and dries soaked winter clothes in its warm niches.
- **Samovar:** Fill with water, stoke with coal or charcoal, and boil 10 mugs of **Samovar Tea** (pair with **Pryaniki** for extra Hearth Glow).
- **Russian Banya:** Build a sealed steam room with a **Banya Door**, **Banya Benches**, and a **Kamenka Sauna Stove** (supports vented *white banya* or unvented *black banya*). Splash water on hot stones for steam and soak **Birch** (heals & warms), **Oak** (Resistance), or **Nettle** (Strength & Haste) **Veniks** to steam yourself or friends.
- **Contrast Rounds:** Alternate heat rounds with cold contrast — an **Ushat** cold-water tub, snow, or an icy **Prorub** plunge — for *Hardened* and regeneration buffs. Equip a **Banya Towel** to slow overheating and cool off faster.

---

## Winter Ice Fishing

- **Ice Holes & Shelters:** Drill **Ice Holes** in thick lake ice with an **Ice Auger** (watch out for Thin Ice), set down a **Folding Ice Stool**, or pop up a dyeable 3×3×3 windproof **Ice Fishing Tent** over your holes.
- **Rods, Lures & Tip-Ups:** Customize an **Ice Fishing Rod** with lures (**Mormyshka**, **Blesna**, **Stukalka**) and bait (*grain, berries, insects, live fish*), or leave baited **Tip-Up Flags (Zherlitsa)** on open holes that snap up when a predator strikes.
- **Reeling & Catches:** Keep tension in the green zone during fish surges across 4 lake depths (*Shallows, Mid-Water, Drop-off, Deep Lake*) to land **Winter Perch**, **Frost Smelt**, **Northern Pike**, **Winter Burbot**, and **Royal Sturgeon** — complete with catch weights, Trophy variants, **Fish Trophy Plaques**, catch-and-release, and **Black Caviar**.

---

## Winter Sports, Rituals & Music

- **Pond Hockey & Curling:** Play frozen-lake hockey with physics-driven **Pucks**, animated **Hockey Sticks**, **3×2 Goal Nets** with scoreboard GUI, Red/Blue team gear & flags, **Rink Zone** snow clearing, and **Curling Stones**.
- **Brass Gramophone & Light Sync:** Play **6 music rolls** and sync linked **Garland Controllers** and antlers to the beat, plus a rare **Christmas Survival** theme & Jukebox disc.
- **Mailbox, Advent Calendar & Rituals:** Send **Wishlist Letters** in a **Festive Mailbox** (or receive Red-Stamped **DENIED** letters), pack 24-door **Advent Calendars**, pop **Christmas Crackers**, and celebrate **Midnight Chimes** and **Maslenitsa**.

---

## Wildlife, Greenhouses & Winter Almanac

- **Living Wildlife & Folklore:** Attract **Bullfinches** to **Bird Feeders**, befriend **Domovoi & Bannik** hearth/banya spirits, wind up **Nutcracker Guardians**, fend off **Blizz-Wisps**, dress **Friendly Snowmen**, and trade with the **Winter Peddler**.
- **Greenhouses & 3×3×3 Ice Cellars:** Keep winter crops and **Clementines** growing with a **Greenhouse Heater**, split/season firewood on a **Chopping Block**, and chill **Stroganina**, **Kholodets**, and **Plombir** in a **3×3×3 Ice Cellar**.
- **Winter Almanac & Worldgen:** Browse the 9-chapter illustrated **Winter Almanac** (live recipes & 3D multiblock blueprints), unlock **126 advancements**, and explore 4 new winter landmarks.

---

## Seasonal Events (Naughty or Nice & Ded Moroz)

- **Naughty or Nice:** **Santa's Ledger** tracks deeds for nightly Stocking/Tree deliveries (gifts, **Cursed Coal**, **Evil Snowmen**, or **Krampus** raids).
- **Ded Moroz & Snegurochka:** Arrive seasonally by **Troika** with the *Morozko* trial (`/moroz answer warm|cold`) and **Posokh (Frost Staff)**.

<details>
<summary><b>Commands</b></summary>

| Command | Description |
| :--- | :--- |
| `/christmas season status` | Show date, season mode, weather phase, snow depth, and temperature. |
| `/christmas season mode <always_on\|december_only\|winter\|off>` | Set when winter is active. |
| `/christmas season weather <clear\|light_snow\|heavy_snow\|blizzard\|blizzard_easing\|calm>` | Change weather phase. |
| `/christmas season snow <depth>` / `cold <value>` | Set snow depth or cold intensity. |
| `/christmas season sleigh` | Trigger a sky sleigh flyover. |
| `/christmas season date <yyyy-mm-dd\|clear>` | Override or clear seasonal date. |
| `/christmas hardmode [on\|off]` | Toggle Hard Winter mode. |
| `/christmas status [player]` | Check karma score and recent deeds. |
| `/christmas set\|add\|reset <player> ...` | Edit or reset Naughty/Nice score. |
| `/christmas trigger <player> [auto\|gift\|coal\|snowmen\|krampus]` | Trigger a delivery or raid. |
| `/christmas moroz visit\|reset [player]` | Start a Ded Moroz visit or reset cooldown. |
| `/moroz answer <warm\|cold>` | Answer Ded Moroz during his trial. |

</details>

---

## Music & Credits

- **Original Music (`Christmas Survival` theme & music disc):** Composed by **klanossxx** — [https://t.me/klanossxx](https://t.me/klanossxx)

---

## Download & Build

Download `.jar` files from [**GitHub Releases**](https://github.com/YatzCore/christmas-survival/releases), or build from source with **Java 21**:

```bash
./gradlew :common:test
./gradlew :neoforge:build
./gradlew :fabric:build
```

Output jars are placed in `neoforge/build/libs/` and `fabric/build/libs/`.

Licensed under [CC BY-NC-SA 4.0](LICENSE) (Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International).
