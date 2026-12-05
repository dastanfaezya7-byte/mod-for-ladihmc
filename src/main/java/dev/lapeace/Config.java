package dev.lapeace;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean title = true;
    public boolean fps = true;
    public boolean ping = true;
    public boolean coords = true;
    public boolean direction = true;
    public boolean clock = true;
    public boolean armor = true;
    public boolean rightSide = false;

    public boolean betDisplay = true;
    public boolean holdBets = true;
    public boolean sounds = true;
    public long minBet = 5_000_000L;
    public long bigBet = 100_000_000L;
    public int betColor = 0;
    public int betBackground = 2;
    public int betScale = 1;
    public int betX = 100;
    public int betY = 30;
    public Stats stats = new Stats();
    public int accent = 0xFF4C8DFF;
    public int opacity = 2;
    public boolean uiAnimations = true;
    public boolean bigAnimation = true;
    public int effectStyle = 0;
    public boolean vanillaSounds = false;
    public boolean hudTimer = true;
    public boolean hudProfit = true;
    public boolean hudBalance = true;
    public Auction auction = new Auction();
    public boolean autoBalance = true;
    public java.util.List<Bets.Bet> bets = new java.util.ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lapeace.json");
    }

    public static Config load() {
        try {
            if (Files.exists(file())) {
                Config loaded = GSON.fromJson(Files.readString(file()), Config.class);
                if (loaded != null) return loaded;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Lapeace] Could not load config: " + e.getMessage());
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Lapeace] Could not save config: " + e.getMessage());
        }
    }
}
