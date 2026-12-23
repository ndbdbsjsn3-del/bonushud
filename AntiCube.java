package pl.bonushud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;

/** Zapis układu hotbara i przywracanie go po przetasowaniu. */
public final class AntiCube {
    private static boolean running;

    /** Przedmiot rozpoznajemy po rodzaju i nazwie (zużycie i ilość mogą się zmieniać). */
    private static String id(ItemStack stack) {
        if (stack.isEmpty()) return "";
        return Registries.ITEM.getId(stack.getItem()) + "|" + stack.getName().getString();
    }

    public static void save(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            BonusHud.config.hotbar[i] = id(client.player.getInventory().getStack(i));
        }
        BonusHud.config.save();
    }

    public static void start() {
        running = true;
    }

    /** Jedna zamiana na tick. Tylko bez otwartego okna. */
    public static void tick(MinecraftClient client) {
        if (!running) return;
        if (client.player == null || client.currentScreen != null
                || client.player.currentScreenHandler != client.player.playerScreenHandler) {
            running = false;
            return;
        }
        String[] saved = BonusHud.config.hotbar;
        for (int i = 0; i < 9; i++) {
            String want = saved[i];
            if (want == null || want.isEmpty()) continue;
            if (want.equals(id(client.player.getInventory().getStack(i)))) continue;
            for (int j = 0; j < 9; j++) {
                String here = id(client.player.getInventory().getStack(j));
                if (j == i || !want.equals(here) || here.equals(saved[j])) continue;
                // sloty 36-44 to hotbar; SWAP zamienia slot j ze slotem hotbara i
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId,
                        36 + j, i, SlotActionType.SWAP, client.player);
                return;
            }
        }
        running = false;
    }
}
