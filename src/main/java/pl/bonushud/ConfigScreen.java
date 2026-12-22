package pl.bonushud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;

public class ConfigScreen extends Screen {
    private int index;

    public ConfigScreen() {
        super(Text.literal("Bonus HUD"));
    }

    @Override
    protected void init() {
        index = 0;
        Config c = BonusHud.config;
        slider("Tekst czerwony", c.textR, 0, 255, v -> c.textR = (int) v);
        slider("Tło czerwony", c.bgR, 0, 255, v -> c.bgR = (int) v);
        slider("Tekst zielony", c.textG, 0, 255, v -> c.textG = (int) v);
        slider("Tło zielony", c.bgG, 0, 255, v -> c.bgG = (int) v);
        slider("Tekst niebieski", c.textB, 0, 255, v -> c.textB = (int) v);
        slider("Tło niebieski", c.bgB, 0, 255, v -> c.bgB = (int) v);
        slider("Krycie tła %", c.bgAlpha * 100, 0, 100, v -> c.bgAlpha = v / 100);
        slider("Rozmiar %", c.scale * 100, 50, 300, v -> c.scale = v / 100);
        slider("Pozycja X %", c.posX * 100, 0, 100, v -> c.posX = v / 100);
        slider("Pozycja Y %", c.posY * 100, 0, 100, v -> c.posY = v / 100);
        toggle("Czcionka uniform", () -> c.uniformFont, () -> c.uniformFont = !c.uniformFont);
        toggle("Pogrubienie", () -> c.bold, () -> c.bold = !c.bold);
        toggle("Cień", () -> c.shadow, () -> c.shadow = !c.shadow);
        toggle("Mój miecz", () -> c.showOwn, () -> c.showOwn = !c.showOwn);
        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(width / 2 - 75, rowY(index), 150, 20).build());
    }

    private int columnX(int i) {
        return width / 2 + (i % 2 == 0 ? -155 : 5);
    }

    private int rowY(int i) {
        return height / 2 - 70 + (i / 2) * 22;
    }

    private void slider(String name, double start, double min, double max, DoubleConsumer setter) {
        int i = index++;
        addDrawableChild(new SliderWidget(columnX(i), rowY(i), 150, 20, Text.empty(), (start - min) / (max - min)) {
            { updateMessage(); }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal(name + ": " + Math.round(min + value * (max - min))));
            }

            @Override
            protected void applyValue() {
                setter.accept(Math.round(min + value * (max - min)));
            }
        });
    }

    private void toggle(String name, BooleanSupplier state, Runnable flip) {
        int i = index++;
        addDrawableChild(ButtonWidget.builder(label(name, state), b -> {
            flip.run();
            b.setMessage(label(name, state));
        }).dimensions(columnX(i), rowY(i), 150, 20).build());
    }

    private static Text label(String name, BooleanSupplier state) {
        return Text.literal(name + ": " + (state.getAsBoolean() ? "TAK" : "NIE"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        BonusHud.draw(context, "Gracz: +51%");
    }

    @Override
    public void close() {
        BonusHud.config.save();
        super.close();
    }
}
