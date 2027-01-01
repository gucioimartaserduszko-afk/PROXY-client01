package dev.proxyclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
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
            "Twoja pozycja XYZ", "Ladowanie ataku w %", "Miecz gracza w celowniku", "Alarm prosby o teleport",
            "LPM: dripstone pod klape", "Wiadomosc cykliczna z limitem", "Zatrzymanie w powietrzu", "Zapis i powrot ukladu eq",
            "Automatyczne uzycie zupy", "Serca nad celem", "Skan statystyk gracza", "Szybkie wylaczenie modulow", "Kwadratowa ramka i Name Tags", "Automatyczne uderzanie widocznego gracza", "Swobodna kamera bez ruchu postaci"};
    private static final int W = 640, H = 360, R = 36, X = 130, CW = 500, GREEN = 0xFF4ADE80;
    // ESP i Aura są przypięte na początku, aby były widoczne od razu po otwarciu listy modów.
    private static final int[] MOD_DISPLAY_ORDER = {14, 15, 16, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 13};
    private static final String[] PARTS = {"Nick", "Set", "Miecz", "%"};
    private static final String[] THEMES = {"Ciemny", "Polnoc", "Grafit", "Fiolet", "Las", "Bordo"};
    private static final int[] THEME_BG = {0xFF0B0B0F, 0xFF0A1020, 0xFF1A1A1C, 0xFF160F24, 0xFF0B1710, 0xFF1C0C10};
    private static final String[] ROUNDS = {"brak", "male", "srednie", "duze"};
    private static final int[] DOTS = {0xFF8B6CF6, 0xFF3B82F6, 0xFF14B8A6, 0xFF4ADE80, 0xFFEC4899, 0xFFEF4444, 0xFFFACC15};
    private static final String[] SETTING = {"Motyw", "Kolor akcentu", "Zaokrąglenie rogów", "Czcionka",
            "Przyciemnienie tła", "Układ HUD", "Wygląd"};
    private static final String[] HINT = {"Kolory tła i kart", "Przyciski i przełączniki", "Od kanciastych do okrągłych",
            "Gładka lub klasyczna", "Gra za oknem", "Przesuń elementy", "Przywróć domyślny"};
    private static final String[] CTRL = {"Klawisz otwierania okna", "Zamykaj tym samym klawiszem",
            "Pamiętaj ostatnią stronę", "Dźwięk kliknięć", "Stopka okna", "Statystyki automatycznie (/stats)", "Safe Mode (blokuje GUI)"};
    private static final String[] SUBS = {"Wygląd", "Sterowanie", "Widok", "Profil"};
    private static final int[] SUBX = {80, 144, 222, 280}, SUBW = {60, 74, 54, 54};
    private static final String[] VIEW = {"Jasność", "Smooth lighting", "Ręka: lewo / prawo", "Ręka: dół / góra",
            "Ręka: bliżej / dalej", "Ręka: rozmiar"};
    private final TextFieldWidget[] fakes = new TextFieldWidget[7];
    private final long opened = System.currentTimeMillis();
    private int tab = 0, selected = -1, sub = 0, bindWhat = 0;
    private boolean binding, onlyOn, pickBg, moving, resizing, scrollDragging;
    private int resizeMode;
    private double resizeMouseX, resizeMouseY;
    private float resizeStartLeft, resizeStartTop, resizeStartScale;
    private TextFieldWidget nameField, search, chatField;
    private int scroll = 0;
    private int scanTab = 0, scanScroll = 0, openOn = -1;
    private static final Identifier CIRCLE = Identifier.of("proxyclient", "textures/gui/circle.png");
    private static final Identifier ICONS = Identifier.of("proxyclient", "textures/gui/icons.png");

    public ProxyScreen() {
        super(Text.literal("PROXY CLIENT"));
    }

    public ProxyScreen(int mod) {
        this();
        openOn = mod;
    }

    @Override
    protected void init() {
        if (ProxyClient.remember) tab = ProxyClient.lastTab;
        if (openOn >= 0) { tab = 0; selected = openOn; }
        nameField = new TextFieldWidget(textRenderer, X + 12, 50, 220, 12, Text.literal("Nick"));
        nameField.setMaxLength(16);
        nameField.setDrawsBackground(false);
        nameField.visible = tab == 1;
        addSelectableChild(nameField);
        search = new TextFieldWidget(textRenderer, X + CW - 142, 12, 134, 12, Text.literal("Szukaj"));
        search.setDrawsBackground(false);
        search.setChangedListener(t -> scroll = 0);
        search.visible = tab == 0;
        addSelectableChild(search);
        chatField = new TextFieldWidget(textRenderer, X + 16, 174, CW - 32, 13, Text.literal("Wiadomosc AutoChat"));
        chatField.setMaxLength(180);
        chatField.setDrawsBackground(false);
        chatField.setText(ProxyClient.chatMessage);
        chatField.setChangedListener(t -> { ProxyClient.chatMessage = t; ProxyClient.save(); });
        addSelectableChild(chatField);
        for (int i = 0; i < 7; i++) {
            final int n = i;
            fakes[i] = new TextFieldWidget(textRenderer, X + 116, 50 + i * 31, 250, 12, Text.literal(ProxyClient.LABELS[i]));
            fakes[i].setMaxLength(24);
            fakes[i].setDrawsBackground(false);
            fakes[i].setText(ProxyClient.fake[i]);
            fakes[i].setChangedListener(t -> ProxyClient.fake[n] = t);
            addSelectableChild(fakes[i]);
        }
    }

    static void round(DrawContext c, int x, int y, int w, int h, int color) {
        int r = Math.min(new int[]{0, 4, 8, 11}[ProxyClient.radius], Math.min(w, h) / 2);
        if (r == 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x + r, y, x + w - r, y + h, color);
        c.fill(x, y + r, x + r, y + h - r, color);
        c.fill(x + w - r, y + r, x + w, y + h - r, color);
        // cwiartki wygladzonego kola
        for (int i = 0; i < 4; i++)
            c.drawTexture(RenderLayer::getGuiTextured, CIRCLE, i % 2 == 0 ? x : x + w - r, i < 2 ? y : y + h - r,
                    (i % 2) * 16, (i / 2) * 16, r, r, 16, 16, 32, 32, color);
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

    private float eff() {
        float g = (float) client.getWindow().getScaleFactor();
        return Math.max(1, Math.round(ProxyClient.scale * g)) / g;
    }

    private void text(DrawContext c, String s, int x, int y, int color) {
        Identifier id = ProxyClient.fontId(eff());
        c.drawText(textRenderer, Text.literal(s).styled(st -> st.withFont(id)), x, y, color, false);
    }

    private float snap(float v) {
        float g = (float) client.getWindow().getScaleFactor();
        return Math.round(v * g) / g;
    }

    private float left() { return snap((width - W * eff()) / 2 + ProxyClient.offX); }
    private float top() { return snap((height - H * eff()) / 2 + ProxyClient.offY); }
    private double localX(double x) { return (x - left()) / eff(); }
    private double localY(double y) { return (y - top()) / eff(); }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, (ProxyClient.dim * 22) << 24);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        c.getMatrices().push();
        // wysuwanie menu przy otwieraniu
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 220f);
        float rest = (1 - t) * (1 - t) * (1 - t);
        c.getMatrices().translate(left(), top() + rest * 40, 0);
        c.getMatrices().scale(eff(), eff(), 1);
        panel(c);
        for (var f : fakes) {
            f.visible = tab == 2 && sub == 3;
            if (f.visible) f.render(c, (int) localX(mx), (int) localY(my), delta);
        }
        if (nameField.visible) nameField.render(c, (int) localX(mx), (int) localY(my), delta);
        search.visible = tab == 0 && selected < 0;
        if (search.visible) search.render(c, (int) localX(mx), (int) localY(my), delta);
        chatField.visible = tab == 0 && selected == 7;
        if (chatField.visible) chatField.render(c, (int) localX(mx), (int) localY(my), delta);
        c.getMatrices().pop();
    }

    private java.util.List<Integer> shown() {
        var list = new java.util.ArrayList<Integer>();
        String q = search.getText().toLowerCase(java.util.Locale.ROOT);
        for (int i : MOD_DISPLAY_ORDER)
            if ((!onlyOn || ProxyClient.on[i]) && ProxyClient.MODS[i].toLowerCase(java.util.Locale.ROOT).contains(q))
                list.add(i);
        return list;
    }

    private int gridColumns() {
        // Układ reaguje na rozmiar panelu: mały = 2 kolumny, normalny/duży = 3.
        // Zachowujemy czytelną szerokość kart zamiast ściskać je do 4 kolumn.
        return ProxyClient.scale < 0.92f ? 2 : 3;
    }

    private int pageSize() { return gridColumns() * 2; }

    private int maxScroll() {
        return Math.max(0, (shown().size() + pageSize() - 1) / pageSize() - 1);
    }

    private void icon(DrawContext c, int i, int x, int y, int color) {
        c.drawTexture(RenderLayer::getGuiTextured, ICONS, x, y, i * 32, 0, 11, 11, 32, 32, 288, 32, color);
    }

    private void panel(DrawContext c) {
        int accent = ProxyClient.accent, count = 0;
        round(c, 0, 0, W, H, (ProxyClient.bg & 0xFFFFFF) | ((255 - ProxyClient.see * 25) << 24));
        c.fill(X - 10, 1, X - 9, H - 1, shade(23));

        round(c, 8, 7, 28, 28, accent);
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
            if (tab == i) round(c, 6, y, 108, 15, shade(24));
            icon(c, new int[]{6, 8, 7}[i], 12, y + 2, tab == i ? accent : 0xFFA5A5AD);
            text(c, TABS[i], 28, y + 4, tab == i ? 0xFFFFFFFF : 0xFFA5A5AD);
        }
        if (tab == 0 && selected == 12) round(c, 6, 103, 108, 13, shade(24));
        icon(c, 3, 11, 104, tab == 0 && selected == 12 ? accent : 0xFFA5A5AD);
        text(c, "PROXY Scan", 27, 106, tab == 0 && selected == 12 ? 0xFFFFFFFF : 0xFFA5A5AD);
        text(c, "MODY", 10, 120, 0xFF66666E);
        for (int row = 0; row < MOD_DISPLAY_ORDER.length; row++) {
            int i = MOD_DISPLAY_ORDER[row];
            int y = 130 + row * 12;
            boolean sel = tab == 0 && selected == i;
            if (ProxyClient.on[i]) count++;
            if (sel) round(c, 6, y, 108, 12, shade(24));
            icon(c, Math.min(8, i == 6 ? 3 : i), 11, y + 1, sel ? accent : 0xFFA5A5AD);
            text(c, ProxyClient.MODS[i], 27, y + 3, sel ? 0xFFFFFFFF : 0xFFA5A5AD);
            round(c, 107, y + 4, 5, 5, ProxyClient.on[i] ? GREEN : 0xFF55555E);
        }

        text(c, tab == 0 && selected >= 0 ? ProxyClient.MODS[selected] : TABS[tab], X, 14, 0xFFFFFFFF);
        c.fill(X - 9, 32, W - 1, 33, shade(23));
        if (ProxyClient.footer) round(c, X, H - 15, 5, 5, GREEN);
        if (ProxyClient.footer) text(c, "Klient aktywny  -  włączone: " + count + "/" + ProxyClient.MODS.length + (ProxyClient.safeMode ? "  •  SAFE MODE" : ""), X + 10, H - 16, 0xFF85858D);
        // Widoczne uchwyty-resizery: narożniki oraz środek każdej krawędzi.
        // Przeciąganie dowolnego z nich zmienia skalę całego panelu proporcjonalnie.
        int grip = 0xFF777782;
        int softGrip = 0xFF4A4A55;
        for (int k = 0; k < 3; k++) {
            c.fill(W - 12 - k * 3, H - 12, W - 11 - k * 3, H - 4, grip);
            c.fill(W - 12, H - 12 - k * 3, W - 4, H - 11 - k * 3, grip);
            c.fill(4 + k * 3, H - 12, 5 + k * 3, H - 4, grip);
            c.fill(4, H - 12 - k * 3, 12, H - 11 - k * 3, grip);
            c.fill(W - 12 - k * 3, 4, W - 11 - k * 3, 12, grip);
            c.fill(W - 12, 4 + k * 3, W - 4, 5 + k * 3, grip);
            c.fill(4 + k * 3, 4, 5 + k * 3, 12, grip);
            c.fill(4, 4 + k * 3, 12, 5 + k * 3, grip);
        }
        // Strzałki na krawędziach pokazują kierunek przeciągania.
        text(c, "↔", W / 2 - 5, 1, softGrip);
        text(c, "↔", W / 2 - 5, H - 10, softGrip);
        text(c, "↕", 1, H / 2 - 4, softGrip);
        text(c, "↕", W - 10, H / 2 - 4, softGrip);

        if (tab == 0) {
            if (selected < 0) {
                round(c, X + CW - 150, 8, 150, 18, shade(15));
                if (search.getText().isEmpty()) text(c, "Szukaj modów...", X + CW - 142, 13, 0xFF66666E);
                button(c, X, 40, 70, "Wszystkie", !onlyOn);
                button(c, X + 76, 40, 66, "Włączone", onlyOn);
                var list = shown();
                scroll = Math.min(scroll, maxScroll());
                int cols = gridColumns(), page = pageSize();
                int gap = 14;
                int cardW = (CW - (cols - 1) * gap) / cols;
                for (int n = scroll * page; n < list.size() && n < (scroll + 1) * page; n++) {
                    int local = n - scroll * page;
                    int i = list.get(n), x = X + (local % cols) * (cardW + gap), y = 66 + (local / cols) * 112;
                    boolean on = ProxyClient.on[i];
                    card(c, x, y, cardW, 98, shade(10), shade(26));
                    round(c, x + 10, y + 10, 23, 23, shade(30));
                    icon(c, Math.min(8, i == 6 ? 3 : i), x + 16, y + 16, accent);
                    text(c, ProxyClient.MODS[i], x + 40, y + 12, 0xFFFFFFFF);
                    round(c, x + 40, y + 25, 5, 5, on ? GREEN : 0xFF55555E);
                    text(c, on ? "Włączony" : "Wyłączony", x + 49, y + 23, 0xFF85858D);
                    text(c, DESC[i], x + 10, y + 46, 0xFFA0A0A8);
                    int toggleX = x + cardW - 40;
                    round(c, x + 10, y + 72, Math.min(90, cardW - 58), 17, shade(21));
                    text(c, "Ustawienia  >", x + 20, y + 77, 0xFFD5D5DA);
                    round(c, toggleX, y + 74, 30, 14, on ? accent : shade(41));
                    round(c, x + (on ? cardW - 22 : cardW - 38), y + 76, 10, 10, 0xFFFFFFFF);
                }
                int trackY = 66, trackH = H - 114;
                int total = maxScroll() + 1;
                int thumbH = Math.max(24, trackH / total);
                int thumbY = trackY + (total <= 1 ? 0 : (trackH - thumbH) * scroll / (total - 1));
                round(c, W - 9, trackY, 5, trackH, shade(18));
                round(c, W - 9, thumbY, 5, thumbH, accent);
            } else if (selected == 9) {
                drawKostka(c);
            } else if (selected == 12) {
                drawScan(c);
            } else {
                button(c, X, 40, 70, "< Wroc", false);
                card(c, X, 66, CW, 190, shade(10), shade(26));
                icon(c, Math.min(8, selected == 6 ? 3 : selected), X + 14, 78, accent);
                text(c, ProxyClient.MODS[selected], X + 32, 80, 0xFFFFFFFF);
                text(c, "USTAWIENIA MODUŁU", X + 12, 101, 0xFF777780);
                button(c, X + 12, 112, 150, binding ? "Naciśnij klawisz..." : "Bind: " + keyName(selected), false);
                button(c, X + 170, 112, 150, ProxyClient.on[selected] ? "Wyłącz moduł" : "Włącz moduł", ProxyClient.on[selected]);
                button(c, X + 328, 112, 160, "Edytuj HUD", false);
                if (selected == 5) {
                    button(c, X + 12, 172, 174, "Dzwiek: " + ProxyClient.SOUNDS[ProxyClient.sound], false);
                    button(c, X + 192, 172, 174, "Glosnosc: " + ProxyClient.volume + "%", false);
                    button(c, X + 12, 196, 174, "Czytaj na glos", ProxyClient.speak);
                    button(c, X + 192, 196, 174, "Testuj", false);
                }
                if (selected == 4) {
                    for (int i = 0; i < 4; i++) button(c, X + 12 + i * 56, 172, 52, PARTS[i], ProxyClient.show[i]);
                    button(c, X + 236, 172, 130, ProxyClient.hotbar ? "Nad paskiem" : "Przy celu", false);
                }
                if (selected == 7) {
                    round(c, X + 12, 172, CW - 24, 17, shade(15));
                    button(c, X + 12, 196, 174, "Interwal: " + ProxyClient.chatInterval + " s", false);
                    text(c, "Nie dodaje losowych znakow do omijania antyspamu.", X + 12, 222, 0xFFAAAAAA);
                }
                if (selected == 6) text(c, "Trzymaj LPM na klapie od spodu; dripstone musi byc w hotbarze.", X + 12, 178, 0xFFAAAAAA);
                if (selected == 8) text(c, "K zatrzymuje ruch postaci, gdy jest w powietrzu.", X + 12, 178, 0xFFAAAAAA);
                if (selected == 10) button(c, X + 12, 172, CW - 24, "Prog zdrowia: " + ProxyClient.soupThreshold + " serc", false);
                if (selected == 11) text(c, "Pokazuje zdrowie gracza wskazywanego celownikiem.", X + 12, 178, 0xFFAAAAAA);
                if (selected == 13) text(c, "Wylacza pozostale moduly klienta. Nie usuwa plikow.", X + 12, 178, 0xFFAAAAAA);
                if (selected == 14) {
                    int tw = 230;
                    optionTile(c, X + 12, 144, tw, "Name Tags", "Nick nad graczem", ProxyClient.espNick);
                    optionTile(c, X + 254, 144, tw, "Zbroja i set", "Wyświetl ekwipunek", ProxyClient.espArmor);
                    optionTile(c, X + 12, 194, tw, "Ping", "Opóźnienie gracza", ProxyClient.espPing);
                    optionTile(c, X + 254, 194, tw, "Ramka ESP", "Kwadratowy obrys celu", ProxyClient.espBox);
                }
                if (selected == 16) {
                    optionTile(c, X + 12, 150, 230, "Freecam", "WASD · Spacja góra · Shift dół", ProxyClient.on[16]);
                    card(c, X + 254, 150, 230, 42, shade(13), shade(31));
                    text(c, "Prędkość kamery", X + 264, 158, 0xFFF0F0F4);
                    text(c, "Sprint przyspiesza ruch", X + 264, 174, 0xFF85858D);
                    text(c, "F6 przełącza moduł. Postać pozostaje w miejscu.", X + 12, 208, 0xFF9999A2);
                }
                if (selected == 15) {
                    optionTile(c, X + 12, 150, 230, "Tryb celu", ProxyClient.auraNearest ? "Najbliższy widoczny gracz" : "Gracz pod celownikiem", ProxyClient.auraNearest);
                    card(c, X + 254, 150, 230, 42, shade(13), shade(31));
                    text(c, "Zasięg ataku", X + 264, 158, 0xFFF0F0F4);
                    text(c, ProxyClient.auraRange + " bloków  ·  kliknij, aby zmienić", X + 264, 174, 0xFF85858D);
                    text(c, "Aura działa tylko na widoczny cel w ustawionym zasięgu.", X + 12, 208, 0xFF9999A2);
                    text(c, "Znajomi są pomijani.", X + 12, 226, 0xFF777780);
                }
            }
        } else if (tab == 1) {
            card(c, X, 44, 240, 20, shade(10), shade(26));
            if (nameField.getText().isEmpty()) text(c, "Nazwa gracza...", X + 12, 51, 0xFF66666E);
            button(c, X + 248, 45, 64, "Dodaj", true);
            int y = 72;
            var friends = ProxyClient.FRIENDS.all();
            if (friends.isEmpty()) {
                card(c, X, 82, CW, 76, shade(8), shade(22));
                text(c, "Twoja lista znajomych jest pusta", X + 14, 102, 0xFFE8EAED);
                text(c, "Wpisz nick powyżej i kliknij Dodaj.", X + 14, 121, 0xFF85858D);
            }
            for (String name : friends) {
                if (y > H - 40) break;
                round(c, X, y, CW, 20, shade(10));
                text(c, name, X + 10, y + 6, 0xFFE8EAED);
                text(c, "x", X + CW - 14, y + 6, 0xFFFF5566);
                y += 24;
            }
        } else if (sub == 2) {
            var o = client.options;
            String[] val = {Math.round(o.getGamma().getValue() * 100) + "%", o.getAo().getValue() ? "Wł." : "Wył.",
                    fmt(ProxyClient.vm[0]), fmt(ProxyClient.vm[1]), fmt(ProxyClient.vm[2]), fmt(ProxyClient.vm[3])};
            for (int i = 0; i < 6; i++) {
                int y = 40 + i * 33;
                card(c, X, y, CW, 30, shade(10), shade(22));
                text(c, VIEW[i], X + 9, y + 11, 0xFFFFFFFF);
                button(c, X + CW - 100, y + 6, 20, "-", false);
                text(c, val[i], X + CW - 70, y + 11, 0xFFD5D5DA);
                button(c, X + CW - 28, y + 6, 20, "+", false);
            }
        } else if (sub == 3) {
            for (int i = 0; i < 7; i++) {
                int y = 40 + i * 31;
                card(c, X, y, CW, 28, shade(10), ProxyClient.fake[i].isEmpty() ? shade(22) : accent);
                text(c, ProxyClient.LABELS[i], X + 9, y + 10, 0xFFFFFFFF);
                round(c, X + 108, y + 5, CW - 114, 18, shade(3));
                if (ProxyClient.fake[i].isEmpty() && !fakes[i].isFocused())
                    text(c, "prawdziwa wartość", X + 116, y + 10, 0xFF5F5F68);
            }
            button(c, X + CW - 70, 260, 70, "Wyczyść", false);
            text(c, "Widzisz to tylko Ty", X + 9, 265, 0xFF77777F);
        } else if (sub == 1) {
            card(c, X, 272, CW, 18, shade(10), shade(22));
            text(c, "Przezroczystość okna", X + 9, 277, 0xFFFFFFFF);
            button(c, X + CW - 100, 272, 92, (ProxyClient.see * 10) + "%", false);
            boolean[] v = {false, ProxyClient.closeSame, ProxyClient.remember, ProxyClient.clicks, ProxyClient.footer, ProxyClient.autoStats, ProxyClient.safeMode};
            for (int i = 0; i < 7; i++) {
                int y = 40 + i * 33;
                card(c, X, y, CW, 30, shade(10), shade(22));
                text(c, CTRL[i], X + 9, y + 11, 0xFFFFFFFF);
                if (i == 0) {
                    var k = ProxyClient.guiKey;
                    String label = binding && bindWhat == 1 ? "naciśnij..."
                            : k.isUnbound() ? "Brak" : k.getBoundKeyLocalizedText().getString();
                    button(c, X + CW - 100, y + 6, 92, label, false);
                } else {
                    round(c, X + CW - 38, y + 8, 30, 14, v[i] ? accent : shade(41));
                    round(c, X + CW - (v[i] ? 20 : 36), y + 10, 10, 10, 0xFFFFFFFF);
                }
            }
        } else {
            for (int i = 0; i < 7; i++) {
                int y = 40 + i * 33;
                card(c, X, y, CW, 30, shade(10), shade(22));
                text(c, SETTING[i], X + 9, y + 5, 0xFFFFFFFF);
                text(c, HINT[i], X + 9, y + 17, 0xFF77777F);
            }
            for (int i = 0; i < 6; i++)
                button(c, X + 130 + i * 40, 46, 38, THEMES[i], ProxyClient.bg == THEME_BG[i]);
            for (int i = 0; i < 7; i++) {
                int x = X + 188 + i * 20;
                if (ProxyClient.accent == DOTS[i]) round(c, x - 2, 79, 18, 18, 0xFFFFFFFF);
                round(c, x, 81, 14, 14, DOTS[i]);
            }
            for (int dx = -12; dx < 12; dx++)
                for (int dy = -12; dy < 12; dy++)
                    if (dx * dx + dy * dy <= 144) c.fill(X + 350 + dx, 88 + dy, X + 351 + dx, 89 + dy, wheel(dx * 3, dy * 3));
            for (int i = 0; i < 4; i++)
                button(c, X + 150 + i * 56, 112, 53, ROUNDS[i], ProxyClient.radius == i);
            for (int i = 0; i < 5; i++)
                button(c, X + 130 + i * 48, 145, 46, i == 4 ? "MC" : FONTS[i].equals("Montserrat") ? "Mont." : FONTS[i],
                        ProxyClient.font == i);
            for (int i = 0; i < 10; i++)
                round(c, X + 210 + i * 16, 180, 14, 14, i < ProxyClient.dim ? accent : shade(30));
            button(c, X + 260, 211, 108, "Edytuj HUD", false);
            button(c, X + 260, 244, 108, "Reset", false);
        }
        if (tab == 2)
            for (int i = 0; i < 4; i++) button(c, X + SUBX[i], 8, SUBW[i], SUBS[i], sub == i);
        for (int i = 4; i <= 10; i += 3) c.fill(W - i, H - 4, W - i + 1, H - 3, 0xFF85858D);
    }

    private void toggleSwitch(DrawContext c, int x, int y, boolean on) {
        round(c, x, y, 30, 14, on ? ProxyClient.accent : shade(41));
        round(c, x + (on ? 18 : 2), y + 2, 10, 10, 0xFFFFFFFF);
    }

    private void optionTile(DrawContext c, int x, int y, int w, String title, String hint, boolean enabled) {
        card(c, x, y, w, 42, shade(13), shade(31));
        text(c, title, x + 10, y + 8, 0xFFF0F0F4);
        text(c, hint, x + 10, y + 24, 0xFF85858D);
        toggleSwitch(c, x + w - 42, y + 14, enabled);
    }

    private void drawKostka(DrawContext c) {
        text(c, "Ctrl+I zapisz  -  Ctrl+O przywróć", X + CW - 190, 14, 0xFF77777F);
        text(c, "UKŁAD EKWIPUNKU", X, 40, 0xFF77777F);
        toggleSwitch(c, X + CW - 30, 37, ProxyClient.on[9]);
        card(c, X, 54, CW, 88, shade(10), shade(26));
        text(c, "Zapisany układ", X + 12, 63, 0xFFFFFFFF);
        boolean has = ProxyClient.layout != null;
        round(c, X + 12, 80, 5, 5, has ? GREEN : 0xFF55555E);
        text(c, has ? "Układ jest zapisany lokalnie." : "Brak zapisanego układu.", X + 22, 78, 0xFFD5D5DA);
        button(c, X + 12, 95, 114, "Zapisz układ", true);
        round(c, X + 132, 95, 114, 17, 0xFF17331F);
        text(c, "Przywróć układ", X + 139, 100, 0xFF8CE6A8);
        round(c, X + 252, 95, 114, 17, 0xFF3A1A1E);
        text(c, "Usuń zapis", X + 259, 100, 0xFFFF8A8A);
        text(c, ProxyClient.layoutInfo, X + 12, 124, 0xFFA0A0A8);
        card(c, X, 150, CW, 80, shade(10), shade(26));
        text(c, "Skróty", X + 12, 160, 0xFFFFFFFF);
        text(c, "Ctrl+I zapisuje, Ctrl+O przywraca, J otwiera to okno.", X + 12, 177, 0xFFA0A0A8);
        text(c, "Klawisze I/O/J zmienisz w Sterowaniu; Ctrl zostaje.", X + 12, 190, 0xFFA0A0A8);
        text(c, "Działa przy pustym kursorze i bez otwartego kontenera.", X + 12, 203, 0xFFA0A0A8);
    }

    private void clickKostka(double mx, double my) {
        if (in(mx, my, X + CW - 30, 37, 30, 14)) ProxyClient.toggle(9);
        else if (in(mx, my, X + 12, 95, 114, 17)) ProxyClient.saveLayout(client);
        else if (in(mx, my, X + 132, 95, 114, 17)) ProxyClient.restoreLayout(client);
        else if (in(mx, my, X + 252, 95, 114, 17)) ProxyClient.deleteLayout();
    }

    private java.util.List<ProxyClient.Seen> seen() {
        var list = new java.util.ArrayList<>(ProxyClient.SEEN.values());
        java.util.Comparator<ProxyClient.Seen> cmp = java.util.Comparator.comparingInt(ProxyClient.Seen::score);
        list.removeIf(p -> ProxyClient.BLACKLIST.contains(p.name()));
        list.sort(ProxyClient.weakestFirst ? cmp : cmp.reversed());
        return list;
    }

    private void drawScan(DrawContext c) {
        button(c, X, 40, 52, "Radar", scanTab == 0);
        button(c, X + 58, 40, 70, "Blacklist (" + ProxyClient.BLACKLIST.size() + ")", scanTab == 1);
        button(c, X + 134, 40, 74, "Ustawienia", scanTab == 2);
        text(c, "Skan", X + CW - 60, 45, ProxyClient.on[12] ? GREEN : 0xFF85858D);
        toggleSwitch(c, X + CW - 30, 41, ProxyClient.on[12]);
        if (scanTab == 0) {
            button(c, X, 62, 92, ProxyClient.weakestFirst ? "Top: najsłabsi" : "Top: najsilniejsi", false);
            button(c, X + 98, 62, 44, "Reset", false);
            var list = seen();
            text(c, list.size() + " graczy" + (ProxyClient.scanNetherite
                    ? " - wymagany netherite na sobie lub w ręce" : ""), X, 85, 0xFFA0A0A8);
            text(c, "Gracz", X + 10, 99, 0xFF66666E);
            text(c, "HP", X + 128, 99, 0xFF66666E);
            text(c, "Zbroja", X + 162, 99, 0xFF66666E);
            text(c, "Ręce", X + 240, 99, 0xFF66666E);
            text(c, "#", X + 262, 99, 0xFF66666E);
            text(c, "Staty", X + 282, 99, 0xFF66666E);
            scanScroll = Math.max(0, Math.min(scanScroll, list.size() - 7));
            for (int n = scanScroll; n < list.size() && n < scanScroll + 7; n++) {
                var p = list.get(n);
                int y = 110 + (n - scanScroll) * 27;
                round(c, X, y, CW, 25, shade(10));
                text(c, p.name(), X + 10, y + 4, 0xFFFFFFFF);
                text(c, p.time(), X + 10, y + 15, 0xFF66666E);
                text(c, String.valueOf(Math.round(p.health() / 2f)), X + 128, y + 9, 0xFFFF6B6B);
                for (int i = 0; i < 4; i++)
                    if (!p.armor()[i].isEmpty()) c.drawItem(p.armor()[i], X + 160 + i * 20, y + 4);
                if (!p.hand().isEmpty()) c.drawItem(p.hand(), X + 240, y + 4);
                text(c, "#" + (n + 1), X + 260, y + 9, ProxyClient.accent);
                int[] st = ProxyClient.statsOf(p.name());
                text(c, "K: " + (st == null || st[0] < 0 ? "?" : st[0]), X + 282, y + 4, 0xFFE8EAED);
                text(c, "D: " + (st == null || st[1] < 0 ? "?" : st[1]), X + 282, y + 15, 0xFFA0A0A8);
                button(c, X + CW - 54, y + 4, 52, "Blacklist", true);
            }
        } else if (scanTab == 1) {
            if (ProxyClient.BLACKLIST.isEmpty()) text(c, "Blacklist jest pusta.", X, 70, 0xFFA0A0A8);
            var names = new java.util.ArrayList<>(ProxyClient.BLACKLIST);
            scanScroll = Math.max(0, Math.min(scanScroll, names.size() - 11));
            for (int n = scanScroll; n < names.size() && n < scanScroll + 11; n++) {
                int y = 64 + (n - scanScroll) * 21;
                round(c, X, y, CW, 18, shade(10));
                text(c, names.get(n), X + 10, y + 5, 0xFFE8EAED);
                text(c, "x", X + CW - 14, y + 5, 0xFFFF5566);
            }
        } else {
            button(c, X, 66, CW, "Tylko gracze z netherite: " + (ProxyClient.scanNetherite ? "ON" : "OFF"), ProxyClient.scanNetherite);
            button(c, X, 90, CW, "Automatyczne /stats na celowniku: " + (ProxyClient.scanAuto ? "ON" : "OFF"), ProxyClient.scanAuto);
            button(c, X, 114, CW, "Klawisz przełączania: " + (binding ? "naciśnij..." : keyName(12)), false);
        }
    }

    private void clickScan(double mx, double my) {
        if (in(mx, my, X, 40, 52, 17)) { scanTab = 0; scanScroll = 0; }
        else if (in(mx, my, X + 58, 40, 70, 17)) { scanTab = 1; scanScroll = 0; }
        else if (in(mx, my, X + 134, 40, 74, 17)) scanTab = 2;
        else if (in(mx, my, X + CW - 30, 41, 30, 14)) ProxyClient.toggle(12);
        else if (scanTab == 0) {
            if (in(mx, my, X, 62, 92, 17)) ProxyClient.weakestFirst = !ProxyClient.weakestFirst;
            else if (in(mx, my, X + 98, 62, 44, 17)) { ProxyClient.SEEN.clear(); scanScroll = 0; }
            var list = seen();
            for (int n = scanScroll; n < list.size() && n < scanScroll + 7; n++)
                if (in(mx, my, X + CW - 54, 114 + (n - scanScroll) * 27, 52, 17)) {
                    ProxyClient.BLACKLIST.add(list.get(n).name());
                    ProxyClient.save();
                }
        } else if (scanTab == 1) {
            var names = new java.util.ArrayList<>(ProxyClient.BLACKLIST);
            for (int n = scanScroll; n < names.size() && n < scanScroll + 11; n++)
                if (in(mx, my, X + CW - 20, 64 + (n - scanScroll) * 21, 20, 18)) {
                    ProxyClient.BLACKLIST.remove(names.get(n));
                    ProxyClient.save();
                }
        } else {
            if (in(mx, my, X, 66, CW, 17)) { ProxyClient.scanNetherite = !ProxyClient.scanNetherite; ProxyClient.SEEN.clear(); ProxyClient.save(); }
            else if (in(mx, my, X, 90, CW, 17)) { ProxyClient.scanAuto = !ProxyClient.scanAuto; ProxyClient.save(); }
            else if (in(mx, my, X, 114, CW, 17)) { binding = true; bindWhat = 0; }
        }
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
        if (ProxyClient.clicks && in(mx, my, 0, 0, W, H))
            client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                    net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1f));
        for (int i = 0; tab == 2 && i < 4; i++)
            if (in(mx, my, X + SUBX[i], 8, SUBW[i], 17)) { sub = i; binding = false; return true; }
        if (button == 0 && tab == 0 && selected < 0 && in(mx, my, W - 14, 66, 14, H - 114)) {
            int trackY = 66, trackH = H - 114, total = maxScroll() + 1;
            int thumbH = Math.max(24, trackH / total);
            int thumbY = trackY + (total <= 1 ? 0 : (trackH - thumbH) * scroll / (total - 1));
            scrollDragging = true;
            if (my < thumbY || my >= thumbY + thumbH) {
                scroll = Math.max(0, Math.min(total - 1,
                        (int)Math.round((my - trackY - thumbH / 2.0) * (total - 1) / Math.max(1, trackH - thumbH))));
            }
            return true;
        }
        if (button == 0) {
            int edge = 13;
            boolean leftEdge = mx >= 0 && mx <= edge;
            boolean rightEdge = mx >= W - edge && mx <= W;
            boolean topEdge = my >= 0 && my <= edge;
            boolean bottomEdge = my >= H - edge && my <= H;
            if (leftEdge || rightEdge || topEdge || bottomEdge) {
                resizeMode = (leftEdge ? 1 : 0) | (rightEdge ? 2 : 0)
                        | (topEdge ? 4 : 0) | (bottomEdge ? 8 : 0);
                if (resizeMode == 0) resizeMode = 10;
                resizing = true;
                resizeMouseX = screenX; resizeMouseY = screenY;
                resizeStartLeft = left(); resizeStartTop = top(); resizeStartScale = ProxyClient.scale;
                return true;
            }
        }
        if (button == 0 && in(mx, my, 0, 0, X - 10, 36)) return moving = true;
        for (int i = 0; i < 3; i++)
            if (in(mx, my, 6, 51 + i * 17, 108, 15)) { open(i); return true; }
        if (in(mx, my, 6, 103, 108, 13)) { open(0); selected = 12; return true; }
        for (int row = 0; row < MOD_DISPLAY_ORDER.length; row++)
            if (in(mx, my, 6, 130 + row * 12, 108, 12)) { open(0); selected = MOD_DISPLAY_ORDER[row]; return true; }
        if (tab == 0 && selected == 9) { clickKostka(mx, my); return true; }
        if (tab == 0 && selected == 12) { clickScan(mx, my); return true; }
        if (tab == 0 && selected < 0) {
            if (in(mx, my, X, 40, 70, 17)) { onlyOn = false; return true; }
            if (in(mx, my, X + 76, 40, 66, 17)) { onlyOn = true; return true; }
            var list = shown();
            int cols = gridColumns(), page = pageSize();
            int gap = 14;
                int cardW = (CW - (cols - 1) * gap) / cols;
            for (int n = scroll * page; n < list.size() && n < (scroll + 1) * page; n++) {
                int local = n - scroll * page;
                int i = list.get(n), x = X + (local % cols) * (cardW + gap), y = 66 + (local / cols) * 112;
                if (!in(mx, my, x, y, cardW, 98)) continue;
                if (button == 1 || in(mx, my, x + 10, y + 72, Math.min(90, cardW - 58), 17)) selected = i;
                else ProxyClient.toggle(i);
                return true;
            }
        } else if (tab == 0) {
            if (in(mx, my, X, 40, 70, 17)) { selected = -1; binding = false; return true; }
            if (in(mx, my, X + 12, 112, 150, 17)) { binding = true; bindWhat = 0; return true; }
            if (in(mx, my, X + 170, 112, 150, 17)) { ProxyClient.toggle(selected); return true; }
            if (in(mx, my, X + 328, 112, 160, 17)) { client.setScreen(new HudScreen()); return true; }
            if (selected == 5) {
                if (in(mx, my, X + 12, 172, 174, 17)) { ProxyClient.sound = (ProxyClient.sound + 1) % 3; ProxyClient.ring(); return true; }
                if (in(mx, my, X + 192, 172, 174, 17)) { ProxyClient.volume = ProxyClient.volume % 100 + 25; ProxyClient.ring(); return true; }
                if (in(mx, my, X + 12, 196, 174, 17)) { ProxyClient.speak = !ProxyClient.speak; return true; }
                if (in(mx, my, X + 192, 196, 174, 17)) { close(); ProxyClient.tpa("GraczTestowy"); return true; }
            }
            if (selected == 4) {
                for (int i = 0; i < 4; i++) if (in(mx, my, X + 12 + i * 56, 172, 52, 17)) { ProxyClient.show[i] = !ProxyClient.show[i]; ProxyClient.save(); return true; }
                if (in(mx, my, X + 236, 172, 130, 17)) { ProxyClient.hotbar = !ProxyClient.hotbar; ProxyClient.save(); return true; }
            }
            if (selected == 7) {
                if (in(mx, my, X + 12, 196, 174, 17)) { ProxyClient.chatInterval = ProxyClient.chatInterval >= 60 ? 5 : ProxyClient.chatInterval + 5; ProxyClient.save(); return true; }
            }
            if (selected == 10 && in(mx, my, X + 12, 172, CW - 24, 17)) { ProxyClient.soupThreshold = ProxyClient.soupThreshold >= 10 ? 2 : ProxyClient.soupThreshold + 1; ProxyClient.save(); return true; }
            if (selected == 12 && in(mx, my, X + 12, 172, CW - 24, 17)) { ProxyClient.scanAuto = !ProxyClient.scanAuto; ProxyClient.save(); return true; }
            if (selected == 15) {
                if (in(mx, my, X + 12, 150, 230, 42)) ProxyClient.auraNearest = !ProxyClient.auraNearest;
                else if (in(mx, my, X + 254, 150, 230, 42)) ProxyClient.auraRange = ProxyClient.auraRange >= 6 ? 2 : ProxyClient.auraRange + 1;
                else return true;
                ProxyClient.save(); return true;
            }
            if (selected == 14) {
                if (in(mx, my, X + 12, 144, 230, 42)) ProxyClient.espNick = !ProxyClient.espNick;
                else if (in(mx, my, X + 254, 144, 230, 42)) ProxyClient.espArmor = !ProxyClient.espArmor;
                else if (in(mx, my, X + 12, 194, 230, 42)) ProxyClient.espPing = !ProxyClient.espPing;
                else if (in(mx, my, X + 254, 194, 230, 42)) ProxyClient.espBox = !ProxyClient.espBox;
                else return true;
                ProxyClient.save(); return true;
            }
        } else if (tab == 1) {
            if (in(mx, my, X + 248, 45, 64, 17)) { addFriend(); return true; }
            int y = 72;
            for (String name : ProxyClient.FRIENDS.all()) {
                if (in(mx, my, X + CW - 20, y, 20, 18)) { ProxyClient.FRIENDS.remove(name); return true; }
                y += 21;
            }
        } else if (sub == 2) {
            for (int i = 0; i < 6; i++) {
                int y = 46 + i * 33;
                if (in(mx, my, X + CW - 100, y, 20, 17)) { adjust(i, -1); return true; }
                if (in(mx, my, X + CW - 28, y, 20, 17)) { adjust(i, 1); return true; }
            }
        } else if (sub == 3) {
            if (in(mx, my, X + CW - 70, 260, 70, 17)) {
                for (var f : fakes) f.setText("");
                return true;
            }
            return super.mouseClicked(mx, my, button);
        } else if (sub == 1) {
            if (in(mx, my, X, 272, CW, 18)) { ProxyClient.see = (ProxyClient.see + 1) % 6; return true; }
            for (int i = 0; i < 7; i++) {
                if (!in(mx, my, X, 40 + i * 33, CW, 30)) continue;
                if (i == 0) { binding = true; bindWhat = 1; }
                else if (i == 5) ProxyClient.autoStats = !ProxyClient.autoStats;
                else if (i == 6) { ProxyClient.safeMode = !ProxyClient.safeMode; if (ProxyClient.safeMode) client.setScreen(null); ProxyClient.save(); return true; }
                else if (i == 1) ProxyClient.closeSame = !ProxyClient.closeSame;
                else if (i == 2) ProxyClient.remember = !ProxyClient.remember;
                else if (i == 3) ProxyClient.clicks = !ProxyClient.clicks;
                else ProxyClient.footer = !ProxyClient.footer;
                return true;
            }
        } else {
            for (int i = 0; i < 6; i++)
                if (in(mx, my, X + 130 + i * 40, 46, 38, 17)) { ProxyClient.bg = THEME_BG[i]; return true; }
            for (int i = 0; i < 7; i++)
                if (in(mx, my, X + 188 + i * 20, 81, 14, 14)) { ProxyClient.accent = DOTS[i]; return true; }
            double dx = mx - (X + 350), dy = my - 88;
            if (dx * dx + dy * dy <= 144) { ProxyClient.accent = wheel(dx * 3, dy * 3); return true; }
            for (int i = 0; i < 4; i++)
                if (in(mx, my, X + 150 + i * 56, 112, 53, 17)) { ProxyClient.radius = i; return true; }
            for (int i = 0; i < 5; i++)
                if (in(mx, my, X + 130 + i * 48, 145, 46, 17)) { ProxyClient.font = i; return true; }
            for (int i = 0; i < 10; i++)
                if (in(mx, my, X + 210 + i * 16, 180, 16, 14)) { ProxyClient.dim = i + 1; return true; }
            if (in(mx, my, X + 260, 211, 108, 17)) { client.setScreen(new HudScreen()); return true; }
            if (in(mx, my, X + 260, 244, 108, 17)) {
                ProxyClient.scale = 1;
                ProxyClient.offX = ProxyClient.offY = 0;
                ProxyClient.accent = 0xFF8B6CF6;
                ProxyClient.bg = 0xFF0B0B0F;
                ProxyClient.font = 0;
                ProxyClient.radius = 2;
                ProxyClient.dim = 6;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private static String fmt(float v) {
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    private void adjust(int i, int dir) {
        var o = client.options;
        if (i == 0) o.getGamma().setValue(Math.max(0, Math.min(1, Math.min(1, o.getGamma().getValue()) + dir * 0.25)));
        else if (i == 1) {
            o.getAo().setValue(dir > 0);
            client.worldRenderer.reload();
        } else if (i < 5) ProxyClient.vm[i - 2] = Math.max(-1, Math.min(1, ProxyClient.vm[i - 2] + dir * 0.1f));
        else ProxyClient.vm[3] = Math.max(0.3f, Math.min(2, ProxyClient.vm[3] + dir * 0.1f));
        if (i < 2) o.write();
    }

    private void open(int i) {
        tab = i;
        binding = false;
        nameField.visible = i == 1;
        search.visible = i == 0;
        selected = -1;
        scanScroll = 0;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        double lx = localX(mx), ly = localY(my);
        if (tab == 0 && selected == 12 && in(lx, ly, X, 40, CW, H - 55)) {
            scanScroll = Math.max(0, scanScroll - (int)Math.signum(v));
            return true;
        }
        if (tab == 0 && selected < 0 && in(lx, ly, X, 40, CW, H - 55)) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int)Math.signum(v)));
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (scrollDragging) {
            int trackY = 66, trackH = H - 114, total = maxScroll() + 1;
            int thumbH = Math.max(24, trackH / total);
            double ly = localY(my);
            scroll = Math.max(0, Math.min(total - 1,
                    (int)Math.round((ly - trackY - thumbH / 2.0) * (total - 1) / Math.max(1, trackH - thumbH))));
            return true;
        }
        if (moving) {
            ProxyClient.offX += (float) dx;
            ProxyClient.offY += (float) dy;
            return true;
        }
        if (resizing) {
            float startRight = resizeStartLeft + W * resizeStartScale;
            float startBottom = resizeStartTop + H * resizeStartScale;
            double sx = Double.NaN, sy = Double.NaN;
            if ((resizeMode & 2) != 0) sx = (mx - resizeStartLeft) / W;
            if ((resizeMode & 1) != 0) sx = (startRight - mx) / W;
            if ((resizeMode & 8) != 0) sy = (my - resizeStartTop) / H;
            if ((resizeMode & 4) != 0) sy = (startBottom - my) / H;
            double candidate = Double.isNaN(sx) ? sy : Double.isNaN(sy) ? sx : (sx + sy) / 2.0;
            float scale = (float)Math.max(0.60, Math.min(1.60, candidate));
            float newLeft = (resizeMode & 1) != 0 ? startRight - W * scale : resizeStartLeft;
            float newTop = (resizeMode & 4) != 0 ? startBottom - H * scale : resizeStartTop;
            ProxyClient.scale = scale;
            ProxyClient.offX = newLeft - (width - W * scale) / 2;
            ProxyClient.offY = newTop - (height - H * scale) / 2;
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
        ProxyClient.lastTab = tab;
        ProxyClient.save();
    }

    private void addFriend() {
        if (ProxyClient.FRIENDS.add(nameField.getText())) nameField.setText("");
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!binding && ProxyClient.closeSame && !(getFocused() instanceof TextFieldWidget)
                && ProxyClient.guiKey.matchesKey(key, scan)) {
            close();
            return true;
        }
        if (binding) {
            KeyBinding bind = bindWhat == 1 ? ProxyClient.guiKey : ProxyClient.keys[selected];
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
