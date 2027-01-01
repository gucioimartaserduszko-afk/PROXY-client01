package dev.proxyclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public final class ProxyClient implements ClientModInitializer {
    public static final FriendStore FRIENDS = new FriendStore();
    public static final String[] MODS = {"Armor HUD", "FPS", "Koordynaty", "Cooldown ataku", "Procenty miecza", "TPA alarm", "AutoDripstone", "AutoChat", "Air Stuck", "Anti-Kostka", "AutoZupka", "Health", "PROXY Scan", "Fast Disable", "ESP", "Aura", "Freecam"};
    private static final String[] IDS = {"armor_hud", "fps", "coords", "cooldown", "sword", "tpa", "auto_dripstone", "auto_chat", "air_stuck", "anti_kostka_toggle", "auto_soup", "health", "proxy_scan", "fast_disable", "esp", "aura", "freecam"};
    public static final boolean[] on = new boolean[MODS.length];
    public static final KeyBinding[] keys = new KeyBinding[MODS.length];
    public static String chatMessage = "Hej, jestem tu nowy";
    public static int chatInterval = 5, soupThreshold = 5;
    public static boolean scanAuto = false;
    public static boolean espNick = true, espArmor = true, espPing = true, espBox = true, espRotate = false, auraNearest = true;
    public static int auraRange = 4;
    // Cel jest ustawiany wyłącznie przez aktywną Aurę i używany do rysowania jej Boxa.
    public static PlayerEntity auraTarget = null;
    private static OtherClientPlayerEntity freecamCamera = null;
    private static boolean freecamWasActive = false;
    private static boolean freecamOriginalNoGravity = false;
    private static long nextChatAt = 0;
    private static boolean wasAirborne = false;
    private static int pendingSoupRestore = -1;
    private static int toastMod = 0;
    // opcje procentow: nick, zbroja, miecz, procent
    public static final boolean[] show = {true, true, true, true};
    public static boolean hotbar = false;
    public static int radius = 2, dim = 6;

    // wariant czcionki dopasowany 1:1 do pikseli ekranu, dzieki temu nie ma "schodkow"
    public static net.minecraft.util.Identifier fontId(float mul) {
        if (font == 4) return net.minecraft.util.Identifier.of("minecraft", "default");
        int n = (int) Math.max(1, Math.min(8, Math.round(MinecraftClient.getInstance().getWindow().getScaleFactor() * mul)));
        return net.minecraft.util.Identifier.of("proxyclient",
                new String[]{"dmsans", "poppins", "roboto", "montserrat"}[font] + "_" + n);
    }
    public static int sound = 0, volume = 100;
    public static boolean speak = false;
    public static final String[] SOUNDS = {"Pikniecie", "Dzwon", "Dzwonek XP"};
    private static String alert = null;
    private static final java.util.regex.Pattern TPA = java.util.regex.Pattern.compile(
            "(?iu)(prosi|chce|wys\u0142a\u0142).*teleport|/tpaccept");
    // pozycje HUD jako ulamek ekranu: zbroja, fps, xyz, cooldown, panel celu, komunikat
    public static final String[] HUD = {"Zbroja", "FPS", "Koordynaty", "Cooldown", "Panel miecza", "Komunikat"};
    public static final int[][] SIZE = {{40, 92}, {60, 11}, {120, 11}, {90, 11}, {140, 54}, {160, 34}};
    private static final float[][] DEF = {{0.01f, 0.02f}, {0.12f, 0.02f}, {0.12f, 0.06f}, {0.12f, 0.1f}, {0.52f, 0.45f}, {0.74f, 0.8f}};
    public static final float[][] pos = new float[6][2];
    static { resetHud(); }

    public static void resetHud() {
        for (int i = 0; i < 6; i++) { pos[i][0] = DEF[i][0]; pos[i][1] = DEF[i][1]; }
    }

    public static int hx(int i, int sw) { return Math.max(0, Math.min(sw - SIZE[i][0], Math.round(pos[i][0] * sw))); }
    public static int hy(int i, int sh) { return Math.max(0, Math.min(sh - SIZE[i][1], Math.round(pos[i][1] * sh))); }
    public static int accent = 0xFF76E637;
        public static int bg = 0xFF0B0B0F, font = 0, corner = 0;
    public static float scale = 1f, offX = 0, offY = 0;
    private static final java.nio.file.Path FILE = net.fabricmc.loader.api.FabricLoader.getInstance()
            .getConfigDir().resolve("ggproxy.properties");

    public static KeyBinding guiKey;
    public static KeyBinding safeModeKey;
    public static boolean safeMode = false;
    public static boolean autoStats = true;
    public static int see = 0;
    public static final float[] vm = {0, 0, 0, 1};
    public static final String[] LABELS = {"Gracz:", "Klan:", "Serca:", "Czas gry:", "Stan konta:", "Zab\u00f3jstwa:", "\u015amierci:"};
    public static final String[] fake = {"", "", "", "", "", "", ""};

    // podmienia tylko wartosc: ikonka, kolory i czcionka serwera zostaja bez zmian
    public static net.minecraft.text.Text fakeLine(net.minecraft.text.Text text) {
        String s = text.getString();
        for (int i = 0; i < fake.length; i++) {
            int at = s.indexOf(LABELS[i]);
            if (at < 0 || fake[i].isEmpty()) continue;
            int from = at + LABELS[i].length();
            while (from < s.length() && (s.charAt(from) == ' ' || s.charAt(from) == '\u00a7'))
                from += s.charAt(from) == ' ' ? 1 : 2;
            if (from >= s.length()) return text;
            final int start = from;
            final String value = fake[i];
            var out = net.minecraft.text.Text.empty();
            int[] pos = {0};
            text.visit((style, part) -> {
                int begin = pos[0];
                pos[0] += part.length();
                if (pos[0] <= start) out.append(net.minecraft.text.Text.literal(part).setStyle(style));
                else if (begin <= start)
                    out.append(net.minecraft.text.Text.literal(part.substring(0, start - begin) + value).setStyle(style));
                return java.util.Optional.<Object>empty();
            }, net.minecraft.text.Style.EMPTY);
            return out;
        }
        return text;
    }
    private static final java.util.Set<String> ASKED = new java.util.HashSet<>();
    private static long lastAsk;
    public static boolean closeSame = true, remember = true, clicks = true, footer = true;
    public static int lastTab = 0;
    private static String pending = null, tpaNick = "";
    private static long pendingUntil, combatUntil, tpaUntil;

    public static void tpa(String nick) {
        tpaNick = nick;
        tpaUntil = System.currentTimeMillis() + 2000;
        ring();
    }

    private static void drawTpa(DrawContext ctx, MinecraftClient mc) {
        int w = 240, h = 46, x = (mc.getWindow().getScaledWidth() - w) / 2, y = (mc.getWindow().getScaledHeight() - h) / 2 - 30;
        ProxyScreen.round(ctx, x, y, w, h, 0xF0121826);
        ctx.fill(x, y + 8, x + 2, y + h - 8, 0xFFFF9F43);
        String title = "PROŚBA O TELEPORTACJĘ", text = tpaNick + " chce się do Ciebie teleportować";
        smooth(ctx, mc, title, x + (w - widthOf(mc, title)) / 2, y + 10, 0xFFFF9F43);
        smooth(ctx, mc, text, x + (w - widthOf(mc, text)) / 2, y + 27, 0xFFFFFFFF);
    }
    private static long toastUntil = 0;

    @Override
    public void onInitializeClient() {
        load();
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.proxyclient.open_gui",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, "category.proxyclient"));
        safeModeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.proxyclient.safe_mode",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.proxyclient"));
        int[] defaultBinds = {GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN,
                GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN,
                GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_UNKNOWN,
                GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_UNKNOWN, GLFW.GLFW_KEY_F6};
        for (int i = 0; i < MODS.length; i++)
            keys[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.proxyclient." + IDS[i],
                    InputUtil.Type.KEYSYM, defaultBinds[i], "category.proxyclient"));

        akSave = bind("ak_save", GLFW.GLFW_KEY_I);
        akLoad = bind("ak_load", GLFW.GLFW_KEY_O);
        akOpen = bind("ak_open", GLFW.GLFW_KEY_J);

        // przy trzymaniu LPM na klapie od spodu nie niszcz jej, tylko stawiaj dripstone
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, world, hand, pos, dir) -> {
            if (!world.isClient || !on[6] || !world.getBlockState(pos).isIn(BlockTags.TRAPDOORS)) return ActionResult.PASS;
            return dripSlot(player) >= 0 ? ActionResult.FAIL : ActionResult.PASS;
        });

        // ESP: kwadratowa ramka 3D i czytelny Name Tag nad graczem.
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null || context.consumers() == null
                    || safeMode || ((!on[14] || !espNick) && (!on[15] || !espBox))) return;
            var camera = context.camera();
            var cam = camera.getPos();
            for (PlayerEntity target : mc.world.getPlayers()) {
                if (target == mc.player || !target.isAlive() || target.isInvisible()) continue;
                if (mc.player.squaredDistanceTo(target) > 64.0 * 64.0) continue;
                // Box należy do Aury: nigdy nie obrysowuje wszystkich graczy.
                if (on[15] && espBox && auraTarget == target) {
                    var box = target.getBoundingBox().expand(0.035).offset(-cam.x, -cam.y, -cam.z);
                    net.minecraft.client.render.VertexRendering.drawFilledBox(context.matrixStack(),
                            context.consumers().getBuffer(net.minecraft.client.render.RenderLayer.getDebugFilledBox()),
                            box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ,
                            0.58f, 0.20f, 0.92f, 0.28f);
                    net.minecraft.client.render.VertexRendering.drawBox(context.matrixStack(),
                            context.consumers().getBuffer(net.minecraft.client.render.RenderLayer.getLines()),
                            box, 0.72f, 0.22f, 1.0f, 0.95f);
                }
                // NameTags pozostają niezależne od Aury i obejmują wszystkich graczy.
                if (on[14] && espNick) {
                    String label = target.getName().getString();
                    if (espPing && mc.getNetworkHandler() != null) {
                        var entry = mc.getNetworkHandler().getPlayerListEntry(target.getUuid());
                        if (entry != null) label += "  " + entry.getLatency() + "ms";
                    }
                    label += "  " + String.format(java.util.Locale.ROOT, "%.1f❤", target.getHealth() / 2.0f);
                    var matrices = context.matrixStack();
                    matrices.push();
                    matrices.translate(target.getX() - cam.x,
                            target.getY() + target.getHeight() + 0.48 - cam.y,
                            target.getZ() - cam.z);
                    matrices.multiply(camera.getRotation());
                    matrices.scale(-0.030f, -0.030f, 0.030f);
                    var text = net.minecraft.text.Text.literal(label);
                    int width = mc.textRenderer.getWidth(text);
                    // Tekst i ciemne tlo sa rysowane przez TextRenderer w tej samej
                    // warstwie see-through, dzieki czemu tag nie znika za modelem gracza.
                    if (espArmor) {
                        StringBuilder armor = new StringBuilder();
                        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                            ItemStack stack = target.getEquippedStack(slot);
                            String value = stack.isEmpty() ? "--" : (stack.isDamageable()
                                    ? Integer.toString((stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage()) + "%"
                                    : "100%");
                            if (armor.length() > 0) armor.append("  ");
                            armor.append(value);
                        }
                        var armorText = net.minecraft.text.Text.literal(armor.toString());
                        int armorWidth = mc.textRenderer.getWidth(armorText);
                        mc.textRenderer.draw(armorText, -armorWidth / 2f, -10, 0xFFBDE7FF, true,
                                matrices.peek().getPositionMatrix(), context.consumers(),
                                net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH,
                                0xD9101018, 0xF000F0);
                    }
                    mc.textRenderer.draw(text, -width / 2f, 0, 0xFFFFFFFF, true,
                            matrices.peek().getPositionMatrix(), context.consumers(),
                            net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH,
                            0xD9101018, 0xF000F0);
                    matrices.pop();
                }
            }
        });

        // AutoDripstone: cala klapa pod celownikiem na zielono
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            var mc = MinecraftClient.getInstance();
            if (!on[6] || safeMode || mc.world == null || context.consumers() == null
                    || !(mc.crosshairTarget instanceof BlockHitResult hit)) return;
            var pos = hit.getBlockPos();
            var state = mc.world.getBlockState(pos);
            if (!state.isIn(BlockTags.TRAPDOORS)) return;
            var shape = state.getOutlineShape(mc.world, pos);
            if (shape.isEmpty()) return;
            var box = shape.getBoundingBox().offset(pos).expand(0.003);
            var cam = context.camera().getPos();
            box = box.offset(-cam.x, -cam.y, -cam.z);
            net.minecraft.client.render.VertexRendering.drawFilledBox(context.matrixStack(),
                    context.consumers().getBuffer(net.minecraft.client.render.RenderLayer.getDebugFilledBox()),
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, 0f, 1f, 0f, 0.45f);
        });

        // PPM na klapie: klikanie przejmuje AutoDripstone
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.isClient || !on[6] || dripClick || dripSlot(player) < 0
                    || !world.getBlockState(hit.getBlockPos()).isIn(BlockTags.TRAPDOORS)) return ActionResult.PASS;
            return ActionResult.FAIL;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (akOpen.wasPressed())
                if (!safeMode && client.currentScreen == null) client.setScreen(new ProxyScreen(9));
            while (akSave.wasPressed()) if (on[9] && Screen.hasControlDown()) saveLayout(client);
            while (akLoad.wasPressed()) if (on[9] && Screen.hasControlDown()) restoreLayout(client);
            tickLayout(client);
            tickDrip(client);
            tickScan(client);
            readStats(client);
            // automatycznie: raz na gracza, nie czesciej niz co 5 s, nigdy w walce
            long now = System.currentTimeMillis();
            if (((autoStats && on[4]) || (on[12] && scanAuto)) && client.player != null && client.currentScreen == null
                    && client.targetedEntity instanceof PlayerEntity t && now > combatUntil && now - lastAsk > 5000) {
                String who = t.getName().getString();
                if (who.matches("[A-Za-z0-9_]{3,16}") && ASKED.add(who)) {
                    pending = who;
                    lastAsk = now;
                    pendingUntil = now + 3000;
                    client.player.networkHandler.sendChatCommand("stats " + who);
                }
            }
            // gdyby nie udalo sie odczytac liczb, okno i tak sie zamknie
            if (pending != null && client.currentScreen != null && now - lastAsk > 1000 && now < pendingUntil
                    && client.currentScreen.getTitle().getString().startsWith("Statystyki ")) {
                pending = null;
                client.player.closeHandledScreen();
            }
            while (safeModeKey.wasPressed()) {
                safeMode = !safeMode;
                if (safeMode && client.currentScreen instanceof ProxyScreen) client.setScreen(null);
                save();
            }
            while (guiKey.wasPressed()) {
                if (!safeMode && client.currentScreen == null) client.setScreen(new ProxyScreen());
            }
            for (int i = 0; i < keys.length; i++)
                while (keys[i].wasPressed()) toggle(i);
            tickFreecam(client);
            if (client.player != null && client.world != null) {
                // Aura: wybiera najbliższego widocznego gracza (lub gracza pod celownikiem),
                // obraca widok i atakuje zgodnie z cooldownem Minecrafta.
                if (on[15] && !safeMode && client.currentScreen == null) tickAura(client);
                else auraTarget = null;
                // Air Stuck: bind K przełącza zatrzymywanie postaci w powietrzu.
                if (on[8] && !client.player.isOnGround()) client.player.setVelocity(0, 0, 0);
                if (pendingSoupRestore >= 0) { client.player.getInventory().selectedSlot = pendingSoupRestore; pendingSoupRestore = -1; }
                // AutoChat ma bezpieczny, konfigurowalny odstęp; nie próbuje omijać filtrów antyspamowych.
                if (on[7] && now >= nextChatAt && !chatMessage.isBlank()) {
                    client.player.networkHandler.sendChatMessage(chatMessage);
                    nextChatAt = now + Math.max(5, chatInterval) * 1000L;
                }
                // AutoZupka: wyszukuje zupę na hotbarze i używa jej poniżej progu zdrowia.
                if (on[10] && client.player.getHealth() + client.player.getAbsorptionAmount() <= soupThreshold * 2f
                        && client.player.getItemUseTime() == 0) {
                    int slot = -1;
                    for (int i = 0; i < 9; i++) {
                        ItemStack stack = client.player.getInventory().getStack(i);
                        if (stack.isOf(Items.MUSHROOM_STEW) || stack.isOf(Items.RABBIT_STEW) || stack.isOf(Items.BEETROOT_SOUP)) { slot = i; break; }
                    }
                    if (slot >= 0) {
                        int old = client.player.getInventory().selectedSlot;
                        client.player.getInventory().selectedSlot = slot;
                        client.interactionManager.interactItem(client.player, net.minecraft.util.Hand.MAIN_HAND);
                        pendingSoupRestore = old;
                    }
                }
            }
        });

        // Blokuje tylko Twoje wlasne uderzenia w znajomych
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient && entity instanceof PlayerEntity other
                        && FRIENDS.contains(other.getName().getString())
                        ? ActionResult.FAIL : ActionResult.PASS);

        // tylko informuje o prosbie; w trakcie walki (antylogout) nic nie pokazuje
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String s = message.getString();
            String low = s.toLowerCase(java.util.Locale.ROOT);
            if (low.contains("antylogout") || low.contains("podczas walki")) {
                combatUntil = System.currentTimeMillis() + (overlay ? 2000 : 20000);
                return;
            }
            var net = MinecraftClient.getInstance().getNetworkHandler();
            if (!on[5] || overlay || net == null || System.currentTimeMillis() < combatUntil || !TPA.matcher(s).find()) return;
            String nick = "Ktoś";
            for (var e : net.getPlayerList())
                if (s.contains(e.getProfile().getName())) nick = e.getProfile().getName();
            tpa(nick);
        });

        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                if (on[0]) drawArmor(ctx, mc);
                if (on[1]) line(ctx, mc, 1, "FPS " + mc.getCurrentFps());
                if (on[2]) line(ctx, mc, 2, "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                        + " " + mc.player.getBlockZ());
                if (on[3]) line(ctx, mc, 3, "Cooldown " + (int) (mc.player.getAttackCooldownProgress(0) * 100) + "%");
                if (on[4] && mc.targetedEntity instanceof PlayerEntity target) drawTarget(ctx, mc, target);
                if (on[11] && mc.targetedEntity instanceof PlayerEntity target) {
                    String hp = String.format(java.util.Locale.ROOT, "%.1f ❤", target.getHealth() / 2f);
                    int x = (mc.getWindow().getScaledWidth() - widthOf(mc, hp)) / 2;
                    smooth(ctx, mc, hp, x, mc.getWindow().getScaledHeight() / 2 - 42, 0xFFFF7777);
                }
            }
            if (System.currentTimeMillis() < tpaUntil && System.currentTimeMillis() > combatUntil) drawTpa(ctx, mc);
            if (System.currentTimeMillis() < toastUntil) drawToast(ctx, mc);
        });
    }

    // Freecam jest wyłącznie lokalną kamerą: nie przesuwa ani nie teleportuje
    // prawdziwego gracza po stronie serwera. F6 jest domyślnym bindem modułu.
    private static void tickFreecam(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.options == null) {
            freecamCamera = null;
            freecamWasActive = false;
            return;
        }
        if (!on[16] || safeMode) {
            if (freecamWasActive) {
                mc.setCameraEntity(mc.player);
                mc.player.setNoGravity(freecamOriginalNoGravity);
                mc.player.setVelocity(0.0, 0.0, 0.0);
            }
            freecamCamera = null;
            freecamWasActive = false;
            return;
        }
        if (freecamCamera == null || freecamCamera.getWorld() != mc.world) {
            freecamCamera = new OtherClientPlayerEntity(mc.world, mc.player.getGameProfile());
            freecamCamera.copyPositionAndRotation(mc.player);
            freecamCamera.setVelocity(0.0, 0.0, 0.0);
            freecamOriginalNoGravity = mc.player.hasNoGravity();
            mc.player.setNoGravity(true);
            mc.player.setVelocity(0.0, 0.0, 0.0);
            freecamWasActive = true;
            mc.setCameraEntity(freecamCamera);
        }
        double forward = (mc.options.forwardKey.isPressed() ? 1.0 : 0.0)
                - (mc.options.backKey.isPressed() ? 1.0 : 0.0);
        double sideways = (mc.options.leftKey.isPressed() ? 1.0 : 0.0)
                - (mc.options.rightKey.isPressed() ? 1.0 : 0.0);
        double vertical = (mc.options.jumpKey.isPressed() ? 1.0 : 0.0)
                - (mc.options.sneakKey.isPressed() ? 1.0 : 0.0);
        double speed = mc.options.sprintKey.isPressed() ? 0.85 : 0.35;
        double length = Math.sqrt(forward * forward + sideways * sideways + vertical * vertical);
        if (length > 1.0) {
            forward /= length;
            sideways /= length;
            vertical /= length;
        }
        // The detached camera must follow mouse look; otherwise the view can lag
        // behind the player's rotation and appear to shake while turning.
        freecamCamera.setYaw(mc.player.getYaw());
        freecamCamera.setPitch(mc.player.getPitch());
        double yaw = Math.toRadians(freecamCamera.getYaw());
        double dx = (-Math.sin(yaw) * forward + Math.cos(yaw) * sideways) * speed;
        double dz = ( Math.cos(yaw) * forward + Math.sin(yaw) * sideways) * speed;
        freecamCamera.setPosition(freecamCamera.getX() + dx,
                freecamCamera.getY() + vertical * speed, freecamCamera.getZ() + dz);
        freecamCamera.setVelocity(0.0, 0.0, 0.0);
        // Blokujemy wyłącznie wejście ruchu gracza; nie nadpisujemy co tick
        // jego pozycji ani interpolacji, co ogranicza drgania kamery.
        if (mc.player.input != null) {
            mc.player.input.movementForward = 0.0f;
            mc.player.input.movementSideways = 0.0f;
        }
        // Keep the real player stationary while the detached camera moves.
        mc.player.setVelocity(0.0, 0.0, 0.0);
        if (mc.getCameraEntity() != freecamCamera) mc.setCameraEntity(freecamCamera);
    }

    private static void tickAura(MinecraftClient mc) {
        auraTarget = null;
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        PlayerEntity self = mc.player;
        PlayerEntity target = null;
        if (!auraNearest && mc.targetedEntity instanceof PlayerEntity aimed) {
            target = aimed;
        } else {
            double best = (double) auraRange * auraRange;
            for (PlayerEntity candidate : mc.world.getPlayers()) {
                if (candidate == self || !candidate.isAlive() || candidate.isSpectator()
                        || FRIENDS.contains(candidate.getName().getString()) || self.isTeammate(candidate)
                        || !self.canSee(candidate)) continue;
                double d = self.squaredDistanceTo(candidate);
                if (d <= best) { best = d; target = candidate; }
            }
        }
        double effectiveRange = auraRange;
        if (target == null || target == self || !target.isAlive() || target.isSpectator()
                || FRIENDS.contains(target.getName().getString()) || self.isTeammate(target)
                || !self.canSee(target) || self.squaredDistanceTo(target) > effectiveRange * effectiveRange) {
            auraTarget = null;
            return;
        }
        auraTarget = target;
        var delta = target.getEyePos().subtract(self.getEyePos());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        self.setYaw(yaw);
        self.setPitch(pitch);
        if (self.getAttackCooldownProgress(0.0f) >= 0.9f) {
            mc.interactionManager.attackEntity(self, target);
            self.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        }
    }

    private static KeyBinding bind(String id, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.proxyclient." + id,
                InputUtil.Type.KEYSYM, code, "category.proxyclient"));
    }

    // ---------- AutoDripstone ----------
    private static int dripRestore = -1;
    private static boolean forcedSneak = false;

    private static int dripSlot(PlayerEntity player) {
        for (int i = 0; i < 9; i++)
            if (player.getInventory().getStack(i).isOf(Items.POINTED_DRIPSTONE)) return i;
        return -1;
    }

    private static void sneak(MinecraftClient mc, boolean down) {
        if (down) {
            if (mc.options.sneakKey.isPressed()) return;
            forcedSneak = true;
            mc.options.sneakKey.setPressed(true);
        } else if (forcedSneak) {
            forcedSneak = false;
            // w trybie "przelaczaj skradanie" drugie wcisniecie je wylacza
            mc.options.sneakKey.setPressed(mc.options.getSneakToggled().getValue());
        }
    }

    private static net.minecraft.util.math.BlockPos dripPos = null;
    private static int dripWait = 0, dripSneak = 0;
    private static boolean dripClick = false;

    private static void stopDrip(MinecraftClient mc) {
        sneak(mc, false);
        if (dripRestore >= 0 && mc.player != null) mc.player.getInventory().selectedSlot = dripRestore;
        dripRestore = -1;
        dripPos = null;
        dripWait = 0;
        dripSneak = 0;
    }

    private static void dripUse(MinecraftClient mc, net.minecraft.util.math.Direction side) {
        double y = dripPos.getY() + (side == net.minecraft.util.math.Direction.DOWN ? 0 : 0.5);
        var hit = new BlockHitResult(new net.minecraft.util.math.Vec3d(dripPos.getX() + 0.5, y, dripPos.getZ() + 0.5),
                side, dripPos, false);
        dripClick = true;
        var result = mc.interactionManager.interactBlock(mc.player, net.minecraft.util.Hand.MAIN_HAND, hit);
        dripClick = false;
        if (result.isAccepted()) mc.player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
    }

    // trzymanie PPM (albo LPM) na klapie: postaw dripstone, otworz, zamknij, powtorz
    private static void tickDrip(MinecraftClient mc) {
        var player = mc.player;
        if (!on[6] || player == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null
                || !(mc.options.useKey.isPressed() || mc.options.attackKey.isPressed())) {
            stopDrip(mc);
            return;
        }
        int slot = dripSlot(player);
        if (slot < 0) { stopDrip(mc); return; }
        if (dripPos == null) {
            if (!(mc.crosshairTarget instanceof BlockHitResult hit)
                    || !mc.world.getBlockState(hit.getBlockPos()).isIn(BlockTags.TRAPDOORS)) return;
            dripPos = hit.getBlockPos().toImmutable();
            dripRestore = player.getInventory().selectedSlot;
        }
        if (dripWait > 0) { dripWait--; return; }
        var state = mc.world.getBlockState(dripPos);
        if (!state.isIn(BlockTags.TRAPDOORS)
                || player.getEyePos().squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(dripPos)) > 25) {
            stopDrip(mc);
            return;
        }
        var below = mc.world.getBlockState(dripPos.down());
        boolean open = state.get(net.minecraft.block.TrapdoorBlock.OPEN);
        if (!open && below.isReplaceable()) {
            if (state.get(net.minecraft.block.TrapdoorBlock.HALF) == net.minecraft.block.enums.BlockHalf.TOP) {
                player.sendMessage(net.minecraft.text.Text.literal("AutoDrip: klapa jest w gornej polowie bloku"), true);
                return;
            }
            player.getInventory().selectedSlot = slot;
            sneak(mc, true);
            if (++dripSneak < 3) return;
            dripUse(mc, net.minecraft.util.math.Direction.DOWN);
            sneak(mc, false);
            dripSneak = 0;
            dripWait = 4;
            return;
        }
        // otwieranie i zamykanie bez kucania
        sneak(mc, false);
        if (player.isSneaking()) return;
        if (!open && !below.isOf(net.minecraft.block.Blocks.POINTED_DRIPSTONE)) {
            player.sendMessage(net.minecraft.text.Text.literal("AutoDrip: brak miejsca pod klapa"), true);
            return;
        }
        dripUse(mc, net.minecraft.util.math.Direction.UP);
        dripWait = 6;
    }

    // ---------- Anty-Kostka ----------
    public static String[] layout = null;
    public static String layoutInfo = "";
    public static KeyBinding akSave, akLoad, akOpen;
    private static final java.util.ArrayDeque<int[]> CLICKS = new java.util.ArrayDeque<>();

    private static String itemKey(ItemStack s) {
        if (s.isEmpty()) return "";
        return net.minecraft.registry.Registries.ITEM.getId(s.getItem()) + "|" + s.getName().getString();
    }

    private static boolean canMove(MinecraftClient mc) {
        return mc.player != null && mc.player.currentScreenHandler == mc.player.playerScreenHandler
                && mc.player.playerScreenHandler.getCursorStack().isEmpty();
    }

    public static void saveLayout(MinecraftClient mc) {
        if (!canMove(mc)) { layoutInfo = "Zamknij kontener i opróżnij kursor."; return; }
        layout = new String[36];
        for (int i = 0; i < 36; i++) layout[i] = itemKey(mc.player.getInventory().getStack(i));
        layoutInfo = "Układ zapisany.";
        save();
    }

    public static void deleteLayout() {
        layout = null;
        CLICKS.clear();
        layoutInfo = "Zapis usunięty.";
        save();
    }

    public static void restoreLayout(MinecraftClient mc) {
        if (layout == null) { layoutInfo = "Brak zapisu."; return; }
        if (!canMove(mc) || !CLICKS.isEmpty()) { layoutInfo = "Zamknij kontener i opróżnij kursor."; return; }
        String[] now = new String[36];
        for (int i = 0; i < 36; i++) now[i] = itemKey(mc.player.getInventory().getStack(i));
        for (int i = 0; i < 36; i++) {
            if (layout[i].isEmpty() || layout[i].equals(now[i])) continue;
            int from = -1;
            for (int j = 0; j < 36; j++)
                if (j != i && now[j].equals(layout[i]) && !now[j].equals(layout[j])) { from = j; break; }
            if (from < 0) continue;
            // SWAP dziala tylko z hotbarem, wiec dwa sloty plecaka ida przez slot 1
            if (i < 9) CLICKS.add(new int[]{from, i});
            else if (from < 9) CLICKS.add(new int[]{i, from});
            else {
                CLICKS.add(new int[]{from, 0});
                CLICKS.add(new int[]{i, 0});
                CLICKS.add(new int[]{from, 0});
            }
            String t = now[i]; now[i] = now[from]; now[from] = t;
        }
        layoutInfo = "Układ przywrócony.";
    }

    // jeden klik na tick
    private static void tickLayout(MinecraftClient mc) {
        if (CLICKS.isEmpty()) return;
        if (!canMove(mc) || mc.interactionManager == null) { CLICKS.clear(); return; }
        int[] c = CLICKS.poll();
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, c[0] < 9 ? 36 + c[0] : c[0], c[1],
                net.minecraft.screen.slot.SlotActionType.SWAP, mc.player);
    }

    // ---------- Skan ----------
    public record Seen(String name, String time, float health, ItemStack[] armor, ItemStack hand, int score) {}
    public static final java.util.Map<String, Seen> SEEN = new java.util.LinkedHashMap<>();
    public static final java.util.LinkedHashSet<String> BLACKLIST = new java.util.LinkedHashSet<>();
    public static boolean scanNetherite = true, weakestFirst = true;

    private static boolean netherite(ItemStack s) {
        return !s.isEmpty() && net.minecraft.registry.Registries.ITEM.getId(s.getItem()).getPath().startsWith("netherite_");
    }

    private static void tickScan(MinecraftClient mc) {
        if (!on[12] || mc.world == null || mc.player == null || mc.player.age % 10 != 0) return;
        String time = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
        for (PlayerEntity other : mc.world.getPlayers()) {
            String name = other.getName().getString();
            if (other == mc.player || !name.matches("[A-Za-z0-9_]{3,16}")) continue;
            ItemStack[] armor = new ItemStack[4];
            EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
            int pieces = 0, score = 0;
            for (int i = 0; i < 4; i++) {
                armor[i] = other.getEquippedStack(slots[i]).copy();
                if (netherite(armor[i])) { pieces++; score += 100; }
                else if (!armor[i].isEmpty()) score += 40;
            }
            ItemStack hand = other.getMainHandStack().copy();
            String path = hand.isEmpty() ? "" : net.minecraft.registry.Registries.ITEM.getId(hand.getItem()).getPath();
            boolean weapon = path.equals("netherite_sword") || path.equals("netherite_pickaxe");
            if (scanNetherite && pieces == 0 && !weapon) continue;
            SEEN.put(name, new Seen(name, time, other.getHealth(), armor, hand, score + (int) other.getHealth()));
        }
    }

    private static void load() {
        var p = new java.util.Properties();
        try (var in = java.nio.file.Files.newInputStream(FILE)) {
            p.load(in);
            accent = Integer.parseInt(p.getProperty("accent", "" + accent));
            bg = Integer.parseInt(p.getProperty("bg", "" + bg));
            // jednorazowo przelacz na nowa domyslna czcionke
            font = p.containsKey("ui2") ? Integer.parseInt(p.getProperty("font", "0")) : 0;
            String lay = p.getProperty("layout", "");
            if (!lay.isEmpty()) {
                String[] parts = lay.split("\u0001", -1);
                if (parts.length == 36) layout = parts;
            }
            for (String n : p.getProperty("scanBlacklist", "").split(",")) if (!n.isEmpty()) BLACKLIST.add(n);
            scanNetherite = Boolean.parseBoolean(p.getProperty("scanNetherite", "true"));
            corner = Integer.parseInt(p.getProperty("corner", "0"));
            scale = Float.parseFloat(p.getProperty("scale", "1"));
            offX = Float.parseFloat(p.getProperty("offX", "0"));
            offY = Float.parseFloat(p.getProperty("offY", "0"));
            for (int i = 0; i < MODS.length; i++) on[i] = Boolean.parseBoolean(p.getProperty(IDS[i]));
            radius = Integer.parseInt(p.getProperty("corners", "2"));
            hotbar = Boolean.parseBoolean(p.getProperty("hotbar"));
            for (int i = 0; i < 4; i++) show[i] = Boolean.parseBoolean(p.getProperty("show" + i, "true"));
            for (int i = 0; i < 6; i++) {
                pos[i][0] = Float.parseFloat(p.getProperty("hx" + i, "" + pos[i][0]));
                pos[i][1] = Float.parseFloat(p.getProperty("hy" + i, "" + pos[i][1]));
            }
            sound = Integer.parseInt(p.getProperty("sound", "0"));
            volume = Integer.parseInt(p.getProperty("volume", "100"));
            speak = Boolean.parseBoolean(p.getProperty("speak"));
            dim = Integer.parseInt(p.getProperty("dim", "6"));
            closeSame = Boolean.parseBoolean(p.getProperty("closeSame", "true"));
            remember = Boolean.parseBoolean(p.getProperty("remember", "true"));
            clicks = Boolean.parseBoolean(p.getProperty("clicks", "true"));
            footer = Boolean.parseBoolean(p.getProperty("footer", "true"));
            autoStats = Boolean.parseBoolean(p.getProperty("autoStats", "true"));
            safeMode = Boolean.parseBoolean(p.getProperty("safeMode", "false"));
            chatMessage = p.getProperty("chatMessage", chatMessage);
            chatInterval = Math.max(5, Integer.parseInt(p.getProperty("chatInterval", "5")));
            soupThreshold = Math.max(1, Math.min(20, Integer.parseInt(p.getProperty("soupThreshold", "5"))));
            scanAuto = Boolean.parseBoolean(p.getProperty("scanAuto", "false"));
            espNick = Boolean.parseBoolean(p.getProperty("espNick", "true"));
            espArmor = Boolean.parseBoolean(p.getProperty("espArmor", "true"));
            espPing = Boolean.parseBoolean(p.getProperty("espPing", "true"));
            espBox = Boolean.parseBoolean(p.getProperty("espBox", "true"));
            espRotate = Boolean.parseBoolean(p.getProperty("espRotate", "false"));
            auraNearest = Boolean.parseBoolean(p.getProperty("auraNearest", "true"));
            auraRange = Math.max(2, Math.min(6, Integer.parseInt(p.getProperty("auraRange", "4"))));
            see = Integer.parseInt(p.getProperty("see", "0"));
            for (int i = 0; i < 4; i++) vm[i] = Float.parseFloat(p.getProperty("vm" + i, "" + vm[i]));
            for (int i = 0; i < 7; i++) fake[i] = p.getProperty("fake" + i, "");
            for (String n : p.getProperty("friends", "").split(",")) if (!n.isEmpty()) FRIENDS.add(n);
        } catch (java.io.IOException | NumberFormatException ignored) {
        }
    }

    public static void save() {
        var p = new java.util.Properties();
        p.setProperty("accent", "" + accent);
        p.setProperty("bg", "" + bg);
        p.setProperty("font", "" + font);
        p.setProperty("ui2", "true");
        p.setProperty("layout", layout == null ? "" : String.join("\u0001", layout));
        p.setProperty("scanBlacklist", String.join(",", BLACKLIST));
        p.setProperty("scanNetherite", "" + scanNetherite);
        p.setProperty("corner", "" + corner);
        p.setProperty("scale", "" + scale);
        p.setProperty("offX", "" + offX);
        p.setProperty("offY", "" + offY);
        for (int i = 0; i < MODS.length; i++) p.setProperty(IDS[i], "" + on[i]);
        p.setProperty("corners", "" + radius);
        p.setProperty("hotbar", "" + hotbar);
        for (int i = 0; i < 4; i++) p.setProperty("show" + i, "" + show[i]);
        for (int i = 0; i < 6; i++) {
            p.setProperty("hx" + i, "" + pos[i][0]);
            p.setProperty("hy" + i, "" + pos[i][1]);
        }
        p.setProperty("sound", "" + sound);
        p.setProperty("volume", "" + volume);
        p.setProperty("speak", "" + speak);
        p.setProperty("dim", "" + dim);
        p.setProperty("closeSame", "" + closeSame);
        p.setProperty("remember", "" + remember);
        p.setProperty("clicks", "" + clicks);
        p.setProperty("footer", "" + footer);
        p.setProperty("autoStats", "" + autoStats);
        p.setProperty("safeMode", "" + safeMode);
        p.setProperty("chatMessage", chatMessage);
        p.setProperty("chatInterval", "" + chatInterval);
        p.setProperty("soupThreshold", "" + soupThreshold);
        p.setProperty("scanAuto", "" + scanAuto);
        p.setProperty("espNick", "" + espNick);
        p.setProperty("espArmor", "" + espArmor);
        p.setProperty("espPing", "" + espPing);
        p.setProperty("espBox", "" + espBox);
        p.setProperty("espRotate", "" + espRotate);
        p.setProperty("auraNearest", "" + auraNearest);
        p.setProperty("auraRange", "" + auraRange);
        p.setProperty("see", "" + see);
        for (int i = 0; i < 4; i++) p.setProperty("vm" + i, "" + vm[i]);
        for (int i = 0; i < 7; i++) p.setProperty("fake" + i, fake[i]);
        p.setProperty("friends", String.join(",", FRIENDS.all()));
        try (var out = java.nio.file.Files.newOutputStream(FILE)) {
            p.store(out, "GG Proxy");
        } catch (java.io.IOException ignored) {
        }
    }

    private static void line(DrawContext ctx, MinecraftClient mc, int i, String s) {
        smooth(ctx, mc, s, hx(i, mc.getWindow().getScaledWidth()), hy(i, mc.getWindow().getScaledHeight()), 0xFFFFFFFF);
    }

    private static void smooth(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int color) {
        var id = fontId(1f);
        ctx.drawText(mc.textRenderer, net.minecraft.text.Text.literal(s).styled(st -> st.withFont(id)), x, y, color, true);
    }

    // statystyki zapamietane z okien "Statystyki <nick>", ktore otworzyl gracz
    private static final java.util.Map<String, int[]> STATS = new java.util.HashMap<>();
    private static final java.util.regex.Pattern KILLS =
            java.util.regex.Pattern.compile("(?iu)zab\u00f3jstw\\D*(\\d+)");
    private static final java.util.regex.Pattern DEATHS =
            java.util.regex.Pattern.compile("(?iu)(?:\u015bmierci|zgony|zgon\u00f3w)\\D*(\\d+)");

    /** {zabójstwa, śmierci} z ostatniego odczytanego /stats albo null. */
    public static int[] statsOf(String nick) { return STATS.get(nick); }

    private static void readStats(MinecraftClient client) {
        if (!(client.currentScreen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?> screen)) return;
        String title = screen.getTitle().getString();
        if (!title.startsWith("Statystyki ")) return;
        StringBuilder all = new StringBuilder();
        for (var slot : screen.getScreenHandler().slots) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) continue;
            all.append(stack.getName().getString()).append('\n');
            var lore = stack.getOrDefault(net.minecraft.component.DataComponentTypes.LORE,
                    net.minecraft.component.type.LoreComponent.DEFAULT);
            for (var l : lore.lines()) all.append(l.getString()).append('\n');
        }
        var k = KILLS.matcher(all);
        var d = DEATHS.matcher(all);
        int kills = k.find() ? Integer.parseInt(k.group(1)) : -1;
        int deaths = d.find() ? Integer.parseInt(d.group(1)) : -1;
        if (kills >= 0 || deaths >= 0) {
            String who = title.substring(11).trim();
            STATS.put(who, new int[]{kills, deaths});
            if (who.equalsIgnoreCase(pending) && System.currentTimeMillis() < pendingUntil) {
                pending = null;
                client.player.closeHandledScreen();
            }
        }
    }

    private static String enchants(ItemStack stack) {
        var parts = new java.util.ArrayList<String>();
        for (var e : stack.getEnchantments().getEnchantmentEntries()) {
            String n = net.minecraft.enchantment.Enchantment.getName(e.getKey(), 1).getString();
            parts.add(n.substring(0, Math.min(5, n.length())) + ". " + e.getIntValue());
        }
        return String.join("  ", parts);
    }

    private static int widthOf(MinecraftClient mc, String s) {
        var id = fontId(1f);
        return mc.textRenderer.getWidth(net.minecraft.text.Text.literal(s).styled(st -> st.withFont(id)));
    }

    private record Row(ItemStack icon, String text, int color) {}

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, PlayerEntity target) {
        ItemStack held = target.getMainHandStack();
        boolean sword = held.isIn(net.minecraft.registry.tag.ItemTags.SWORDS);
        String percent = "";
        if (sword) {
            var lore = held.getOrDefault(net.minecraft.component.DataComponentTypes.LORE,
                    net.minecraft.component.type.LoreComponent.DEFAULT);
            for (var l : lore.lines()) if (l.getString().contains("%")) { percent = l.getString(); break; }
            if (percent.isEmpty() && held.isDamageable())
                percent = (held.getMaxDamage() - held.getDamage()) * 100 / held.getMaxDamage() + "%";
        }
        String nick = target.getName().getString();
        int[] st = STATS.get(nick);
        String stats = st == null ? "Statystyki: brak danych"
                : "Zabojstwa: " + (st[0] < 0 ? "?" : st[0]) + "   Smierci: " + (st[1] < 0 ? "?" : st[1]);
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        if (hotbar) {
            String s = ((show[0] ? nick + "  " + stats + "  " : "") + (show[3] ? percent : "")).trim();
            smooth(ctx, mc, s, (sw - widthOf(mc, s)) / 2, sh - 62, 0xFFFFFFFF);
            return;
        }
        var rows = new java.util.ArrayList<Row>();
        if (show[0]) {
            rows.add(new Row(ItemStack.EMPTY, nick, 0xFFFFFFFF));
            rows.add(new Row(ItemStack.EMPTY, "Serca: " + Math.ceil(target.getHealth()) / 2, 0xFFFF6B6B));
            if (st == null) rows.add(new Row(ItemStack.EMPTY, stats, 0xFFB0B0B8));
            else {
                rows.add(new Row(new ItemStack(Items.IRON_SWORD), st[0] < 0 ? "?" : "" + st[0], 0xFFFF6B6B));
                rows.add(new Row(new ItemStack(Items.SKELETON_SKULL), st[1] < 0 ? "?" : "" + st[1], 0xFFB0B0B8));
            }
        }
        if (show[1]) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack a = target.getEquippedStack(slot);
                if (!a.isEmpty()) rows.add(new Row(a, enchants(a), 0xFFD5D5DA));
            }
        }
        if (sword && (show[2] || show[3]))
            rows.add(new Row(show[2] ? held : ItemStack.EMPTY, show[3] ? percent : "", accent));
        if (rows.isEmpty()) return;
        // ramka rosnie razem z najdluzszym tekstem
        int w = 100, h = 8;
        for (Row r : rows) {
            w = Math.max(w, widthOf(mc, r.text()) + (r.icon().isEmpty() ? 16 : 36));
            h += r.icon().isEmpty() ? 12 : 18;
        }
        int x = Math.max(0, Math.min(hx(4, sw), sw - w)), y = Math.max(0, Math.min(hy(4, sh), sh - h));
        ProxyScreen.round(ctx, x, y, w, h, 0xE6101015);
        ctx.fill(x, y + 8, x + 2, y + h - 8, accent);
        int cy = y + 5;
        for (Row r : rows) {
            if (r.icon().isEmpty()) {
                smooth(ctx, mc, r.text(), x + 8, cy, r.color());
                cy += 12;
            } else {
                ctx.drawItem(r.icon(), x + 8, cy);
                smooth(ctx, mc, r.text(), x + 28, cy + 4, r.color());
                cy += 18;
            }
        }
    }

    public static void ring() {
        var ev = sound == 0 ? net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_PLING.value()
                : sound == 1 ? net.minecraft.sound.SoundEvents.BLOCK_BELL_USE
                : net.minecraft.sound.SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
        MinecraftClient.getInstance().getSoundManager().play(
                net.minecraft.client.sound.PositionedSoundInstance.master(ev, 1f, volume / 100f));
        if (speak) com.mojang.text2speech.Narrator.getNarrator().say("Ktos chce sie do ciebie teleportowac", true);
    }

    public static void toggle(int i) {
        alert = null;
        if (i == 13) { for (int n = 0; n < on.length; n++) if (n != 13) on[n] = false; on[13] = !on[13]; save(); return; }
        on[i] = !on[i];
        if (i == 13 && on[i]) { for (int n = 0; n < on.length; n++) on[n] = false; on[13] = true; }
        toastMod = i;
        toastUntil = System.currentTimeMillis() + 2500;
        save();
    }

    private static void drawToast(DrawContext ctx, MinecraftClient mc) {
        int w = 160, h = 34;
        int x = hx(5, mc.getWindow().getScaledWidth()), y = hy(5, mc.getWindow().getScaledHeight());
        ctx.fill(x, y, x + w, y + h, 0xE6141822);
        ctx.fill(x, y, x + 2, y + h, accent);
        ctx.drawText(mc.textRenderer, MODS[toastMod].toUpperCase(java.util.Locale.ROOT), x + 9, y + 7, 0xFFFFFFFF, true);
        String state = on[toastMod] ? "ON" : "OFF";
        ctx.drawText(mc.textRenderer, state, x + w - 9 - mc.textRenderer.getWidth(state), y + 7,
                on[toastMod] ? accent : 0xFFFF5566, true);
        ctx.drawText(mc.textRenderer, on[toastMod] ? "wlaczone" : "wylaczone",
                x + 9, y + 20, 0xFF9AA3AE, false);
    }

    private static void drawArmor(DrawContext ctx, MinecraftClient mc) {
        int x = hx(0, mc.getWindow().getScaledWidth()), y = hy(0, mc.getWindow().getScaledHeight());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, x, y);
            ctx.drawStackOverlay(mc.textRenderer, stack, x, y);
            y += 18;
        }
        int totems = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (s.isOf(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
        }
        ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x, y);
        ctx.drawText(mc.textRenderer, "x" + totems, x + 20, y + 5, 0xFFFFFFFF, true);
    }
}
