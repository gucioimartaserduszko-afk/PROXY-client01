package dev.proxyclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public final class ProxyClient implements ClientModInitializer {
    public static final FriendStore FRIENDS = new FriendStore();
    public static final String[] MODS = {"Armor HUD", "FPS", "Koordynaty", "Cooldown ataku", "Procenty miecza"};
    private static final String[] IDS = {"armor_hud", "fps", "coords", "cooldown", "sword"};
    public static final boolean[] on = new boolean[5];
    public static final KeyBinding[] keys = new KeyBinding[5];
    private static int toastMod = 0;
    // opcje procentow: nick, zbroja, miecz, procent
    public static final boolean[] show = {true, true, true, true};
    public static boolean hotbar = false;
    public static int radius = 2;
    public static int accent = 0xFF76E637;
        public static int bg = 0xFF0B0B0F, font = 0, corner = 0;
    public static float scale = 1f, offX = 0, offY = 0;
    private static final java.nio.file.Path FILE = net.fabricmc.loader.api.FabricLoader.getInstance()
            .getConfigDir().resolve("ggproxy.properties");

    private static KeyBinding guiKey;
    private static long toastUntil = 0;

    @Override
    public void onInitializeClient() {
        load();
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.proxyclient.open_gui",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, "category.proxyclient"));
        for (int i = 0; i < 5; i++)
            keys[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.proxyclient." + IDS[i],
                    InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.proxyclient"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ProxyScreen());
            }
            for (int i = 0; i < 5; i++)
                while (keys[i].wasPressed()) toggle(i);
        });

        // Blokuje tylko Twoje wlasne uderzenia w znajomych
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient && entity instanceof PlayerEntity other
                        && FRIENDS.contains(other.getName().getString())
                        ? ActionResult.FAIL : ActionResult.PASS);

        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                if (on[0]) drawArmor(ctx, mc);
                int y = 8;
                if (on[1]) y = line(ctx, mc, "FPS " + mc.getCurrentFps(), y);
                if (on[2]) y = line(ctx, mc, "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                        + " " + mc.player.getBlockZ(), y);
                if (on[4] && mc.targetedEntity instanceof PlayerEntity target) drawTarget(ctx, mc, target);
                if (on[3]) line(ctx, mc, "Cooldown " + (int) (mc.player.getAttackCooldownProgress(0) * 100) + "%", y);
            }
            if (System.currentTimeMillis() < toastUntil) drawToast(ctx, mc);
        });
    }

    private static void load() {
        var p = new java.util.Properties();
        try (var in = java.nio.file.Files.newInputStream(FILE)) {
            p.load(in);
            accent = Integer.parseInt(p.getProperty("accent", "" + accent));
            bg = Integer.parseInt(p.getProperty("bg", "" + bg));
            font = Integer.parseInt(p.getProperty("font", "0"));
            corner = Integer.parseInt(p.getProperty("corner", "0"));
            scale = Float.parseFloat(p.getProperty("scale", "1"));
            offX = Float.parseFloat(p.getProperty("offX", "0"));
            offY = Float.parseFloat(p.getProperty("offY", "0"));
            for (int i = 0; i < 5; i++) on[i] = Boolean.parseBoolean(p.getProperty(IDS[i]));
            radius = Integer.parseInt(p.getProperty("radius", "2"));
            hotbar = Boolean.parseBoolean(p.getProperty("hotbar"));
            for (int i = 0; i < 4; i++) show[i] = Boolean.parseBoolean(p.getProperty("show" + i, "true"));
            for (String n : p.getProperty("friends", "").split(",")) if (!n.isEmpty()) FRIENDS.add(n);
        } catch (java.io.IOException | NumberFormatException ignored) {
        }
    }

    public static void save() {
        var p = new java.util.Properties();
        p.setProperty("accent", "" + accent);
        p.setProperty("bg", "" + bg);
        p.setProperty("font", "" + font);
        p.setProperty("corner", "" + corner);
        p.setProperty("scale", "" + scale);
        p.setProperty("offX", "" + offX);
        p.setProperty("offY", "" + offY);
        for (int i = 0; i < 5; i++) p.setProperty(IDS[i], "" + on[i]);
        p.setProperty("radius", "" + radius);
        p.setProperty("hotbar", "" + hotbar);
        for (int i = 0; i < 4; i++) p.setProperty("show" + i, "" + show[i]);
        p.setProperty("friends", String.join(",", FRIENDS.all()));
        try (var out = java.nio.file.Files.newOutputStream(FILE)) {
            p.store(out, "GG Proxy");
        } catch (java.io.IOException ignored) {
        }
    }

    private static int line(DrawContext ctx, MinecraftClient mc, String s, int y) {
        ctx.drawText(mc.textRenderer, s, 40, y, 0xFFFFFFFF, true);
        return y + 11;
    }

    private static void smooth(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int color) {
        var id = net.minecraft.util.Identifier.of("proxyclient", "dmsans");
        ctx.drawText(mc.textRenderer, net.minecraft.text.Text.literal(s).styled(st -> st.withFont(id)), x, y, color, true);
    }

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, PlayerEntity target) {
        ItemStack held = target.getMainHandStack();
        boolean sword = held.isIn(net.minecraft.registry.tag.ItemTags.SWORDS);
        String percent = "";
        if (sword) {
            // procent z opisu przedmiotu, a jak go nie ma, to wytrzymalosc
            var lore = held.getOrDefault(net.minecraft.component.DataComponentTypes.LORE,
                    net.minecraft.component.type.LoreComponent.DEFAULT);
            for (var l : lore.lines()) if (l.getString().contains("%")) { percent = l.getString(); break; }
            if (percent.isEmpty() && held.isDamageable())
                percent = (held.getMaxDamage() - held.getDamage()) * 100 / held.getMaxDamage() + "%";
        }
        String nick = target.getName().getString();
        String name = sword ? held.getName().getString() : "brak miecza";
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        if (hotbar) {
            String s = (show[0] ? nick + "  " : "") + (show[2] ? name + "  " : "") + (show[3] ? percent : "");
            smooth(ctx, mc, s.trim(), (sw - mc.textRenderer.getWidth(s.trim())) / 2, sh - 62, 0xFFFFFFFF);
            return;
        }
        int x = sw / 2 + 14, y = sh / 2 - 24;
        ctx.fill(x, y, x + 140, y + 54, 0xD0101015);
        ctx.fill(x, y, x + 2, y + 54, accent);
        if (show[0]) smooth(ctx, mc, nick, x + 8, y + 5, 0xFFFFFFFF);
        if (show[1]) {
            int ix = x + 8;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ctx.drawItem(target.getEquippedStack(slot), ix, y + 17);
                ix += 18;
            }
        }
        if (show[2] && sword) ctx.drawItem(held, x + 8, y + 35);
        if (show[3]) smooth(ctx, mc, percent, x + 30, y + 40, accent);
    }

    public static void toggle(int i) {
        on[i] = !on[i];
        toastMod = i;
        toastUntil = System.currentTimeMillis() + 2500;
    }

    private static void drawToast(DrawContext ctx, MinecraftClient mc) {
        int w = 160, h = 34;
        int x = corner % 2 == 0 ? mc.getWindow().getScaledWidth() - w - 8 : 8;
        int y = corner < 2 ? mc.getWindow().getScaledHeight() - h - 40 : 8;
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
        int x = 8, y = 8;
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
