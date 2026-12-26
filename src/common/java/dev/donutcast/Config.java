package dev.donutcast;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.donutcast.core.PaymentParser;
import dev.donutcast.core.Stats;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Saved to config/donutcast.json */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutcast.json");

    public boolean alerts = true;
    public boolean sound = true;
    public boolean statsHud = true;
    public int alertSeconds = 4;
    public int alertSize = 2;      // index into Overlay.ALERT_SIZES
    public int nameColor = 0;      // index into Overlay.COLORS
    public int inColor = 1;
    public int outColor = 2;
    public int statsCorner = 0;    // 0 top-left, 1 top-right, 2 bottom-left, 3 bottom-right
    public int auctionCorner = 1;
    public int auctionSeconds = 60;
    public String minBid = "1";
    public String maxBid = "0";
    public List<String> incomingPatterns = new ArrayList<>(PaymentParser.DEFAULT_IN);
    public List<String> outgoingPatterns = new ArrayList<>(PaymentParser.DEFAULT_OUT);
    public Stats stats = new Stats();

    public static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Config.class);
                if (c != null) return c;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[DonutCast] could not read config, using defaults: " + e.getMessage());
            try {
                Files.copy(FILE, FILE.resolveSibling("donutcast.json.bak"));
            } catch (IOException ignored) {
                // a backup already exists
            }
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[DonutCast] could not save config: " + e.getMessage());
        }
    }
}
