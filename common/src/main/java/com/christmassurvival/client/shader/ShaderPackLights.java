package com.christmassurvival.client.shader;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.config.ModConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Coloured light for the mod's garlands and lit tree under Complementary-family shader packs (Complementary
 * Reimagined / Unbound, Rethinking Voxels), with nothing for the player to patch.
 *
 * <p>These packs only give coloured light to blocks listed in their {@code shaders/block.properties}, under the
 * IDs of vanilla lights. As Iris reads that file, our blocks are added (in memory, the pack itself is never
 * changed) to the coloured-candle ID of each glow colour. Packs where coloured light is an option, off by default,
 * get it switched on once (only settings the player never set), and the player is told.
 */
public final class ShaderPackLights {
    private ShaderPackLights() {}

    private static final String MARK = ChristmasSurvival.MOD_ID + ":";
    /** Entries from before the mod was renamed (patched packs still carry them). */
    private static final String OLD_MARK = "naughtyornice:";

    /** Coloured-candle block IDs of Complementary-family packs, by our glow colour. */
    static final Map<String, String> CANDLE_IDS = new LinkedHashMap<>();
    static {
        CANDLE_IDS.put("red", "10902");
        CANDLE_IDS.put("orange", "10904");
        CANDLE_IDS.put("gold", "10906");
        CANDLE_IDS.put("green", "10910");
        CANDLE_IDS.put("cyan", "10912");
        CANDLE_IDS.put("blue", "10916");
        CANDLE_IDS.put("purple", "10918");
        CANDLE_IDS.put("pink", "10922");
    }

    /** Pack options that turn coloured light on, set only where the pack has them and the player never chose. */
    static final Map<String, String> LIGHT_OPTIONS = new LinkedHashMap<>();
    static {
        LIGHT_OPTIONS.put("COLORED_LIGHTING", "128"); // the lightest voxel-light setting the packs offer
        LIGHT_OPTIONS.put("COLORED_CANDLE_LIGHT", "true");
    }

    private static volatile boolean announced;
    private static volatile String pendingMessagePack;

