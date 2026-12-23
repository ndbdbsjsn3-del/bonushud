package pl.bonushud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;

/** Menu w stylu klienta: zakładki, suwaki, przełączniki, przeciąganie HUD-a. */
public class ConfigScreen extends Screen {
    private static final int W = 350, H = 214, SIDE = 100, ROW = 18;
    private static final String[] TABS = {"Procenty", "Menu", "Antykostka", "NameProtect", "Eventówki", "HUD", "TPA", "Topki"};
    private static final int[] PRESETS = {0xFF5555, 0xFF9F1C, 0xFFE34D, 0x4DFF88, 0x4DD8FF, 0x6C7BFF, 0xC56CFF, 0xFF6CC4};
    private static final int[] BACKGROUNDS = {0x101117, 0x000000, 0x0D1B2A, 0x1B0F2E, 0x2A0E14, 0x0F241A, 0x2B2B2B, 0x2A1B0A};
    private static final String[] ANIMS = {"Z dołu", "Z góry", "Z lewej", "Powiększenie", "Odbicie", "Brak"};
    private static int tab;
    private static final int VISIBLE = 10;
    private int scroll;

    private interface Row {}
    private record Button(String name, Runnable click) implements Row {}
    private record Hotbar() implements Row {}
    private boolean waitingForKey;
    private boolean typingName;
    private record Slider(String name, double min, double max, DoubleSupplier get, DoubleConsumer set) implements Row {}
    private record Toggle(String name, BooleanSupplier get, Runnable flip) implements Row {}
    private record Palette(int[] colors, IntConsumer pick) implements Row {}

    private long opened = Util.getMeasuringTimeMs();
    private Slider dragged;
    private boolean draggingHud;
    private boolean draggingInfo;
    private boolean draggingItems;
    private boolean draggingTop;
    private double grabX, grabY;

    public ConfigScreen() {
        super(Text.literal("ByBubson"));
    }

