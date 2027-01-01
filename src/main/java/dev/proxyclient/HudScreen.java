package dev.proxyclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class HudScreen extends Screen {
    private int drag = -1;
    private double gx, gy;

    public HudScreen() {
        super(Text.literal("Edytuj HUD"));
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        for (int i = 0; i < 6; i++) {
            int x = ProxyClient.hx(i, width), y = ProxyClient.hy(i, height);
            int w = ProxyClient.SIZE[i][0], h = ProxyClient.SIZE[i][1];
            ProxyScreen.round(c, x, y, w, h, 0xC0181820);
            c.drawBorder(x, y, w, h, ProxyClient.accent);
            c.drawText(textRenderer, ProxyClient.HUD[i], x + 3, y + 2, 0xFFFFFFFF, true);
        }
        c.drawCenteredTextWithShadow(textRenderer, "Przeciagnij elementy  |  PPM = domyslne  |  ESC = zapisz",
                width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 1) {
            ProxyClient.resetHud();
            return true;
        }
        for (int i = 5; i >= 0; i--) {
            int x = ProxyClient.hx(i, width), y = ProxyClient.hy(i, height);
            if (mx >= x && mx < x + ProxyClient.SIZE[i][0] && my >= y && my < y + ProxyClient.SIZE[i][1]) {
                drag = i;
                gx = mx - x;
                gy = my - y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (drag < 0) return false;
        ProxyClient.pos[drag][0] = (float) ((mx - gx) / width);
        ProxyClient.pos[drag][1] = (float) ((my - gy) / height);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = -1;
        return true;
    }

    @Override
    public void removed() {
        ProxyClient.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
