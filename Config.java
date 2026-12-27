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

    // general
    public boolean thai = true;
    public boolean alerts = true;
    public boolean outAlerts = false;
    public boolean achievement = true;
    public boolean sound = true;
    public boolean clickSound = true;
    public int volume = 60;
    public boolean shake = true;
    public boolean chatHighlight = true;
    public boolean chatButtons = true;
    public boolean tieRefunds = true;
    public String confirmFrom = "100M";

    // tiers
    public String bigFrom = "500M";
    public String legendaryFrom = "1B";
    public String mythicFrom = "5B";
    public int cardSeconds = 5;

    // look
    public int menuSize = 100;
    public boolean blur = true;
    public boolean snow = true;
    public int color1 = 0x7DD3FC;
    public int color2 = 0x3B82F6;

    // overlay: position 0 top-left, 1 top-centre, 2 top-right, 3 bottom-left, 4 bottom-right
    public boolean statsHud = true;
    public int statsPos = 1;
    public int statsSize = 75;
    public int auctionPos = 0;
    public int auctionSize = 100;
    public int cardSize = 100;

    // auction
    public int auctionSeconds = 60;
    public String minBid = "10K";
    public String maxBid = "0";
    public boolean extend = true;
    public int extendWindow = 10;
    public int extendBy = 5;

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