    /** Our entries for one glow colour (lights switched off by a Garland Controller cast nothing). */
    static String entriesFor(String glow) {
        StringBuilder sb = new StringBuilder();
        for (String block : new String[]{"wall_christmas_lights", "garland_light_node", "christmas_tree:lit=true", "christmas_tree_part:lit=true"}) {
            for (String power : new String[]{"dim", "full"}) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(MARK).append(block).append(":glow=").append(glow).append(":power=").append(power);
            }
        }
        if ("cyan".equals(glow)) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(MARK).append("ice_lantern");
        }
        if ("gold".equals(glow)) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(MARK).append("carved_ice_lantern");
        }
        return sb.toString();
    }

    /**
     * The pack's block.properties with our blocks added to each coloured-candle ID (right after {@code block.N=},
     * so line continuations stay intact); stale entries of ours are dropped first. Unchanged when the pack doesn't
     * have all eight candle IDs (not a Complementary-family pack).
     */
    public static String inject(String text) {
        if (text == null) return null;
        for (String id : CANDLE_IDS.values()) {
            if (!Pattern.compile("(?m)^\\s*block\\." + id + "\\s*=").matcher(text).find()) return text;
        }
        String cleaned = text.replaceAll("[ \\t]*(?:" + Pattern.quote(MARK) + "|" + Pattern.quote(OLD_MARK) + ")[^\\s\\\\]+", "");
        String out = cleaned;
        for (Map.Entry<String, String> e : CANDLE_IDS.entrySet()) {
            Matcher m = Pattern.compile("(?m)^(\\s*block\\." + e.getValue() + "\\s*=)[ \\t]*").matcher(out);
            out = m.replaceAll("$1" + Matcher.quoteReplacement(entriesFor(e.getKey()) + " "));
        }
        // Use the pack's own material IDs. Different releases can renumber the ice and snow lines.
        out = addMaterial(out, "ice", "ice_sculpture", "carved_ice");
        return addMaterial(out, "snow_block", "snow_sculpture", "carved_snow");
    }

    private static String addMaterial(String text, String vanilla, String sculpture, String carved) {
        Matcher material = Pattern.compile("(?m)^(\\h*block\\.\\d+\\h*=\\h*(?:minecraft:)?"
                + vanilla + ")(?=\\s|$)").matcher(text);
        return material.replaceFirst("$1 " + MARK + sculpture + " " + MARK + carved);
    }

    /** Called by the Iris hook with each properties file it reads. */
    public static String onIrisReadProperties(String name, String text) {
        if (text == null || !"block.properties".equals(name)) return text;
        if (!ModConfig.get().shaderColoredLights) return text;
        String out = inject(text);
        if (!out.equals(text) && !announced) {
            announced = true;
            ChristmasSurvival.LOGGER.info("Shader pack: added Christmas Survival lights to the coloured-light block IDs");
        }
        return out;
    }

    /**
     * Called by the Iris hook before it reads a pack's settings file ({@code shaderpacks/<pack>.txt}): the first
     * time a supported pack is seen, its coloured-light options are switched on (only those it has and the player
     * never set). Remembered in the mod config, so a player who turns them off keeps them off.
     */
    public static void beforeIrisReadsSettings(Path settingsTxt) {
        try {
            ModConfig cfg = ModConfig.get();
            if (!cfg.shaderColoredLights || settingsTxt == null) return;
            String txtName = settingsTxt.getFileName().toString();
            if (!txtName.endsWith(".txt")) return;
            String packName = txtName.substring(0, txtName.length() - 4);
            if (cfg.shaderPacksSetUp.contains(packName)) return;
            Path pack = settingsTxt.resolveSibling(packName);
            if (!Files.exists(pack)) return;

            List<String> defined = optionsDefinedBy(pack);
            if (defined == null) return; // not a pack we know
            cfg.shaderPacksSetUp.add(packName);

            Properties settings = new Properties();
            if (Files.exists(settingsTxt)) {
                try (InputStream in = Files.newInputStream(settingsTxt)) {
                    settings.load(in);
                }
            }
            List<String> turnedOn = new ArrayList<>();
            for (Map.Entry<String, String> opt : LIGHT_OPTIONS.entrySet()) {
                if (defined.contains(opt.getKey()) && !settings.containsKey(opt.getKey())) {
                    settings.setProperty(opt.getKey(), opt.getValue());
                    turnedOn.add(opt.getKey());
                }
            }
            if (!turnedOn.isEmpty()) {
                try (OutputStream out = Files.newOutputStream(settingsTxt)) {
                    settings.store(out, null);
                }
                ChristmasSurvival.LOGGER.info("Shader pack {}: switched on {} for Christmas Survival's coloured lights", packName, turnedOn);
                pendingMessagePack = packName;
            }
            ModConfig.saveCurrent();
        } catch (Throwable t) {
            ChristmasSurvival.LOGGER.warn("Could not set up shader pack settings at {}: {}", settingsTxt, t.toString());
        }
    }

    private static Object loggedIdMap;
    private static boolean idLogFailed;

    /**
     * Once per loaded shader pack: logs the block IDs Iris gave a lit state of each light block (a coloured-candle ID
     * 10902..10922 means the pack sees it as a coloured light). Read by reflection; Iris isn't a dependency.
     */
    @SuppressWarnings("unchecked")
    public static void logAssignedIds() {
        if (idLogFailed || !com.christmassurvival.client.ShaderCompat.isShaderPackActive()) return;
        try {
            Class<?> c = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
            Object settings = c.getField("INSTANCE").get(null);
            Object ids = c.getMethod("getBlockStateIds").invoke(settings);
            if (ids == null || ids == loggedIdMap) return;
            loggedIdMap = ids;
            Map<net.minecraft.world.level.block.state.BlockState, Integer> map =
                    (Map<net.minecraft.world.level.block.state.BlockState, Integer>) ids;
            var glow = com.christmassurvival.block.WallLightsBlock.GLOW;
            var power = com.christmassurvival.block.LightPower.PROPERTY;
            var red = com.christmassurvival.block.LightGlow.RED;
            var full = com.christmassurvival.block.LightPower.FULL;
            Map<String, net.minecraft.world.level.block.state.BlockState> probes = new LinkedHashMap<>();
            probes.put("wall_christmas_lights", com.christmassurvival.registry.ModBlocks.WALL_CHRISTMAS_LIGHTS.get()
                    .defaultBlockState().setValue(glow, red).setValue(power, full));
            probes.put("garland_light_node", com.christmassurvival.registry.ModBlocks.GARLAND_LIGHT_NODE.get()
                    .defaultBlockState().setValue(glow, red).setValue(power, full));
            probes.put("christmas_tree", com.christmassurvival.registry.ModBlocks.CHRISTMAS_TREE.get().defaultBlockState()
                    .setValue(com.christmassurvival.block.ChristmasTreeBlock.LIT, true).setValue(glow, red).setValue(power, full));
            probes.put("christmas_tree_part", com.christmassurvival.registry.ModBlocks.CHRISTMAS_TREE_PART.get().defaultBlockState()
                    .setValue(com.christmassurvival.block.ChristmasTreePartBlock.LIT, true).setValue(glow, red).setValue(power, full));
            StringBuilder sb = new StringBuilder();
            for (var e : probes.entrySet()) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(e.getKey()).append('=').append(map.containsKey(e.getValue()) ? map.get(e.getValue()) : "none");
            }
            ChristmasSurvival.LOGGER.info("Shader pack block IDs for red lights (10902 = coloured): {}", sb);
        } catch (Throwable t) {
            idLogFailed = true;
            ChristmasSurvival.LOGGER.info("Could not read the shader pack's block IDs: {}", t.toString());
        }
    }

    /** The pack whose settings were just switched on, once (for a chat note), or null. */
    public static String takePendingMessage() {
        String p = pendingMessagePack;
        pendingMessagePack = null;
        return p;
    }

    /**
     * Which of {@link #LIGHT_OPTIONS} the pack defines, or null if it isn't a Complementary-family pack (no
     * coloured-candle IDs in its block.properties). An empty list: supported, nothing to switch on.
     */
    static List<String> optionsDefinedBy(Path pack) throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        if (Files.isDirectory(pack)) {
            try (Stream<Path> s = Files.walk(pack.resolve("shaders"))) {
                for (Path p : (Iterable<Path>) s::iterator) {
                    String n = p.toString();
                    if (n.endsWith(".glsl") || n.endsWith(".properties")) {
                        files.put(pack.relativize(p).toString().replace('\\', '/'), Files.readString(p, StandardCharsets.UTF_8));
                    }
                }
            }
        } else {
            try (ZipFile zip = new ZipFile(pack.toFile())) {
                var en = zip.entries();
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    String n = e.getName();
                    if (!e.isDirectory() && n.startsWith("shaders/") && (n.endsWith(".glsl") || n.endsWith(".properties"))) {
                        try (InputStream in = zip.getInputStream(e)) {
                            files.put(n, new String(in.readAllBytes(), StandardCharsets.UTF_8));
                        }
                    }
                }
            }
        }
        String block = files.get("shaders/block.properties");
        if (block == null || inject(block).equals(block) && !block.contains(MARK)) return null;
        List<String> defined = new ArrayList<>();
        for (String opt : LIGHT_OPTIONS.keySet()) {
            Pattern def = Pattern.compile("#\\s*define\\s+" + opt + "\\b");
            for (String src : files.values()) {
                if (def.matcher(src).find()) {
                    defined.add(opt);
                    break;
                }
            }
        }
        return defined;
    }
}
