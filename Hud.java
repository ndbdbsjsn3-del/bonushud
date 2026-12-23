package pl.bonushud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Wygląd HUD-a: zaokrąglony panel, głowa gracza, pasek i poświata. */
public final class Hud {
    private static final double MAX_BONUS = 53;
    private static final int HEIGHT = 36;
    private static double shown;
    private static long last;
    /** Ostatnie położenie na ekranie, do przeciągania w menu. */
    static int boxX, boxY, boxW, boxH;

    public static void draw(DrawContext ctx, String name, String bonus, String kills,
            AbstractClientPlayerEntity player) {
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = BonusHud.config;

        double value = 0;
        if (bonus != null) value = Double.parseDouble(bonus.replace("%", "").replace(',', '.'));
        long now = Util.getMeasuringTimeMs();
        shown += (value - shown) * Math.min(1, (now - last) / 120.0);
        last = now;

        Text title = text(name);
        // kolor procentu: do 30 biały, od 30 jaskrawożółty, od 50 ciemnożółty i pogrubiony
        boolean top = value >= 50;
        int percentColor = bonus == null ? 0xFF8A8F9C : top ? 0xFFD9A300 : value >= 30 ? 0xFFFFFF00 : 0xFFFFFFFF;
        Text percent = text(bonus == null ? "brak" : "+" + bonus);
        if (top) percent = percent.copy().formatted(Formatting.BOLD);
        Text label = text(kills == null ? "BONUS DMG"
                : Long.parseLong(kills) >= 250 ? "ZABÓJSTWA: FULL" : "ZABÓJSTWA: " + kills);
        int nameWidth = Math.max(client.textRenderer.getWidth(title), client.textRenderer.getWidth(label));
        int width = Math.max(130, 34 + nameWidth + 12 + client.textRenderer.getWidth(percent) + 8);

        float scale = (float) c.scale;
        int x = (int) ((ctx.getScaledWindowWidth() - width * scale) * c.posX);
        int y = (int) ((ctx.getScaledWindowHeight() - HEIGHT * scale) * c.posY);

        boxX = x;
        boxY = y;
        boxW = (int) (width * scale);
        boxH = (int) (HEIGHT * scale);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(scale, scale, 1);

        int accent = accent(0);
        for (int i = 4; c.glow && i >= 1; i--) {
            rounded(ctx, -i, -i, width + i * 2, HEIGHT + i * 2, 5 + i, (0x12 << 24) | accent);
        }
        int bg = ((int) (c.bgAlpha * 255) << 24) | (c.bgR << 16) | (c.bgG << 8) | c.bgB;
        rounded(ctx, 0, 0, width, HEIGHT, 5, bg);

        if (player != null) {
            PlayerSkinDrawer.draw(ctx, player.getSkinTextures(), 6, 6, 22);
        } else {
            rounded(ctx, 6, 6, 22, 22, 3, 0xFF000000 | accent);
        }
        ctx.drawText(client.textRenderer, title, 34, 6, 0xFFFFFFFF, c.shadow);
        ctx.drawText(client.textRenderer, label, 34, 18, 0xFF8A8F9C, false);
        ctx.drawText(client.textRenderer, percent,
                width - 8 - client.textRenderer.getWidth(percent), 12, percentColor, c.shadow);

        int barWidth = width - 12;
        int filled = (int) (barWidth * Math.max(0, Math.min(1, shown / MAX_BONUS)));
        ctx.fill(6, HEIGHT - 5, 6 + barWidth, HEIGHT - 3, 0x50FFFFFF);
        for (int i = 0; i < filled; i++) {
            ctx.fill(6 + i, HEIGHT - 5, 7 + i, HEIGHT - 3, 0xFF000000 | accent(i));
        }
        ctx.getMatrices().pop();
    }

    static Text text(String s) {
        Identifier font = BonusHud.config.mcFont
                ? Identifier.ofVanilla("default")
                : Identifier.of("bonushud", "ui");
        return Text.literal(s).setStyle(Style.EMPTY.withFont(font));
    }

    static int accent(int offset) {
        Config c = BonusHud.config;
        if (!c.rainbow) return (c.textR << 16) | (c.textG << 8) | c.textB;
        float hue = (Util.getMeasuringTimeMs() % 4000) / 4000f + offset / 260f;
        return java.awt.Color.HSBtoRGB(hue, 0.65f, 1f) & 0xFFFFFF;
    }

    static void rounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
    }
}