    private List<Row> rows() {
        Config c = BonusHud.config;
        List<Row> r = new ArrayList<>();
        if (tab == 0) {
            r.add(new Toggle("Włączone", () -> c.percentHud, () -> c.percentHud = !c.percentHud));
            r.add(new Toggle("Pokazuj mój miecz", () -> c.showOwn, () -> c.showOwn = !c.showOwn));
            r.add(new Toggle("Czcionka Minecraft", () -> c.mcFont, () -> c.mcFont = !c.mcFont));
            r.add(new Slider("Rozmiar %", 50, 300, () -> c.scale * 100, v -> c.scale = v / 100));
            r.add(new Slider("Krycie tła %", 0, 100, () -> c.bgAlpha * 100, v -> c.bgAlpha = v / 100));
            r.add(new Slider("Pozycja X %", 0, 100, () -> c.posX * 100, v -> c.posX = v / 100));
            r.add(new Slider("Pozycja Y %", 0, 100, () -> c.posY * 100, v -> c.posY = v / 100));
            r.add(new Toggle("Poświata", () -> c.glow, () -> c.glow = !c.glow));
            r.add(new Toggle("Cień tekstu", () -> c.shadow, () -> c.shadow = !c.shadow));
            r.add(new Toggle("Tęcza", () -> c.rainbow, () -> c.rainbow = !c.rainbow));
            r.add(new Palette(PRESETS, rgb -> {
                c.textR = rgb >> 16;
                c.textG = (rgb >> 8) & 255;
                c.textB = rgb & 255;
                c.rainbow = false;
            }));
            r.add(new Slider("Akcent R", 0, 255, () -> c.textR, v -> c.textR = (int) v));
            r.add(new Slider("Akcent G", 0, 255, () -> c.textG, v -> c.textG = (int) v));
            r.add(new Slider("Akcent B", 0, 255, () -> c.textB, v -> c.textB = (int) v));
            r.add(new Slider("Tło R", 0, 255, () -> c.bgR, v -> c.bgR = (int) v));
            r.add(new Slider("Tło G", 0, 255, () -> c.bgG, v -> c.bgG = (int) v));
            r.add(new Slider("Tło B", 0, 255, () -> c.bgB, v -> c.bgB = (int) v));
        } else if (tab == 1) {
            r.add(new Button("Rozmiar menu: " + c.guiScale + "%",
                    () -> c.guiScale = c.guiScale >= 160 ? 60 : c.guiScale + 20));
            r.add(new Button("Animacja: " + ANIMS[Math.floorMod(c.menuAnim, ANIMS.length)], () -> {
                c.menuAnim = Math.floorMod(c.menuAnim + 1, ANIMS.length);
                opened = Util.getMeasuringTimeMs();
            }));
            r.add(new Toggle("Tęcza w menu", () -> c.guiRainbow, () -> c.guiRainbow = !c.guiRainbow));
            r.add(new Palette(PRESETS, rgb -> {
                c.guiR = rgb >> 16;
                c.guiG = (rgb >> 8) & 255;
                c.guiB = rgb & 255;
                c.guiRainbow = false;
            }));
            r.add(new Slider("Kolor R", 0, 255, () -> c.guiR, v -> c.guiR = (int) v));
            r.add(new Slider("Kolor G", 0, 255, () -> c.guiG, v -> c.guiG = (int) v));
            r.add(new Slider("Kolor B", 0, 255, () -> c.guiB, v -> c.guiB = (int) v));
            r.add(new Palette(BACKGROUNDS, rgb -> {
                c.guiBgR = rgb >> 16;
                c.guiBgG = (rgb >> 8) & 255;
                c.guiBgB = rgb & 255;
            }));
            // tło tylko ciemne, żeby białe napisy były czytelne
            r.add(new Slider("Tło R", 0, 90, () -> c.guiBgR, v -> c.guiBgR = (int) v));
            r.add(new Slider("Tło G", 0, 90, () -> c.guiBgG, v -> c.guiBgG = (int) v));
            r.add(new Slider("Tło B", 0, 90, () -> c.guiBgB, v -> c.guiBgB = (int) v));
        } else if (tab == 2) {
            r.add(new Button("Zapisz obecny układ", () -> AntiCube.save(client)));
            r.add(new Hotbar());
            String key = waitingForKey ? "wciśnij klawisz..."
                    : BonusHud.antiKey.isUnbound() ? "brak" : BonusHud.antiKey.getBoundKeyLocalizedText().getString();
            r.add(new Button("Klawisz: " + key, () -> waitingForKey = true));
            r.add(new Button("Wyczyść układ", () -> c.hotbar = new String[9]));
        } else if (tab == 3) {
            r.add(new Toggle("Ukrywaj mój nick", () -> c.nameProtect, () -> c.nameProtect = !c.nameProtect));
            r.add(new Button("Nowy nick: " + c.fakeName + (typingName ? "_" : ""), () -> typingName = true));
        } else if (tab == 4) {
            r.add(new Toggle("Włączone", () -> c.showEvents, () -> c.showEvents = !c.showEvents));
            r.add(new Slider("Rozmiar %", 50, 300, () -> c.eventScale, v -> c.eventScale = (int) v));
        } else if (tab == 5) {
            r.add(new Toggle("Zbroja i dura", () -> c.infoArmor, () -> c.infoArmor = !c.infoArmor));
            r.add(new Toggle("Miecz i dura", () -> c.infoSword, () -> c.infoSword = !c.infoSword));
            r.add(new Toggle("Koordynaty", () -> c.infoCoords, () -> c.infoCoords = !c.infoCoords));
            r.add(new Toggle("IP serwera", () -> c.infoIp, () -> c.infoIp = !c.infoIp));
            r.add(new Toggle("FPS", () -> c.infoFps, () -> c.infoFps = !c.infoFps));
            r.add(new Toggle("Ping", () -> c.infoPing, () -> c.infoPing = !c.infoPing));
            r.add(new Toggle("Tło paneli", () -> c.infoBg, () -> c.infoBg = !c.infoBg));
            r.add(new Toggle("Dura w procentach", () -> c.duraPercent, () -> c.duraPercent = !c.duraPercent));
            r.add(new Toggle("Itemy pionowo", () -> c.itemsVertical, () -> c.itemsVertical = !c.itemsVertical));
            r.add(new Slider("Tekst %", 50, 250, () -> c.infoScale, v -> c.infoScale = (int) v));
            r.add(new Slider("Itemy %", 50, 250, () -> c.itemsScale, v -> c.itemsScale = (int) v));
        } else if (tab == 6) {
            r.add(new Toggle("Włączone", () -> c.tpaEnabled, () -> c.tpaEnabled = !c.tpaEnabled));
            r.add(new Toggle("Napis na ekranie", () -> c.tpaText, () -> c.tpaText = !c.tpaText));
            r.add(new Button("Dźwięk: " + TpaAlert.SOUNDS[Math.floorMod(c.tpaSound, TpaAlert.SOUNDS.length)], () -> {
                c.tpaSound = Math.floorMod(c.tpaSound + 1, TpaAlert.SOUNDS.length);
                TpaAlert.alert();
            }));
            r.add(new Button("Poprzedni dźwięk", () -> {
                c.tpaSound = Math.floorMod(c.tpaSound - 1, TpaAlert.SOUNDS.length);
                TpaAlert.alert();
            }));
            r.add(new Slider("Ton %", 50, 200, () -> c.tpaPitch, v -> c.tpaPitch = (int) v));
            r.add(new Slider("Głośność %", 10, 100, () -> c.tpaVolume, v -> c.tpaVolume = (int) v));
            r.add(new Button("Przetestuj", TpaAlert::alert));
        } else {
            r.add(new Toggle("Włączone", () -> c.topEnabled, () -> c.topEnabled = !c.topEnabled));
            r.add(new Slider("Rozmiar %", 50, 250, () -> c.topScale, v -> c.topScale = (int) v));
            r.add(new Palette(PRESETS, rgb -> {
                c.topR = rgb >> 16;
                c.topG = (rgb >> 8) & 255;
                c.topB = rgb & 255;
            }));
            r.add(new Slider("Kolor R", 0, 255, () -> c.topR, v -> c.topR = (int) v));
            r.add(new Slider("Kolor G", 0, 255, () -> c.topG, v -> c.topG = (int) v));
            r.add(new Slider("Kolor B", 0, 255, () -> c.topB, v -> c.topB = (int) v));
            r.add(new Toggle("Tło", () -> c.topBg, () -> c.topBg = !c.topBg));
            r.add(new Slider("Krycie tła %", 0, 100, () -> c.topAlpha, v -> c.topAlpha = (int) v));
            r.add(new Slider("Czas (s)", 1, 15, () -> c.topSeconds, v -> c.topSeconds = (int) v));
            r.add(new Button("Zapisani gracze: " + Tops.savedPlayers(), () -> { }));
            r.add(new Button("Wyczyść zapisane topki", () -> {
                c.tops.clear();
                c.save();
            }));
        }
        return r;
    }

