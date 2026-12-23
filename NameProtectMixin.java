package pl.bonushud.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextVisitFactory;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.bonushud.BonusHud;

/** Podmienia własny nick tylko w wyświetlanym tekście. Serwer i inni gracze widzą prawdziwy. */
@Mixin(TextVisitFactory.class)
public class NameProtectMixin {
    @ModifyVariable(
            method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String bonushud$protect(String text) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || BonusHud.config == null || !BonusHud.config.nameProtect) return text;
        String real = client.getSession().getUsername();
        String fake = BonusHud.config.fakeName;
        if (real.isEmpty() || fake.isEmpty() || !text.contains(real)) return text;
        return text.replace(real, fake);
    }
}
