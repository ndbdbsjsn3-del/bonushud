package pl.bonushud;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zapamiętuje topki z hologramów i pokazuje miejsce uderzonego gracza. */
public final class Tops {
    static int boxX, boxY, boxW, boxH;
    private static int ticks;
    private static String target;
    private static long hitAt;

    private record Hologram(Vec3d pos, String text) {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof PlayerEntity other) {
                target = other.getGameProfile().getName();
                hitAt = Util.getMeasuringTimeMs();
            }
            return ActionResult.PASS;
        });
    }

    private static String server() {
        ServerInfo info = MinecraftClient.getInstance().getCurrentServerEntry();
        return info == null ? "singleplayer" : info.address;
    }

    /** Co 2 sekundy czyta hologramy w pobliżu. */
    public static void tick(MinecraftClient client) {
        if (!BonusHud.config.topEnabled || client.world == null || ++ticks % 40 != 0) return;
        List<Hologram> holograms = new ArrayList<>();
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof DisplayEntity.TextDisplayEntity display && display.getData() != null) {
                holograms.add(new Hologram(entity.getPos(), display.getData().text().getString()));
            } else if (entity instanceof ArmorStandEntity && entity.getCustomName() != null) {
                holograms.add(new Hologram(entity.getPos(), entity.getCustomName().getString()));
            }
        }
        boolean changed = false;
        for (Hologram hologram : holograms) {
            Map<String, Integer> rows = TopParser.rows(hologram.text());
            if (rows.isEmpty()) continue;
            String category = TopParser.category(hologram.text());
            // nagłówek bywa osobnym hologramem: bierzemy najbliższy
            double best = 64;
            if (category == null) {
                for (Hologram title : holograms) {
                    String found = TopParser.category(title.text());
                    double distance = title.pos().squaredDistanceTo(hologram.pos());
                    if (found != null && distance < best) {
                        best = distance;
                        category = found;
                    }
                }
            }
            if (category == null) continue;
            Map<String, Integer> saved = BonusHud.config.tops
                    .computeIfAbsent(server(), s -> new HashMap<>())
                    .computeIfAbsent(category, s -> new HashMap<>());
            for (Map.Entry<String, Integer> row : rows.entrySet()) {
                if (row.getValue().equals(saved.get(row.getKey()))) continue;
                saved.values().removeIf(row.getValue()::equals);
                saved.put(row.getKey(), row.getValue());
                changed = true;
            }
        }
        if (changed) BonusHud.config.save();
    }

    public static int savedPlayers() {
        Map<String, Map<String, Integer>> all = BonusHud.config.tops.get(server());
        if (all == null) return 0;
        return (int) all.values().stream().flatMap(m -> m.keySet().stream()).distinct().count();
    }

    public static void draw(DrawContext ctx) {
        boxW = 0;
        boxH = 0;
        Config c = BonusHud.config;
        if (!c.topEnabled || target == null) return;
        if (Util.getMeasuringTimeMs() - hitAt > c.topSeconds * 1000L) return;

        List<String> lines = new ArrayList<>();
        Map<String, Map<String, Integer>> all = c.tops.get(server());
        if (all != null) {
            all.forEach((category, places) -> {
                Integer place = places.get(target.toLowerCase());
                if (place != null) lines.add("#" + place + " " + category);
            });
        }
        if (lines.isEmpty()) lines.add("poza zapisanymi topkami");
        panel(ctx, target, lines);
    }

    public static void preview(DrawContext ctx) {
        boxW = 0;
        boxH = 0;
        if (BonusHud.config.topEnabled) panel(ctx, "Gracz", List.of("#3 Zabójstwa", "#7 ELO"));
    }

    private static void panel(DrawContext ctx, String name, List<String> lines) {
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = BonusHud.config;
        Text title = Hud.text(name);
        int width = client.textRenderer.getWidth(title) + 14;
        for (String line : lines) {
            width = Math.max(width, client.textRenderer.getWidth(Hud.text(line)) + 14);
        }
        int height = 20 + lines.size() * 11;
        float scale = c.topScale / 100f;
        boxX = (int) ((ctx.getScaledWindowWidth() - width * scale) * c.topX);
        boxY = (int) ((ctx.getScaledWindowHeight() - height * scale) * c.topY);
        boxW = (int) (width * scale);
        boxH = (int) (height * scale);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(boxX, boxY, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        if (c.topBg) Hud.rounded(ctx, 0, 0, width, height, 5, (c.topAlpha * 255 / 100) << 24);
        ctx.drawText(client.textRenderer, title, 7, 5, 0xFFFFFFFF, c.shadow);
        int color = 0xFF000000 | (c.topR << 16) | (c.topG << 8) | c.topB;
        int y = 17;
        for (String line : lines) {
            ctx.drawText(client.textRenderer, Hud.text(line), 7, y, color, c.shadow);
            y += 11;
        }
        ctx.getMatrices().pop();
    }
}