    private List<Row> visible() {
        List<Row> all = rows();
        scroll = Math.max(0, Math.min(scroll, all.size() - VISIBLE));
        return all.subList(scroll, Math.min(all.size(), scroll + VISIBLE));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll -= (int) Math.signum(vertical);
        return true;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0x80050508, 0xC0050508);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        float k = menuScale();
        int rawMouseX = mouseX, rawMouseY = mouseY;
        mouseX = (int) unscaleX(rawMouseX);
        mouseY = (int) unscaleY(rawMouseY);
        ctx.getMatrices().push();
        float anim = Math.min(1f, (Util.getMeasuringTimeMs() - opened) / 280f);
        float ease = 1 - (1 - anim) * (1 - anim) * (1 - anim);
        float dx = 0, dy = 0, zoom = 1;
        switch (BonusHud.config.menuAnim) {
            case 0 -> dy = (1 - ease) * height * 0.6f;
            case 1 -> dy = -(1 - ease) * height * 0.6f;
            case 2 -> dx = -(1 - ease) * width * 0.6f;
            case 3 -> zoom = 0.3f + 0.7f * ease;
            case 4 -> {
                float u = anim - 1;
                zoom = 0.5f + 0.5f * (1 + 2.70158f * u * u * u + 1.70158f * u * u);
            }
            default -> { }
        }
        ctx.getMatrices().translate(width / 2f + dx, height / 2f + dy, 0);
        ctx.getMatrices().scale(k * zoom, k * zoom, 1);
        ctx.getMatrices().translate(-width / 2f, -height / 2f, 0);
        int x = left(), y = top();
        int accent = guiAccent();

