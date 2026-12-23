package pl.bonushud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Dwa osobne panele: informacje tekstowe oraz zbroja i miecz z wytrzymałością. */
public final class InfoHud {
    static int boxX, boxY, boxW, boxH;
    static int itemX, itemY, itemW, itemH;

    public static void draw(DrawContext ctx) {
        boxW = 0;
        boxH = 0;
        itemW = 0;
        itemH = 0;
        if (MinecraftClient.getInstance().player == null) return;
        drawText(ctx);
        drawItems(ctx);
    }

    private static void drawText(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = BonusHud.config;
        List<String> lines = new ArrayList<>();
        if (c.infoFps) lines.add("FPS: " + client.getCurrentFps());
        if (c.infoPing && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) lines.add("Ping: " + entry.getLatency() + " ms");
        }
        if (c.infoCoords) {
            BlockPos p = client.player.getBlockPos();
            lines.add("XYZ: " + p.getX() + " " + p.getY() + " " + p.getZ());
        }
        if (c.infoIp) {
            ServerInfo server = client.getCurrentServerEntry();
            lines.add("IP: " + (server == null ? "singleplayer" : server.address));
        }
        if (lines.isEmpty()) return;

        int width = 0;
        for (String line : lines) {
            width = Math.max(width, client.textRenderer.getWidth(Hud.text(line)) + 12);
        }
        int height = 8 + lines.size() * 11;
        float scale = c.infoScale / 100f;
        boxX = (int) ((ctx.getScaledWindowWidth() - width * scale) * c.infoX);
        boxY = (int) ((ctx.getScaledWindowHeight() - height * scale) * c.infoY);
        boxW = (int) (width * scale);
        boxH = (int) (height * scale);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(boxX, boxY, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        background(ctx, width, height);
        int y = 5;
        for (String line : lines) {
            ctx.drawText(client.textRenderer, Hud.text(line), 7, y, 0xFFFFFFFF, c.shadow);
            y += 11;
        }
        ctx.getMatrices().pop();
    }

    private static void drawItems(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = BonusHud.config;
        List<ItemStack> items = new ArrayList<>();
        if (c.infoArmor) {
            for (EquipmentSlot slot : new EquipmentSlot[]{
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                items.add(client.player.getEquippedStack(slot));
            }
        }
        if (c.infoSword) items.add(client.player.getMainHandStack());
        items.removeIf(ItemStack::isEmpty);
        if (items.isEmpty()) return;

        boolean vertical = c.itemsVertical;
        int width = vertical ? 54 : items.size() * 26 + 6;
        int height = vertical ? items.size() * 19 + 6 : 34;
        float scale = c.itemsScale / 100f;
        itemX = (int) ((ctx.getScaledWindowWidth() - width * scale) * c.itemsX);
        itemY = (int) ((ctx.getScaledWindowHeight() - height * scale) * c.itemsY);
        itemW = (int) (width * scale);
        itemH = (int) (height * scale);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(itemX, itemY, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        background(ctx, width, height);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int x = vertical ? 4 : 8 + i * 26;
            int y = vertical ? 4 + i * 19 : 3;
            ctx.drawItem(stack, x, y);
            if (!stack.isDamageable()) continue;
            int left = stack.getMaxDamage() - stack.getDamage();
            float ratio = left / (float) stack.getMaxDamage();
            int color = ratio > 0.5f ? 0xFF55FF55 : ratio > 0.2f ? 0xFFFFD83D : 0xFFFF5555;
            String text = c.duraPercent ? Math.round(ratio * 100) + "%" : String.valueOf(left);
            int tx = vertical ? x + 20 : x + 8 - client.textRenderer.getWidth(Hud.text(text)) / 2;
            int ty = vertical ? y + 4 : y + 19;
            ctx.drawText(client.textRenderer, Hud.text(text), tx, ty, color, c.shadow);
        }
        ctx.getMatrices().pop();
    }

    private static void background(DrawContext ctx, int width, int height) {
        Config c = BonusHud.config;
        if (!c.infoBg) return;
        int bg = ((int) (c.bgAlpha * 255) << 24) | (c.bgR << 16) | (c.bgG << 8) | c.bgB;
        Hud.rounded(ctx, 0, 0, width, height, 5, bg);
    }
}
