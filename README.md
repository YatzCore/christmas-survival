# Christmas Survival

<p align="center">
  <b>Branch Editions:</b><br />
  <a href="https://github.com/YatzCore/christmas-survival/tree/main">Multi-Loader Source (<code>main</code>)</a> |
  <a href="https://github.com/YatzCore/christmas-survival/tree/neoforge">NeoForge 1.21.1 (<code>neoforge</code>)</a> |
  <a href="https://github.com/YatzCore/christmas-survival/tree/fabric">Fabric 1.21.1 (<code>fabric</code>)</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-brightgreen?style=flat-square" alt="Minecraft 1.21.1" />
  <img src="https://img.shields.io/badge/Loaders-NeoForge%20%7C%20Fabric-orange?style=flat-square" alt="Loaders: NeoForge | Fabric" />
  <img src="https://img.shields.io/badge/Java-21-red?style=flat-square" alt="Java 21" />
  <img src="https://img.shields.io/badge/Shaders-Complementary%20Unbound-blueviolet?style=flat-square" alt="Complementary Unbound Support" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow?style=flat-square" alt="MIT License" /></a>
</p>

---

**A cozy, atmospheric winter survival and holiday building mod for Minecraft 1.21.1.**

Watch late autumn give way to the first snowfall, frost ferns creep across your cabin windows, and snowdrift winds howl outside while a wood-fired Pech stove crackles indoors. String programmable Christmas lights across your village, steam in a sealed Russian banya, ice-fish on frozen lakes, dress up your pets, ride sleds and troikas — and keep one eye open, because Santa and Ded Moroz are still taking notes.

---

## Atmosphere & Winter Vibe

Christmas Survival is built around the contrast between the **biting cold outside** and a **warm, glowing hearth inside**:

- **Living Cabin Acoustics:** Real-time 3D environmental acoustics scan your shelter. Closing a door or sealing a room muffles a raging blizzard into a quiet indoor hush, glass windows let only a faint storm whisper through, and cracking open a door lets directional wind gusts and blowing snow rush inside.
- **Frost Ferns on Real Windows:** Glass panes separating a roofed room from the outdoors grow unique frost-fern patterns from the bottom corners upward as temperatures drop — freezing over completely during blizzards and melting back wherever a Pech stove, fireplace, or furnace warms the room.
- **Northern Lights & Sky Flyovers:** Clear winter nights bring shimmering **Aurora Borealis** ribbons across the sky alongside 3D flyovers of **Santa's Sleigh & Reindeer**.
- **Warm Hearths, Chimneys & Banyas:** Build a traditional **Pech Stove** vented with a **Chimney** to heat your home, cook clay-pot dishes (*borscht, kasha, ukha, pirozhki, karavai, bliny*), dry soaked winter clothes in its warm niches, and brew steaming mugs at a **Samovar**. Or seal up a **Russian Banya** with a **Kamenka** stone stove, splash water for steam, use **Birch, Oak, or Nettle Veniks**, and dash into an **Ushat** or icy **Prorub** lake hole for contrast buffs.
- **Festive Villages & Seasonal Visits:** Newly generated villages spawn decorated with lit trees, wreaths, and doorway garlands, while seasonal visits from **Ded Moroz & Snegurochka** bring winter riddles and gifts alongside Santa's nightly stockings and deliveries.

---

## Weather, Snow & Ice Physics

Winter arrives gradually rather than flipping a switch:

