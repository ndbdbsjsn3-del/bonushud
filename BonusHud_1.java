package pl.bonushud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class BonusHud implements ClientModInitializer {
    private static final double RANGE = 48;
    public static Config config;
    public static KeyBinding antiKey;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        TpaAlert.register();
        Tops.register();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bonushud.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.bonushud"));

        antiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bonushud.anticube", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.bonushud"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (antiKey.wasPressed()) AntiCube.start();
            AntiCube.tick(client);
            Tops.tick(client);
            if (config.showEvents && client.player != null && client.world != null) {
                PlayerEntity seen = lookedAtPlayer(client);
                if (seen != null) EventItems.scan(seen, stack -> linesOf(client, stack));
            }
            while (open.wasPressed()) client.setScreen(new ConfigScreen());
        });
        HudRenderCallback.EVENT.register((context, tickCounter) -> renderHud(context));
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        if (client.currentScreen instanceof ConfigScreen) return;

        InfoHud.draw(context);
        Tops.draw(context);

        PlayerEntity target = lookedAtPlayer(client);
        if (target != null) {
            if (config.showEvents) EventItems.draw(context, target);
            ItemStack stack = target.getMainHandStack();
            // patrzymy na gracza: pokazujemy tylko JEGO miecz, nigdy własny
            if (config.percentHud && stack.isIn(ItemTags.SWORDS)) {
                List<String> lines = linesOf(client, stack);
                Hud.draw(context, target.getName().getString(),
                        BonusParser.find(lines), BonusParser.kills(lines),
                        (AbstractClientPlayerEntity) target);
            }
        } else if (config.percentHud && config.showOwn) {
            List<String> lines = linesOf(client, client.player.getMainHandStack());
            String bonus = BonusParser.find(lines);
            if (bonus != null) {
                Hud.draw(context, "Twój miecz", bonus, BonusParser.kills(lines), client.player);
            }
        }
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

    private static List<String> linesOf(MinecraftClient client, ItemStack stack) {
        if (stack.isEmpty()) return List.of();
        return stack
                .getTooltip(Item.TooltipContext.create(client.world), client.player, TooltipType.BASIC)
                .stream().map(Text::getString).toList();
    }
}
