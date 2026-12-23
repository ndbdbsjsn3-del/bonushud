package pl.bonushud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Eventówki, które gracz pokazał w rękach lub na sobie (tylko do wyjścia z gry). */
public final class EventItems {
    private static final Map<UUID, Map<String, ItemStack>> SEEN = new HashMap<>();

    public static void scan(PlayerEntity player, Function<ItemStack, List<String>> tooltip) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.isEmpty() || !BonusParser.isEvent(tooltip.apply(stack))) continue;
            SEEN.computeIfAbsent(player.getUuid(), id -> new LinkedHashMap<>())
                    .put(stack.getName().getString(), stack.copy());
        }
    }

    public static void draw(DrawContext ctx, PlayerEntity player) {
        Map<String, ItemStack> items = SEEN.get(player.getUuid());
        if (items != null) draw(ctx, items.values());
    }

    public static void draw(DrawContext ctx, Collection<ItemStack> items) {
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = BonusHud.config;
        int count = Math.min(9, items.size());
        int width = count * 18 + 6;
        float scale = c.eventScale / 100f;
        float panel = (float) c.scale;
        int x = (int) ((ctx.getScaledWindowWidth() - width * scale) * c.posX);
        int top = (int) ((ctx.getScaledWindowHeight() - 36 * panel) * c.posY);
        // pod panelem, a gdy brakuje miejsca to nad nim
        int y = top + (int) (40 * panel);
        if (y + 22 * scale > ctx.getScaledWindowHeight()) y = top - (int) (26 * scale);

        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        int bg = ((int) (c.bgAlpha * 255) << 24) | (c.bgR << 16) | (c.bgG << 8) | c.bgB;
        Hud.rounded(ctx, 0, 0, width, 22, 5, bg);
        int i = 0;
        for (ItemStack stack : items) {
            if (i == count) break;
            ctx.drawItem(stack, 4 + i * 18, 3);
            i++;
        }
        ctx.getMatrices().pop();
    }
}
