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

/** Panel informacyjny: zbroja i miecz z wytrzymałością, koordynaty, IP, FPS, ping. */
public final class InfoHud {
    static int boxX, boxY, boxW, boxH;

    public static void draw(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = BonusHud.config;
        boxW = 0;
        boxH = 0;
        if (client.player == null) return;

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

        List<ItemStack> items = new ArrayList<>();
        if (c.infoArmor) {
            for (EquipmentSlot slot : new EquipmentSlot[]{
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                items.add(client.player.getEquippedStack(slot));
            }
        }
        if (c.infoSword) items.add(client.player.getMainHandStack());
        items.removeIf(ItemStack::isEmpty);
        if (lines.isEmpty() && items.isEmpty()) return;

        int width = items.isEmpty() ? 0 : items.size() * 24 + 8;
        for (String line : lines) {
            width = Math.max(width, client.textRenderer.getWidth(Hud.text(line)) + 12);
        }
        int height = 8 + lines.size() * 11 + (items.isEmpty() ? 0 : 28);

        float scale = c.infoScale / 100f;
        int x = (int) ((ctx.getScaledWindowWidth() - width * scale) * c.infoX);
        int y = (int) ((ctx.getScaledWindowHeight() - height * scale) * c.infoY);
        boxX = x;
        boxY = y;
        boxW = (int) (width * scale);
        boxH = (int) (height * scale);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        int bg = ((int) (c.bgAlpha * 255) << 24) | (c.bgR << 16) | (c.bgG << 8) | c.bgB;
        Hud.rounded(ctx, 0, 0, width, height, 5, bg);
        ctx.fill(0, 5, 2, height - 5, 0xFF000000 | Hud.accent(0));

        int ly = 5;
        for (String line : lines) {
            ctx.drawText(client.textRenderer, Hud.text(line), 7, ly, 0xFFFFFFFF, c.shadow);
            ly += 11;
        }
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int ix = 6 + i * 24;
            ctx.drawItem(stack, ix + 2, ly);
            if (!stack.isDamageable()) continue;
            int left = stack.getMaxDamage() - stack.getDamage();
            float ratio = left / (float) stack.getMaxDamage();
            int color = ratio > 0.5f ? 0xFF55FF55 : ratio > 0.2f ? 0xFFFFD83D : 0xFFFF5555;
            String text = String.valueOf(left);
            int tx = ix + 10 - client.textRenderer.getWidth(Hud.text(text)) / 2;
            ctx.drawText(client.textRenderer, Hud.text(text), tx, ly + 17, color, c.shadow);
        }
        ctx.getMatrices().pop();
    }
}
