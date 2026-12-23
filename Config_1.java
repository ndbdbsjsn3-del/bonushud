package pl.bonushud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public int textR = 255, textG = 85, textB = 85;
    public int bgR = 0, bgG = 0, bgB = 0;
    public double bgAlpha = 0.75;
    public double scale = 1.0;
    public double posX = 0.5, posY = 0.1;
    public boolean mcFont = false;
    public boolean rainbow = true;
    public boolean shadow = true;
    public boolean glow = true;
    public int guiR = 108, guiG = 123, guiB = 255;
    public int guiBgR = 16, guiBgG = 17, guiBgB = 23;
    public boolean guiRainbow = false;
    public int guiScale = 100;
    public boolean percentHud = true;
    public boolean showEvents = true;
    public int eventScale = 100;
    public boolean infoArmor = true, infoSword = true, infoCoords = true;
    public boolean infoIp = true, infoFps = true, infoPing = true;
    public int infoScale = 100;
    public boolean infoBg = false, duraPercent = false, itemsVertical = false;
    public int itemsScale = 100, menuAnim = 0;
    public boolean tpaEnabled = true, tpaText = true;
    public int tpaSound = 0, tpaPitch = 100, tpaVolume = 100;
    public boolean topEnabled = true, topBg = true;
    public int topR = 255, topG = 216, topB = 61, topScale = 100, topAlpha = 70, topSeconds = 5;
    public double topX = 0.5, topY = 0.25;
    public java.util.Map<String, java.util.Map<String, java.util.Map<String, Integer>>> tops = new java.util.HashMap<>();
    public double itemsX = 0.5, itemsY = 0.8;
    public double infoX = 0.01, infoY = 0.3;
    public boolean nameProtect = false;
    public String fakeName = "ByBubson";
    public String[] hotbar = new String[9];
    public boolean showOwn = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("bonushud.json");
    }

    public static Config load() {
        try {
            Config c = GSON.fromJson(Files.readString(file()), Config.class);
            if (c != null) return c;
        } catch (Exception ignored) {
            // brak pliku lub błąd: ustawienia domyślne
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[BonusHUD] Nie zapisano ustawien: " + e);
        }
    }
}
