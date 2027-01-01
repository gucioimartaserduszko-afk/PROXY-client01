package dev.proxyclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class ProxyScreen extends Screen {
    private static final String[] TABS = {"Mody", "Znajomi", "Ustawienia"};
    private static final String[] FONTS = {"DM Sans", "Poppins", "Roboto", "Montserrat", "Minecraft"};
    private static final String[] CORNERS = {"prawy dol", "lewy dol", "prawa gora", "lewa gora"};
    private static final String[] DESC = {"Zbroja i liczba totemow", "Licznik klatek na sekunde",
            "Twoja pozycja XYZ", "Ladowanie ataku w %",
            "Miecz gracza w celowniku"};
    private static final int W = 440, H = 310, R = 36, X = 118, CW = 312, GREEN = 0xFF4ADE80;
    private static final String[] PARTS = {"Nick", "Set", "Miecz", "%"};
    private static final String[] THEMES = {"Ciemny", "Polnoc", "Grafit", "Fiolet", "Las", "Bordo"};
    private static final int[] THEME_BG = {0xFF0B0B0F, 0xFF0A1020, 0xFF1A1A1C, 0xFF160F24, 0xFF0B1710, 0xFF1C0C10};
    private static final String[] ROUNDS = {"brak", "male", "srednie", "duze"};
    private int tab = 0, selected = -1;
    private boolean binding, onlyOn, pickBg, moving, resizing;
    private TextFieldWidget nameField;

    public ProxyScreen() {
        super(Text.literal("PROXY CLIENT"));
    }

    @Override
    protected void init() {
        nameField = new TextFieldWidget(textRenderer, X + 12, 50, 220, 12, Text.literal("Nick"));
        nameField.setMaxLength(16);
        nameField.setDrawsBackground(false);
        nameField.visible = tab == 1;
        addSelectableChild(nameField);
    }

    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        int r = Math.min(ProxyClient.radius * 12, h * 2), W4 = w * 4, H4 = h * 4;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(0.25f, 0.25f, 1);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(in, i, W4 - in, i + 1, color);
            c.fill(in, H4 - i - 1, W4 - in, H4 - i, color);
        }
        c.fill(0, r, W4, H4 - r, color);
        c.getMatrices().pop();
    }

    private static void card(DrawContext c, int x, int y, int w, int h, int color, int border) {
        round(c, x, y, w, h, border);
        round(c, x + 1, y + 1, w - 2, h - 2, color);
    }

    // wszystkie kolory kafelkow wynikaja z koloru tla, wiec motyw zmienia cale GUI
    private static int shade(int n) {
        int b = ProxyClient.bg;
        return 0xFF000000 | (Math.min(255, (b >> 16 & 255) + n) << 16)
                | (Math.min(255, (b >> 8 & 255) + n) << 8) | Math.min(255, (b & 255) + n);
    }

    private void text(DrawContext c, String s, int x, int y, int color) {
        Identifier id = ProxyClient.font == 4 ? Identifier.of("minecraft", "default")
                : Identifier.of("proxyclient", FONTS[ProxyClient.font].replace(" ", "").toLowerCase(java.util.Locale.ROOT));
        c.drawText(textRenderer, Text.literal(s).styled(st -> st.withFont(id)), x, y, color, false);
    }

    private float left() { return (width - W * ProxyClient.scale) / 2 + ProxyClient.offX; }
    private float top() { return (height - H * ProxyClient.scale) / 2 + ProxyClient.offY; }
    private double localX(double x) { return (x - left()) / ProxyClient.scale; }
    private double localY(double y) { return (y - top()) / ProxyClient.scale; }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        c.getMatrices().push();
        c.getMatrices().translate(left(), top(), 0);
        c.getMatrices().scale(ProxyClient.scale, ProxyClient.scale, 1);
        panel(c);
        if (nameField.visible) nameField.render(c, (int) localX(mx), (int) localY(my), delta);
        c.getMatrices().pop();
    }

    // kafelki na liscie: tylko wlaczone albo wszystkie
    private java.util.List<Integer> shown() {
        var list = new java.util.ArrayList<Integer>();
        for (int i = 0; i < 5; i++) if (!onlyOn || ProxyClient.on[i]) list.add(i);
        return list;
    }

    private void panel(DrawContext c) {
        int accent = ProxyClient.accent, count = 0;
        card(c, 0, 0, W, H, ProxyClient.bg, shade(27));
        c.fill(X - 10, 1, X - 9, H - 1, shade(23));

        round(c, 8, 8, 24, 24, accent);
        c.getMatrices().push();
        c.getMatrices().translate(15, 13, 0);
        c.getMatrices().scale(1.6f, 1.6f, 1);
        text(c, "P", 0, 0, 0xFF000000);
        c.getMatrices().pop();
        text(c, "PROXY", 38, 11, 0xFFFFFFFF);
        text(c, "CLIENT", 38, 22, 0xFF77777F);

        text(c, "KLIENT", 10, 41, 0xFF66666E);
        for (int i = 0; i < 3; i++) {
            int y = 51 + i * 17;
            if (tab == i) round(c, 6, y, 96, 15, shade(24));
            text(c, TABS[i], 14, y + 4, tab == i ? 0xFFFFFFFF : 0xFFA5A5AD);
        }
        text(c, "MODY", 10, 108, 0xFF66666E);
        for (int i = 0; i < 5; i++) {
            int y = 118 + i * 17;
            if (tab == 0 && selected == i) round(c, 6, y, 96, 15, shade(24));
            text(c, i == 3 ? "Cooldown" : i == 4 ? "Procenty" : ProxyClient.MODS[i], 14, y + 4, 0xFFA5A5AD);
            round(c, 91, y + 5, 5, 5, ProxyClient.on[i] ? GREEN : 0xFF4A4A52);
            if (ProxyClient.on[i]) count++;
        }

        text(c, TABS[tab], X, 14, 0xFFFFFFFF);
        c.fill(X - 9, 32, W - 1, 33, shade(23));
        round(c, X, H - 15, 5, 5, GREEN);
        text(c, "Klient aktywny  -  wlaczone: " + count + "/5", X + 10, H - 16, 0xFF85858D);

        if (tab == 0) {
            button(c, X, 40, 70, "Wszystkie", !onlyOn);
            button(c, X + 76, 40, 66, "Wlaczone", onlyOn);
            var list = shown();
            for (int n = 0; n < list.size(); n++) {
                int i = list.get(n), x = X + (n % 2) * 161, y = 64 + (n / 2) * 52;
                boolean on = ProxyClient.on[i];
                card(c, x, y, 151, 47, shade(10), selected == i ? accent : shade(26));
                text(c, ProxyClient.MODS[i], x + 9, y + 8, 0xFFFFFFFF);
                round(c, x + 118, y + 6, 24, 12, on ? accent : shade(41));
                round(c, x + (on ? 132 : 120), y + 8, 8, 8, 0xFFFFFFFF);
                text(c, DESC[i], x + 9, y + 20, 0xFF85858D);
                round(c, x + 8, y + 32, 80, 12, shade(21));
                text(c, "Klawisz: " + keyName(i), x + 13, y + 34, 0xFFA5A5AD);
            }
            if (selected >= 0) {
                card(c, X, 220, CW, 70, shade(7), shade(26));
                text(c, ProxyClient.MODS[selected], X + 10, 227, 0xFFFFFFFF);
                text(c, "X", X + CW - 16, 227, 0xFF85858D);
                button(c, X + 10, 242, CW - 20, binding ? "Nacisnij klawisz... (ESC = brak)"
                        : "Klawisz przelaczania: " + keyName(selected), false);
                if (selected == 4) {
                    for (int i = 0; i < 4; i++) button(c, X + 10 + i * 48, 265, 45, PARTS[i], ProxyClient.show[i]);
                    button(c, X + 204, 265, 98, ProxyClient.hotbar ? "Nad paskiem" : "Przy celu", false);
                }
            }
        } else if (tab == 1) {
            card(c, X, 44, 240, 20, shade(10), shade(26));
            if (nameField.getText().isEmpty()) text(c, "Nazwa gracza...", X + 12, 51, 0xFF66666E);
            button(c, X + 248, 45, 64, "Dodaj", true);
            int y = 72;
            for (String name : ProxyClient.FRIENDS.all()) {
                if (y > H - 40) break;
                round(c, X, y, CW, 18, shade(10));
                text(c, name, X + 10, y + 5, 0xFFE8EAED);
                text(c, "x", X + CW - 14, y + 5, 0xFFFF5566);
                y += 21;
            }
        } else {
            button(c, X, 40, 50, "Akcent", !pickBg);
            button(c, X + 54, 40, 40, "Tlo", pickBg);
            int cx = X + 48, cy = 104;
            for (int dx = -R; dx < R; dx++)
                for (int dy = -R; dy < R; dy++)
                    if (dx * dx + dy * dy <= R * R) c.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, wheel(dx, dy));
            for (int i = 0; i < FONTS.length; i++)
                button(c, X + 130, 40 + i * 20, 182, FONTS[i], ProxyClient.font == i);
            button(c, X, 156, CW, "Powiadomienia: " + CORNERS[ProxyClient.corner], false);
            button(c, X, 180, CW, "Reset wygladu", false);
            for (int i = 0; i < 6; i++)
                button(c, X + i * 53, 204, 50, THEMES[i], ProxyClient.bg == THEME_BG[i]);
            button(c, X, 228, CW, "Zaokraglenie rogow: " + ROUNDS[ProxyClient.radius], false);
        }
        for (int i = 4; i <= 10; i += 3) c.fill(W - i, H - 4, W - i + 1, H - 3, 0xFF85858D);
    }

    private void button(DrawContext c, int x, int y, int w, String label, boolean on) {
        round(c, x, y, w, 17, on ? ProxyClient.accent : shade(21));
        text(c, label, x + 7, y + 5, on ? 0xFF000000 : 0xFFD5D5DA);
    }

    private static String keyName(int i) {
        return ProxyClient.keys[i].isUnbound() ? "Brak" : ProxyClient.keys[i].getBoundKeyLocalizedText().getString();
    }

    private static int wheel(double dx, double dy) {
        float hue = (float) (Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1f;
        float sat = (float) Math.min(1, Math.sqrt(dx * dx + dy * dy) / R);
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, sat, 1f);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double screenX, double screenY, int button) {
        double mx = localX(screenX), my = localY(screenY);
        if (button == 0 && in(mx, my, W - 14, H - 14, 14, 14)) return resizing = true;
        if (button == 0 && in(mx, my, 0, 0, X - 10, 36)) return moving = true;
        for (int i = 0; i < 3; i++)
            if (in(mx, my, 6, 51 + i * 17, 96, 15)) { open(i); return true; }
        for (int i = 0; i < 5; i++)
            if (in(mx, my, 6, 118 + i * 17, 96, 15)) { open(0); selected = i; onlyOn = false; return true; }
        if (tab == 0) {
            if (in(mx, my, X, 40, 70, 17)) { onlyOn = false; return true; }
            if (in(mx, my, X + 76, 40, 66, 17)) { onlyOn = true; return true; }
            var list = shown();
            for (int n = 0; n < list.size(); n++) {
                int i = list.get(n), x = X + (n % 2) * 161, y = 64 + (n / 2) * 52;
                if (!in(mx, my, x, y, 151, 47)) continue;
                binding = false;
                if (button == 1 || in(mx, my, x + 8, y + 32, 80, 12)) selected = i;
                else ProxyClient.toggle(i);
                return true;
            }
            if (selected >= 0 && in(mx, my, X + CW - 22, 223, 18, 16)) { selected = -1; binding = false; return true; }
            if (selected >= 0 && in(mx, my, X + 10, 242, CW - 20, 17)) { binding = true; return true; }
            if (selected == 4) {
                for (int i = 0; i < 4; i++)
                    if (in(mx, my, X + 10 + i * 48, 265, 45, 17)) { ProxyClient.show[i] = !ProxyClient.show[i]; return true; }
                if (in(mx, my, X + 204, 265, 98, 17)) { ProxyClient.hotbar = !ProxyClient.hotbar; return true; }
            }
        } else if (tab == 1) {
            if (in(mx, my, X + 248, 45, 64, 17)) { addFriend(); return true; }
            int y = 72;
            for (String name : ProxyClient.FRIENDS.all()) {
                if (in(mx, my, X + CW - 20, y, 20, 18)) { ProxyClient.FRIENDS.remove(name); return true; }
                y += 21;
            }
        } else {
            if (in(mx, my, X, 40, 50, 17)) { pickBg = false; return true; }
            if (in(mx, my, X + 54, 40, 40, 17)) { pickBg = true; return true; }
            double dx = mx - (X + 48), dy = my - 104;
            if (dx * dx + dy * dy <= R * R) {
                int col = wheel(dx, dy);
                if (pickBg) ProxyClient.bg = 0xFF000000 | ((col >> 2) & 0x3F3F3F);
                else ProxyClient.accent = col;
                return true;
            }
            for (int i = 0; i < FONTS.length; i++)
                if (in(mx, my, X + 130, 40 + i * 20, 182, 17)) { ProxyClient.font = i; return true; }
            if (in(mx, my, X, 156, CW, 17)) { ProxyClient.corner = (ProxyClient.corner + 1) % 4; return true; }
            for (int i = 0; i < 6; i++)
                if (in(mx, my, X + i * 53, 204, 50, 17)) { ProxyClient.bg = THEME_BG[i]; return true; }
            if (in(mx, my, X, 228, CW, 17)) { ProxyClient.radius = (ProxyClient.radius + 1) % 4; return true; }
            if (in(mx, my, X, 180, CW, 17)) {
                ProxyClient.scale = 1;
                ProxyClient.offX = ProxyClient.offY = 0;
                ProxyClient.accent = 0xFF76E637;
                ProxyClient.bg = 0xFF0B0B0F;
                ProxyClient.font = 0;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void open(int i) {
        tab = i;
        binding = false;
        nameField.visible = i == 1;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (moving) {
            ProxyClient.offX += (float) dx;
            ProxyClient.offY += (float) dy;
            return true;
        }
        if (resizing) {
            float l = left(), t = top();
            float s = (float) Math.max(0.6, Math.min(1.6, (mx - l) / W));
            ProxyClient.scale = s;
            // lewy gorny rog zostaje w miejscu
            ProxyClient.offX = l - (width - W * s) / 2;
            ProxyClient.offY = t - (height - H * s) / 2;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        moving = resizing = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void removed() {
        ProxyClient.save();
    }

    private void addFriend() {
        if (ProxyClient.FRIENDS.add(nameField.getText())) nameField.setText("");
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding) {
            KeyBinding bind = ProxyClient.keys[selected];
            bind.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(
                    key == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : key));
            KeyBinding.updateKeysByCode();
            client.options.write();
            binding = false;
            return true;
        }
        if (tab == 1 && key == GLFW.GLFW_KEY_ENTER) {
            addFriend();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
