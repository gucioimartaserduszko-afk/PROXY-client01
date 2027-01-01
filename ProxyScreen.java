package dev.proxyclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class ProxyScreen extends Screen {
    private static final String[] TABS = {"PvP Helper", "Friends", "Settings"};
    private static final int W = 420, H = 250, R = 36;
    private static final String[] FONTS = {"Geist", "Poppins", "Roboto", "Montserrat", "Minecraft"};
    private static final String[] CORNERS = {"prawy dol", "lewy dol", "prawa gora", "lewa gora"};
    private boolean pickBg, moving, resizing;
    private static final Identifier LOGO = Identifier.of("proxyclient", "textures/gui/logo.png");
    private static final Item[] ICONS = {Items.DIAMOND_SWORD, Items.PLAYER_HEAD, Items.COMPARATOR};
    private int tab = 0, px, py;
    private int selected = -1;
    private boolean binding;
    private TextFieldWidget nameField;

    public ProxyScreen() {
        super(Text.literal("GG PROXY CLIENT"));
    }

    @Override
    protected void init() {
        px = 0;
        py = 0;
        nameField = new TextFieldWidget(textRenderer, px + 140, py + 64, 200, 12, Text.literal("Nick"));
        nameField.setMaxLength(16);
        nameField.setDrawsBackground(false);
        nameField.visible = tab == 1;
        addSelectableChild(nameField);
    }

    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        int r = Math.min(24, h * 2), W4 = w * 4, H4 = h * 4;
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

    private void text(DrawContext c, String s, int x, int y, int color) {
        Identifier id = ProxyClient.font == 4 ? Identifier.of("minecraft", "default")
                : Identifier.of("proxyclient", FONTS[ProxyClient.font].toLowerCase(java.util.Locale.ROOT));
        c.drawText(textRenderer, Text.literal(s).styled(st -> st.withFont(id)), x, y, color, false);
    }

    // Wszystko rysowane w tle, zeby blur Minecrafta nie rozmazywal GUI
    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x99000000);
    }

    private float left() { return (width - W * ProxyClient.scale) / 2 + ProxyClient.offX; }
    private float top() { return (height - H * ProxyClient.scale) / 2 + ProxyClient.offY; }
    private double localX(double x) { return (x - left()) / ProxyClient.scale; }
    private double localY(double y) { return (y - top()) / ProxyClient.scale; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        c.getMatrices().push();
        c.getMatrices().translate(left(), top(), 0);
        c.getMatrices().scale(ProxyClient.scale, ProxyClient.scale, 1);
        panel(c);
        if (nameField.visible) nameField.render(c, (int) localX(mx), (int) localY(my), delta);
        for (int i = 4; i <= 12; i += 4) c.fill(W - i, H - 4, W - i + 2, H - 2, ProxyClient.accent);
        c.getMatrices().pop();
    }

    private void panel(DrawContext c) {
        int accent = ProxyClient.accent;
        card(c, px, py, W, H, ProxyClient.bg, 0xFF2A2A2A);
        c.drawTexture(RenderLayer::getGuiTextured, LOGO, px + 36, py + 4, 0, 0, 56, 62, 232, 256, 232, 256);
        c.fill(px + 123, py + 8, px + 124, py + H - 8, 0xFF1F1F1F);
        text(c, "Kategorie", px + 14, py + 70, 0xFF6B6B6B);
        for (int i = 0; i < 3; i++) {
            int y = py + 82 + i * 22;
            if (tab == i) round(c, px + 9, y, 108, 19, 0xFF232323);
            round(c, px + 16, y + 6, 6, 6, tab == i ? accent : 0xFF5A5A5A);
            text(c, TABS[i], px + 28, y + 6, tab == i ? 0xFFFFFFFF : 0xFFA3A3A3);
        }
        card(c, px + 128, py + 10, W - 138, 30, 0xFF0F0F0F, 0xFF222222);
        text(c, TABS[tab], px + 140, py + 21, 0xFFFFFFFF);

        int x = px + 128, w = W - 138;
        if (tab == 0) {
            for (int i = 0; i < 4; i++) {
                int cx = x + (i % 2) * 143, cy = py + 50 + (i / 2) * 50;
                card(c, cx, cy, 139, 44, 0xFF101010, selected == i ? 0xFFDDDDDD : 0xFF242424);
                text(c, ProxyClient.MODS[i], cx + 10, cy + 9, 0xFFFFFFFF);
                round(c, cx + 9, cy + 24, 60, 13, 0xFF1F1F1F);
                text(c, keyName(i), cx + 14, cy + 27, 0xFF9A9A9A);
                boolean on = ProxyClient.on[i];
                round(c, cx + 104, cy + 25, 24, 12, on ? accent : 0xFF333333);
                round(c, cx + (on ? 118 : 106), cy + 27, 8, 8, 0xFFFFFFFF);
            }
            if (selected >= 0) {
                card(c, x, py + 156, w, 62, 0xFF0F0F0F, 0xFF262626);
                text(c, ProxyClient.MODS[selected], x + 12, py + 165, 0xFFFFFFFF);
                text(c, "X", x + w - 18, py + 165, 0xFF9A9A9A);
                text(c, "Klawisz przelaczania", x + 12, py + 182, 0xFF9A9A9A);
                card(c, x + 12, py + 194, w - 24, 17, 0xFF161616, 0xFF2A2A2A);
                text(c, binding ? "nacisnij klawisz... (ESC = brak)" : keyName(selected), x + 20, py + 199, 0xFFE8EAED);
            }
            text(c, "LPM: wlacz   PPM: opcje", x + 4, py + H - 18, 0xFF5A5A5A);
        } else if (tab == 1) {
            card(c, x, py + 58, 214, 20, 0xFF121212, 0xFF2A2A2A);
            if (nameField.getText().isEmpty()) text(c, "Nazwa gracza...", x + 12, py + 65, 0xFF6B6B6B);
            round(c, x + 220, py + 60, 50, 18, accent);
            text(c, "DODAJ", x + 229, py + 65, 0xFF000000);
            int y = py + 88;
            for (String name : ProxyClient.FRIENDS.all()) {
                if (y > py + H - 22) break;
                round(c, x, y, w, 18, 0xFF15171D);
                text(c, name, x + 10, y + 5, 0xFFE8EAED);
                text(c, "x", x + w - 14, y + 5, 0xFFFF5566);
                y += 21;
            }
        } else {
            button(c, x + 10, py + 52, 46, "Akcent", !pickBg);
            button(c, x + 60, py + 52, 40, "Tlo", pickBg);
            int cx = x + 56, cy = py + 116;
            for (int dx = -R; dx < R; dx += 2)
                for (int dy = -R; dy < R; dy += 2)
                    if (dx * dx + dy * dy <= R * R)
                        c.fill(cx + dx, cy + dy, cx + dx + 2, cy + dy + 2, wheel(dx, dy));
            for (int i = 0; i < FONTS.length; i++)
                button(c, x + 130, py + 52 + i * 20, 130, FONTS[i], ProxyClient.font == i);
            button(c, x + 10, py + 170, 250, "Powiadomienia: " + CORNERS[ProxyClient.corner], false);
            button(c, x + 10, py + 194, 250, "Reset GUI", false);
        }
    }

    private void button(DrawContext c, int x, int y, int w, String label, boolean on) {
        round(c, x, y, w, 17, on ? ProxyClient.accent : 0xFF22252D);
        text(c, label, x + 6, y + 5, on ? 0xFF000000 : 0xFFE8EAED);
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
        if (button == 0 && in(mx, my, W - 16, H - 16, 16, 16)) return resizing = true;
        if (button == 0 && in(mx, my, 0, 0, 126, 64)) return moving = true;
        for (int i = 0; i < 3; i++) {
            if (in(mx, my, px + 9, py + 82 + i * 22, 108, 19)) {
                tab = i;
                binding = false;
                nameField.visible = i == 1;
                return true;
            }
        }
        int x = px + 128, w = W - 138;
        if (tab == 0) {
            for (int i = 0; i < 4; i++) {
                if (in(mx, my, x + (i % 2) * 143, py + 50 + (i / 2) * 50, 139, 44)) {
                    binding = false;
                    if (button == 1) selected = i;
                    else ProxyClient.toggle(i);
                    return true;
                }
            }
            if (selected >= 0 && in(mx, my, x + w - 24, py + 160, 20, 18)) {
                selected = -1;
                binding = false;
                return true;
            }
            if (selected >= 0 && in(mx, my, x + 12, py + 194, w - 24, 17)) {
                binding = true;
                return true;
            }
        } else if (tab == 1) {
            if (in(mx, my, x + 220, py + 60, 50, 18)) {
                addFriend();
                return true;
            }
            int y = py + 88;
            for (String name : ProxyClient.FRIENDS.all()) {
                if (in(mx, my, x + w - 20, y, 20, 18)) {
                    ProxyClient.FRIENDS.remove(name);
                    return true;
                }
                y += 21;
            }
        } else {
            if (in(mx, my, x + 10, py + 52, 46, 17)) { pickBg = false; return true; }
            if (in(mx, my, x + 60, py + 52, 40, 17)) { pickBg = true; return true; }
            double dx = mx - (x + 56), dy = my - (py + 116);
            if (dx * dx + dy * dy <= R * R) {
                int col = wheel(dx, dy);
                // tlo dostaje przyciemniona wersje wybranego koloru, zeby tekst byl czytelny
                if (pickBg) ProxyClient.bg = 0xFF000000 | ((col >> 2) & 0x3F3F3F);
                else ProxyClient.accent = col;
                return true;
            }
            for (int i = 0; i < FONTS.length; i++)
                if (in(mx, my, x + 130, py + 52 + i * 20, 130, 17)) { ProxyClient.font = i; return true; }
            if (in(mx, my, x + 10, py + 170, 250, 17)) {
                ProxyClient.corner = (ProxyClient.corner + 1) % 4;
                return true;
            }
            if (in(mx, my, x + 10, py + 194, 250, 17)) {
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
