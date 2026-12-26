package dev.redvisual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Config {
    public static final class Module {
        public boolean enabled = true;
        public boolean background = true;
        public float scale = 1f;
        public int x, y;
        Module() {}
        Module(int x, int y) { this.x = x; this.y = y; }
    }

    public static final class Data {
        public int theme = 0;
        public boolean notifications = true;
        public Map<String, Module> modules = new LinkedHashMap<>();
    }

    public static final int[] THEMES = {0xFFFF3434, 0xFFB00020, 0xFFFF7A1A, 0xFFB45CFF, 0xFF35C8FF, 0xFFF4F4F4};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Data data = new Data();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("redvisual.json");
    }

    public static int accent() {
        return THEMES[Math.floorMod(data.theme, THEMES.length)];
    }

    public static void load() {
        try {
            if (Files.exists(file())) {
                Data loaded = GSON.fromJson(Files.readString(file()), Data.class);
                if (loaded != null && loaded.modules != null) data = loaded;
            }
        } catch (Exception e) {
            System.err.println("RedVisual: config not loaded: " + e);
        }
        String[] names = {"Watermark", "FPS", "Coordinates", "CPS", "Keystrokes", "Armor", "Potions", "Target", "Session"};
        int[][] pos = {{6, 6}, {6, 24}, {6, 42}, {6, 60}, {6, 80}, {6, 160}, {140, 6}, {140, 80}, {140, 120}};
        for (int i = 0; i < names.length; i++) {
            data.modules.putIfAbsent(names[i], new Module(pos[i][0], pos[i][1]));
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(data));
        } catch (Exception e) {
            System.err.println("RedVisual: config not saved: " + e);
        }
    }
}