1. **Late-Autumn Prelude:** New worlds begin with a configurable autumn countdown (`winterPreludeDays`, default 3 days) with cooling nights, northern clouds rolling in, and a warning before the first snow falls.
2. **Six Dynamic Weather Phases:**
   - **Crisp Winter** — clear skies, crunching frost, and calm air.
   - **Light Snowfall** — gentle flurries dusting roofs and treetops.
   - **Heavy Snowfall** — thickening clouds, rising wind, and faster snow buildup.
   - **Blizzard** — howling whiteouts, blowing diagonal snow sheets, plummeting air temperatures, and reduced visibility (countered with **Snow Goggles** or **Rudolph's Nose**).
   - **Easing Blizzard** — winds die down as the storm breaks.
   - **After-Blizzard Calm** — sparkling stillness with frosty chimes and vivid auroras.
3. **Accumulating Snow & Canopy Frost:**
   - Snow piles up across terrain and roofs (up to 15 layers deep), forms windward drifts, and clears cleanly in wide swaths with **Snow Shovels** without breaking paths or blocks underneath.
   - **3D Canopy Shading:** Top snow-capped leaves turn crisp white, exposed outer boughs frost silver-evergreen, and inner branches keep deep shadow — while torches and campfires melt nearby leaf frost.
4. **Lakes, Thin Ice & Icicles:**
   - Open water freezes over into **Lake Ice** and treacherous cracking **Thin Ice** (safe to cross in felted **Valenki** boots, or outlined through **Snow Goggles**).
   - **Hanging Icicles** grow beneath snowy eaves; shatter full-grown ones without Silk Touch to claim an **Icicle Sword**.
5. **Thermal Survival:** Air temperature responds to weather, biome, altitude, shelter, wet clothing, and nearby heat sources. Monitor conditions with a held, worn, or wall-mounted **Thermometer** and toggle **Hard Winter** (`/christmas hardmode on`) if you want lethal frostbite and fiercer storms.

---

## Customization & Creative Systems

### Programmable Garlands & Light Groups
- **Drape Anywhere:** Hang **Christmas Lights**, **Festive Garland**, **Shimmering Tinsel**, **Festive Bows**, **Baubles**, **Ornaments**, or **Vintage Glass Ornaments** on walls, ceilings, trees — or sneak-click between any two points up to **24 blocks** apart to drape chained overhead strands.
- **Garland Controller:** Sneak-use on any placed lights or decorated tree to link them into a named group, then open the controller UI to tune:
  - **8 Animation Modes:** *Steady*, *Twinkle*, *Chase*, *Fade*, *Waves*, *Flash*, *Cycle*, and *Combo*.
  - **Color Palettes & Custom Swatches:** 8 built-in presets (*Classic, Warm White, Cool White, Red & Green, Candy Cane, Icy, Gold, Rainbow*) or build your own custom swatch sequence from 9 glow colors.
  - **Speed, Brightness & Power:** Live-preview sliders for animation speed and dimmer/full brightness, plus master power toggle.
  - **Password Protection:** Lock shared town or server light displays with a password.
- **Wearable Sync:** Wrap certain wearables and pet gear in Christmas lights, or sneak-use **Reindeer Antlers** on a linked light so your antler bulbs dance in sync with the group.

### Festive Fir Trees & Gift Wrapping
- **5 Growth Stages:** Plant a **Festive Fir Sapling** in a pot for a *Potted Mini Tree*, grow *Small → Medium → Big* with Bone Meal, or plant a 2×2 grid with **Frostbloom Fertilizer** for a *Huge Tree*.
- **7 Functional Tree Slots:** Mix and match Baubles, Ornaments, Tinsel, Garland, Lights, Ribbon Bows, and stage-matched Stars (**Small**, **Golden**, **Grand**, or **Crimson Star**) — each piece visibly renders on the 3D tree and grants delivery, loot, light, or regeneration perks.
- **Custom Gift Boxes:** Pack items, captured mobs, or prank hazards into **Paper**, **Wooden**, **Iron**, or **Reinforced Gift Boxes** with custom recipient names, gift notes, and disguised **Red, Green, Blue, or Gold Wrapping Paper**.

### Wardrobe, Stencils, Pet Outfits & Sleds
- **Dyeable Ugly Sweaters & Stencils:** Dye an **Ugly Sweater** any color and layer up to **3 stencil patterns** (*Snowflake, Reindeer, Creeper, Krampus, Evil Snowman, Christmas Tree*) in any dye colors — matching all 3 layers unlocks a themed bonus (freeze immunity, explosion resistance, snowball immunity, speed on snow, and more).
- **Dyeable & Functional Gear:** Customize **Knit Scarves**, **Mittens**, and **Pop-Up Ice Fishing Tents** with dyes; pair **Ushanka + Shuba + Valenki** to shrug off blizzards, skate across lakes with **Ice Skates**, glide over powder snow with **Snowshoes**, or pin face/necklace/charm/hand trinkets directly onto armor if you aren't using Accessories.
- **Pet Gear & Costumes:** Outfit wolves with **Reindeer Dog Onesies**, **Santa Paws Suits**, dyeable **Doggy Winter Parkas**, **Husky Sled-Dog Vests**, **Jingle Collars**, or **Harness Bells**; dress cats in **Elf**, **Cozy Knit Sweater**, **Snowman**, or **Little Krampus** costumes; equip horses/donkeys/mules with **Reindeer Tack**.
- **Winter Vehicles:** Slide on a **Ledyanka** saucer, hitch a dog team to a **Sled** (with optional **Sled Bells**), drive a 2-horse **Sleigh** or **Chest Sleigh**, ride an ornate 3-horse **Troika**, or take to the skies in **Santa's Flying Sleigh** (4 seats, 54-slot trunk, 5-reindeer team).

### Playstyle Presets & In-Game Settings
Switch the entire mod's feel in one click from the Settings screen (no config editing required):
- **Balanced Winter** *(Default)* — the full winter survival, weather, and holiday experience.
- **Normal** — softer cold buildup, fewer blizzards, shallower snow, faster fishing.
- **Cozy Builder** — no frost damage, no blizzards, no raids or block-breaking coal, gentle snow, easy fishing.
- **Harsh Survival** — faster frostbite, deeper drifts, frequent blizzards, hard-fighting trophy fish.
- **Purely Decorative** — just trees, lights, food, wearables, and sleds with cold, snow physics, and karma disabled.

---

## Recommended Mods & Shaders

### Required
| Mod | Loader | Notes |
| :--- | :--- | :--- |
| **NeoForge `21.1+`** | NeoForge | Required for the NeoForge build (`Minecraft 1.21.1`, `Java 21`) |
| **Fabric Loader `>= 0.16.0` + Fabric API** | Fabric | Required for the Fabric build (`Minecraft 1.21.1`, `Java 21`) |

### Recommended Companion Mods
- [**Sodium**](https://modrinth.com/mod/sodium) — Strongly recommended for smooth chunk meshing with snowy foliage, winter particles, and shader pipelines (thread-safe `LevelSlice` support built in).
- [**Accessories**](https://modrinth.com/mod/accessories) *(Wispforest)* — Gives festive trinkets (face, necklace, charm, hands) and **Santa's Sack** dedicated accessory slots instead of pinning them to armor.
- [**JEI (Just Enough Items)**](https://modrinth.com/mod/jei) — Displays custom recipe categories for the **Pech Stove**, **Pech Niche Drying**, **Samovar Brewing**, and **Winter Ice Fishing** catch tables.
- [**Mod Menu**](https://modrinth.com/mod/modmenu) *(Fabric)* — Adds a direct button to open the Christmas Survival Settings & Playstyle Preset screen (also accessible via keybind on both loaders).

### Shaders — Built for Complementary Unbound
Christmas Survival was **built specifically for Complementary Shaders - Unbound** via [**Iris Shaders**](https://modrinth.com/mod/iris) *(Fabric)* or **Oculus** *(NeoForge)*. Other shader packs will still work, though their lighting, sky blending, and festive glow will look worse than **Complementary Unbound**.

**Zero manual patching required:**
- Christmas Survival automatically registers its **Wall Christmas Lights**, **Draped Garland Nodes**, and **lit Festive Fir Trees** (across all 8 glow colors and dim/full brightness states) into Complementary's colored-candle voxel lighting IDs in memory as Iris loads the pack — your shader zip is never modified on disk.
- On first launch with Complementary Unbound (or another Complementary-family pack such as Complementary Reimagined / Rethinking Voxels), if colored lighting is off and you haven't overridden those shader options, the mod enables `COLORED_LIGHTING` and `COLORED_CANDLE_LIGHT` automatically (you can toggle **Shader Coloured Lights** off anytime in the mod or shader settings).
- Sky rendering adapts cleanly when a shader pack is active so **Complementary Unbound** keeps its own atmospheric sky, clouds, and storm lighting while **Santa's Flying Sleigh** remains visible overhead.

---

## Other Gameplay Highlights

- **Winter Ice Fishing:** Drill **Ice Holes** with an **Ice Auger**, pitch a dyeable **Pop-Up Ice Fishing Tent**, set **Tip-Up Flags (Zherlitsa)**, customize your **Ice Fishing Rod** with lures (*Mormyshka, Blesna, Stukalka*) and bait, and reel in **Winter Perch, Frost Smelt, Northern Pike, Winter Burbot**, and **Royal Sturgeon** across four lake depths (with weights, trophy plaques, and *Black Caviar / Kulebyaka / Zalivnoe / Ukha*).
- **Naughty or Nice & Midnight Visits:** Deeds are quietly tracked in **Santa's Ledger** across 5 tiers (*Santa's Favorite* down to *War Criminal*), affecting nightly **Christmas Stocking** / **Festive Fir Tree** deliveries — from rich gift boxes to **Cursed Coal**, **Evil Snowmen**, and **Krampus** raids (all individually toggleable or disabled via *Cozy Builder* / *Purely Decorative*).

<details>
<summary><b>Commands Reference</b></summary>

| Command | Description |
| :--- | :--- |
| `/christmas season status` | View current date, season mode, weather phase, snow depth, and climate. |
| `/christmas season mode <always_on\|december_only\|winter\|off>` | Configure seasonal activation mode. |
| `/christmas season weather <clear\|light_snow\|heavy_snow\|blizzard\|blizzard_easing\|calm>` | Switch the current winter weather phase. |
| `/christmas season snow <depth>` | Set global snow depth. |
| `/christmas season cold <value>` | Set cold band intensity. |
| `/christmas season sleigh` | Launch a sky sleigh flyover. |
| `/christmas season date <yyyy-mm-dd\|clear>` | Override or clear the seasonal calendar date. |
| `/christmas hardmode [on\|off]` | Toggle Hard Winter survival mode. |
| `/christmas status [player]` | Inspect karma score, tier, and recent deeds. |
| `/christmas set <player> <score>` / `add` / `reset` | Adjust or reset a player's Naughty/Nice score. |
| `/christmas trigger <player> [auto\|gift\|coal\|snowmen\|krampus]` | Manually trigger a delivery or raid. |
| `/christmas moroz visit [player]` / `reset [player]` | Start a Ded Moroz visit or reset his cooldown. |
| `/moroz answer <warm\|cold>` | Answer Ded Moroz during the Morozko trial (available to all players). |

</details>

---

## Installation & Building from Source

Download ready-to-play `.jar` files from [**GitHub Releases**](https://github.com/YatzCore/christmas-survival/releases), or build from source using **Java 21**:

```bash
# Run common unit tests
./gradlew :common:test

# Build NeoForge jar (from main or neoforge branch)
./gradlew :neoforge:build

# Build Fabric jar (from main or fabric branch)
./gradlew :fabric:build
```

Compiled jars are written to `neoforge/build/libs/` and `fabric/build/libs/`.

---

## License

This project is licensed under the [MIT License](LICENSE).
