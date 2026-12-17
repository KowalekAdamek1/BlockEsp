package dev.blockesp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config {
    public static class Entry {
        public boolean on;
        public int color; // 0xRRGGBB

        public Entry(boolean on, int color) {
            this.on = on;
            this.color = color;
        }
    }

    public boolean enabled = true;
    public boolean fill = true;
    public boolean tracers = true;
    public boolean pulse = true;
    public int range = 128;
    public int lineWidth = 2;
    public Map<String, Entry> blocks = defaults();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance = new Config();

    private static Map<String, Entry> defaults() {
        Map<String, Entry> m = new LinkedHashMap<>();
        m.put("minecraft:bee_nest", new Entry(true, 0xFFC800));
        m.put("minecraft:beehive", new Entry(true, 0xFF8A00));
        m.put("minecraft:diamond_ore", new Entry(false, 0x33E6FF));
        m.put("minecraft:deepslate_diamond_ore", new Entry(false, 0x33E6FF));
        m.put("minecraft:ancient_debris", new Entry(false, 0xFF7A33));
        m.put("minecraft:spawner", new Entry(false, 0xFF3D6E));
        m.put("minecraft:chest", new Entry(false, 0xFFC233));
        m.put("minecraft:ender_chest", new Entry(false, 0xB24DFF));
        m.put("minecraft:emerald_ore", new Entry(false, 0x33FF77));
        m.put("minecraft:gold_ore", new Entry(false, 0xFFE14D));
        m.put("minecraft:iron_ore", new Entry(false, 0xE8C4A8));
        return m;
    }

    public static Config get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("blockesp.json");
    }

    public static void load() {
        try {
            if (Files.exists(path())) {
                Config c = GSON.fromJson(Files.readString(path()), Config.class);
                if (c != null && c.blocks != null) instance = c;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[BlockESP] Błąd configu: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[BlockESP] Nie można zapisać: " + e);
        }
    }
}