        for (int i = 5; i >= 1; i--) {
            Hud.rounded(ctx, x - i, y - i, W + i * 2, H + i * 2, 8 + i, (0x10 << 24) | (accent & 0xFFFFFF));
        }
        Hud.rounded(ctx, x, y, W, H, 8, shade(0, 0xF2));
        Hud.rounded(ctx, x + 4, y + 4, SIDE - 4, H - 8, 6, shade(8, 0xFF));
        label(ctx, "ByBubson", x + 12, y + 12, accent);

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 34 + i * 20;
            boolean hover = inside(mouseX, mouseY, x + 8, ty, SIDE - 12, 18);
            if (i == tab) {
                Hud.rounded(ctx, x + 8, ty, SIDE - 12, 18, 5, shade(22, 0xFF));
                ctx.fill(x + 8, ty + 4, x + 10, ty + 14, accent);
            }
            label(ctx, TABS[i], x + 16, ty + 5, i == tab || hover ? 0xFFFFFFFF : 0xFF8A8F9C);
        }
        label(ctx, "ESC = zapisz", x + 12, y + H - 18, 0xFF5C606E);

        int rx = x + SIDE + 10, rw = W - SIDE - 20, ry = y + 10;
        label(ctx, TABS[tab], rx, ry, 0xFFFFFFFF);
        ry += 18;
        for (Row row : visible()) {
            if (row instanceof Slider s) {
                label(ctx, s.name(), rx, ry + 4, 0xFFC7CAD4);
                double f = (s.get().getAsDouble() - s.min()) / (s.max() - s.min());
                int bx = rx + 80, bw = rw - 110, fill = (int) (bw * Math.max(0, Math.min(1, f)));
                Hud.rounded(ctx, bx, ry + 6, bw, 4, 2, shade(28, 0xFF));
                ctx.fill(bx, ry + 6, bx + fill, ry + 10, accent);
                Hud.rounded(ctx, bx + fill - 4, ry + 4, 8, 8, 4, 0xFFFFFFFF);
                label(ctx, String.valueOf(Math.round(s.get().getAsDouble())), bx + bw + 9, ry + 4, 0xFF8A8F9C);
            } else if (row instanceof Toggle t) {
                label(ctx, t.name(), rx, ry + 4, 0xFFC7CAD4);
                boolean on = t.get().getAsBoolean();
                int sx = rx + rw - 26;
                Hud.rounded(ctx, sx, ry + 2, 24, 12, 6, on ? accent : shade(28, 0xFF));
                Hud.rounded(ctx, sx + (on ? 14 : 2), ry + 4, 8, 8, 4, 0xFFFFFFFF);
            } else if (row instanceof Button b) {
                boolean hover = inside(mouseX, mouseY, rx, ry, rw, ROW);
                Hud.rounded(ctx, rx, ry + 1, rw, 15, 5, shade(hover ? 40 : 22, 0xFF));
                label(ctx, b.name(), rx + 8, ry + 4, 0xFFFFFFFF);
            } else if (row instanceof Hotbar) {
                drawHotbar(ctx, rx, ry);
            } else if (row instanceof Palette p) {
                for (int i = 0; i < p.colors().length; i++) {
                    Hud.rounded(ctx, rx + i * 20 - 1, ry + 1, 16, 14, 5, 0x60FFFFFF);
                    Hud.rounded(ctx, rx + i * 20, ry + 2, 14, 12, 4, 0xFF000000 | p.colors()[i]);
                }
            }
            ry += ROW;
        }

        int total = rows().size();
        if (total > VISIBLE) {
            int track = VISIBLE * ROW;
            int thumb = track * VISIBLE / total;
            int at = y + 28 + (track - thumb) * scroll / (total - VISIBLE);
            ctx.fill(x + W - 6, y + 28, x + W - 4, y + 28 + track, shade(28, 0xFF));
            ctx.fill(x + W - 6, at, x + W - 4, at + thumb, accent);
        }
        ctx.getMatrices().pop();

        Hud.boxW = 0;
        Hud.boxH = 0;
        if (BonusHud.config.percentHud) Hud.draw(ctx, "Gracz", "51%", "132", client.player);
        if (tab == 4 && BonusHud.config.showEvents) {
            EventItems.draw(ctx, List.of(new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.TOTEM_OF_UNDYING)));
        }
        InfoHud.draw(ctx);
        Tops.boxW = 0;
        Tops.boxH = 0;
        if (tab == 7) Tops.preview(ctx);
        String hint = "Przeciągnij HUD myszką";
        label(ctx, hint, (width - textRenderer.getWidth(Hud.text(hint))) / 2, height - 14, 0xFF8A8F9C);
    }

    private void drawHotbar(DrawContext ctx, int x, int y) {
        for (int i = 0; i < 9; i++) {
            Hud.rounded(ctx, x + i * 20, y, 18, 18, 4, shade(28, 0xFF));
            String saved = BonusHud.config.hotbar[i];
            if (saved == null || saved.isEmpty()) continue;
            Identifier item = Identifier.tryParse(saved.substring(0, saved.indexOf('|')));
            if (item != null) ctx.drawItem(new ItemStack(Registries.ITEM.get(item)), x + i * 20 + 1, y + 1);
        }
    }

    private void bind(InputUtil.Key key) {
        BonusHud.antiKey.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
        waitingForKey = false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (typingName) {
            Config c = BonusHud.config;
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !c.fakeName.isEmpty()) {
                c.fakeName = c.fakeName.substring(0, c.fakeName.length() - 1);
            } else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                typingName = false;
            }
            return true;
        }
        if (waitingForKey) {
            // ESC usuwa przypisanie
            bind(keyCode == GLFW.GLFW_KEY_ESCAPE ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(keyCode, scanCode));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (!typingName) return super.charTyped(chr, modifiers);
        if (chr >= ' ' && chr != '§' && BonusHud.config.fakeName.length() < 16) {
            BonusHud.config.fakeName += chr;
        }
        return true;
    }

    private static int guiAccent() {
        Config c = BonusHud.config;
        if (!c.guiRainbow) return 0xFF000000 | (c.guiR << 16) | (c.guiG << 8) | c.guiB;
        float hue = (Util.getMeasuringTimeMs() % 4000) / 4000f;
        return java.awt.Color.HSBtoRGB(hue, 0.65f, 1f);
    }

    /** Kolor tła menu, rozjaśniony o podaną wartość. */
    private static int shade(int lighten, int alpha) {
        Config c = BonusHud.config;
        return (alpha << 24) | (Math.min(255, c.guiBgR + lighten) << 16)
                | (Math.min(255, c.guiBgG + lighten) << 8) | Math.min(255, c.guiBgB + lighten);
    }

    /** Skala menu, ograniczona tak, żeby panel mieścił się na ekranie. */
    private float menuScale() {
        float wanted = BonusHud.config.guiScale / 100f;
        return Math.min(wanted, Math.min((width - 12f) / W, (height - 12f) / H));
    }

    private double unscaleX(double mx) {
        return width / 2.0 + (mx - width / 2.0) / menuScale();
    }

    private double unscaleY(double my) {
        return height / 2.0 + (my - height / 2.0) / menuScale();
    }

    private void label(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(textRenderer, Hud.text(s), x, y, color, false);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        typingName = false;
        if (waitingForKey) {
            bind(InputUtil.Type.MOUSE.createFromCode(button));
            return true;
        }
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (inside(mx, my, Tops.boxX, Tops.boxY, Tops.boxW, Tops.boxH)) {
            draggingTop = true;
            grabX = mx - Tops.boxX;
            grabY = my - Tops.boxY;
            return true;
        }
        if (inside(mx, my, InfoHud.itemX, InfoHud.itemY, InfoHud.itemW, InfoHud.itemH)) {
            draggingItems = true;
            grabX = mx - InfoHud.itemX;
            grabY = my - InfoHud.itemY;
            return true;
        }
        if (inside(mx, my, InfoHud.boxX, InfoHud.boxY, InfoHud.boxW, InfoHud.boxH)) {
            draggingInfo = true;
            grabX = mx - InfoHud.boxX;
            grabY = my - InfoHud.boxY;
            return true;
        }
        if (inside(mx, my, Hud.boxX, Hud.boxY, Hud.boxW, Hud.boxH)) {
            draggingHud = true;
            grabX = mx - Hud.boxX;
            grabY = my - Hud.boxY;
            return true;
        }
        double rawX = mx, rawY = my;
        mx = unscaleX(rawX);
        my = unscaleY(rawY);
        int x = left(), y = top();
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 8, y + 34 + i * 20, SIDE - 12, 18)) {
                tab = i;
                scroll = 0;
                return true;
            }
        }
        int rx = x + SIDE + 10, rw = W - SIDE - 20, ry = y + 28;
        for (Row row : visible()) {
            if (inside(mx, my, rx, ry, rw, ROW)) {
                if (row instanceof Slider s) {
                    dragged = s;
                    slide(mx);
                } else if (row instanceof Toggle t) {
                    t.flip().run();
                } else if (row instanceof Button b) {
                    b.click().run();
                } else if (row instanceof Palette p) {
                    int i = (int) (mx - rx) / 20;
                    if (i < p.colors().length) p.pick().accept(p.colors()[i]);
                }
                return true;
            }
            ry += ROW;
        }
        return super.mouseClicked(rawX, rawY, button);
    }

    private void slide(double mx) {
        int bx = left() + SIDE + 90, bw = W - SIDE - 130;
        double f = Math.max(0, Math.min(1, (mx - bx) / bw));
        dragged.set().accept(Math.round(dragged.min() + f * (dragged.max() - dragged.min())));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged != null) {
            slide(unscaleX(mx));
            return true;
        }
        if (draggingTop) {
            Config c = BonusHud.config;
            c.topX = Math.max(0, Math.min(1, (mx - grabX) / Math.max(1, width - Tops.boxW)));
            c.topY = Math.max(0, Math.min(1, (my - grabY) / Math.max(1, height - Tops.boxH)));
            return true;
        }
        if (draggingItems) {
            Config c = BonusHud.config;
            c.itemsX = Math.max(0, Math.min(1, (mx - grabX) / Math.max(1, width - InfoHud.itemW)));
            c.itemsY = Math.max(0, Math.min(1, (my - grabY) / Math.max(1, height - InfoHud.itemH)));
            return true;
        }
        if (draggingInfo) {
            Config c = BonusHud.config;
            c.infoX = Math.max(0, Math.min(1, (mx - grabX) / Math.max(1, width - InfoHud.boxW)));
            c.infoY = Math.max(0, Math.min(1, (my - grabY) / Math.max(1, height - InfoHud.boxH)));
            return true;
        }
        if (draggingHud) {
            Config c = BonusHud.config;
            c.posX = Math.max(0, Math.min(1, (mx - grabX) / Math.max(1, width - Hud.boxW)));
            c.posY = Math.max(0, Math.min(1, (my - grabY) / Math.max(1, height - Hud.boxH)));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = null;
        draggingHud = false;
        draggingInfo = false;
        draggingItems = false;
        draggingTop = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void close() {
        BonusHud.config.save();
        super.close();
    }
}
