package pl.bonushud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class BonusHud implements ClientModInitializer {
    private static final double RANGE = 48;
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bonushud.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.bonushud"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new ConfigScreen());
        });
        HudRenderCallback.EVENT.register((context, tickCounter) -> renderHud(context));
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        if (client.currentScreen instanceof ConfigScreen) return;

        PlayerEntity target = lookedAtPlayer(client);
        String label = null;
        if (target != null) {
            String bonus = bonusOf(client, target.getMainHandStack());
            if (bonus != null) label = target.getName().getString() + ": +" + bonus;
        }
        if (label == null && config.showOwn) {
            String bonus = bonusOf(client, client.player.getMainHandStack());
            if (bonus != null) label = "Twój miecz: +" + bonus;
        }
        if (label != null) draw(context, label);
    }

    /** Gracz na celowniku. Tylko widoczny: nie przez ściany i nie niewidzialny. */
    private static PlayerEntity lookedAtPlayer(MinecraftClient client) {
        Vec3d eye = client.player.getCameraPosVec(1f);
        Vec3d end = eye.add(client.player.getRotationVec(1f).multiply(RANGE));
        PlayerEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (PlayerEntity p : client.world.getPlayers()) {
            if (p == client.player || p.isSpectator() || p.isInvisibleTo(client.player)) continue;
            var hit = p.getBoundingBox().expand(0.2).raycast(eye, end);
            if (hit.isEmpty() || !client.player.canSee(p)) continue;
            double distance = eye.squaredDistanceTo(hit.get());
            if (distance < bestDistance) {
                best = p;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static String bonusOf(MinecraftClient client, ItemStack stack) {
        if (stack.isEmpty()) return null;
        List<String> lines = stack
                .getTooltip(Item.TooltipContext.create(client.world), client.player, TooltipType.BASIC)
                .stream().map(Text::getString).toList();
        return BonusParser.find(lines, config.keyword);
    }

    public static void draw(DrawContext context, String label) {
        MinecraftClient client = MinecraftClient.getInstance();
        Style style = Style.EMPTY
                .withFont(Identifier.ofVanilla(config.uniformFont ? "uniform" : "default"))
                .withBold(config.bold);
        Text text = Text.literal(label).setStyle(style);

        float scale = (float) config.scale;
        int width = client.textRenderer.getWidth(text) + 8;
        int height = 16;
        int x = (int) ((context.getScaledWindowWidth() - width * scale) * config.posX);
        int y = (int) ((context.getScaledWindowHeight() - height * scale) * config.posY);

        int background = ((int) (config.bgAlpha * 255) << 24)
                | (config.bgR << 16) | (config.bgG << 8) | config.bgB;
        int color = 0xFF000000 | (config.textR << 16) | (config.textG << 8) | config.textB;

        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().scale(scale, scale, 1);
        context.fill(0, 0, width, height, background);
        context.drawText(client.textRenderer, text, 4, 4, color, config.shadow);
        context.getMatrices().pop();
    }
}
