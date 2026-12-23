package pl.bonushud;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Dźwięk i napis, gdy przyjdzie prośba o teleportację. */
public final class TpaAlert {
    static final String[] SOUNDS = {"Pling", "Dzwonek", "Expa", "Level up", "Kowadło"};
    private static long last = -10000;

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!BonusHud.config.tpaEnabled || !TpaParser.isRequest(message.getString())) return;
            long now = Util.getMeasuringTimeMs();
            if (now - last < 3000) return;
            last = now;
            alert();
        });
    }

    static void alert() {
        MinecraftClient client = MinecraftClient.getInstance();
        SoundEvent sound = switch (Math.floorMod(BonusHud.config.tpaSound, SOUNDS.length)) {
            case 1 -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            case 2 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 3 -> SoundEvents.ENTITY_PLAYER_LEVELUP;
            case 4 -> SoundEvents.BLOCK_ANVIL_LAND;
            default -> SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
        };
        client.getSoundManager().play(PositionedSoundInstance.master(sound, 1f, 1f));
        if (BonusHud.config.tpaText) {
            client.inGameHud.setTitleTicks(5, 40, 10);
            client.inGameHud.setTitle(Text.literal("Ktoś do Ciebie TPA!"));
        }
    }
}
