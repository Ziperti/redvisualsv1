package dev.redvisual.hud;

import dev.redvisual.Config;
import dev.redvisual.MenuScreen;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class HudOverlay {
    private static final long START = System.currentTimeMillis();
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftWas, rightWas;

    private HudOverlay() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath("redvisual", "hud"), (g, tick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            countClicks(mc);
            if (mc.screen instanceof MenuScreen) return;
            for (Map.Entry<String, Config.Module> e : Config.data.modules.entrySet()) {
                if (e.getValue().enabled) draw(g, e.getKey(), e.getValue(), false);
            }
        });
    }

    private static void countClicks(Minecraft mc) {
        long window = mc.getWindow().handle();
        long now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftWas && mc.screen == null) LEFT.add(now);
        if (r && !rightWas && mc.screen == null) RIGHT.add(now);
        leftWas = l;
        rightWas = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    public static int[] size(String name) {
        return switch (name) {
            case "Keystrokes" -> new int[]{62, 74};
            case "Armor" -> new int[]{60, 72};
            case "Potions" -> new int[]{130, 48};
            case "Target" -> new int[]{120, 30};
            default -> new int[]{120, 14};
        };
    }

    public static void draw(GuiGraphics g, String name, Config.Module m, boolean preview) {
        g.pose().pushMatrix();
        g.pose().translate((float) m.x, (float) m.y);
        g.pose().scale(m.scale, m.scale);
        content(g, name, m, preview);
        g.pose().popMatrix();
    }

    private static void content(GuiGraphics g, String name, Config.Module m, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        switch (name) {
            case "Watermark" -> line(g, m, "RedVisual", Config.accent());
            case "FPS" -> line(g, m, "FPS: " + mc.getFps(), 0xFFF4F4F4);
            case "Coordinates" -> line(g, m, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(), 0xFFF4F4F4);
            case "CPS" -> line(g, m, "CPS: " + LEFT.size() + " | " + RIGHT.size(), 0xFFF4F4F4);
            case "Session" -> {
                long s = (System.currentTimeMillis() - START) / 1000;
                line(g, m, String.format("Session: %02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), 0xFFF4F4F4);
            }
            case "Keystrokes" -> {
                key(g, 21, 0, 20, "W", mc.options.keyUp.isDown());
                key(g, 0, 19, 20, "A", mc.options.keyLeft.isDown());
                key(g, 21, 19, 20, "S", mc.options.keyDown.isDown());
                key(g, 42, 19, 20, "D", mc.options.keyRight.isDown());
                key(g, 0, 38, 30, "LMB", mc.options.keyAttack.isDown());
                key(g, 32, 38, 30, "RMB", mc.options.keyUse.isDown());
                key(g, 0, 57, 62, "SPACE", mc.options.keyJump.isDown());
            }
            case "Armor" -> {
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < slots.length; i++) {
                    ItemStack stack = mc.player.getItemBySlot(slots[i]);
                    if (stack.isEmpty()) continue;
                    g.renderItem(stack, 0, i * 18);
                    if (stack.isDamageableItem()) {
                        g.drawString(mc.font, String.valueOf(stack.getMaxDamage() - stack.getDamageValue()), 20, i * 18 + 4, 0xFFF4F4F4, true);
                    }
                }
                if (preview) g.drawString(mc.font, "Armor", 20, 0, Config.accent(), true);
            }
            case "Potions" -> {
                List<String> lines = new ArrayList<>();
                for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                    String time = effect.isInfiniteDuration() ? "inf" : effect.getDuration() / 20 + "s";
                    lines.add(effect.getEffect().value().getDisplayName().getString() + " " + (effect.getAmplifier() + 1) + "  " + time);
                }
                if (preview && lines.isEmpty()) lines.add("Potions");
                for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), 0, i * 11, 0xFFF4F4F4, true);
            }
            case "Target" -> {
                LivingEntity target = mc.crosshairPickEntity instanceof LivingEntity living ? living : null;
                if (target == null && !preview) return;
                String title = target == null ? "Target" : target.getName().getString();
                float part = target == null ? 1f : Math.max(0f, Math.min(1f, target.getHealth() / target.getMaxHealth()));
                if (m.background) g.fill(0, 0, 120, 30, 0xD9101010);
                g.drawString(mc.font, title, 5, 5, 0xFFF4F4F4, true);
                g.fill(5, 19, 115, 24, 0xFF333333);
                g.fill(5, 19, 5 + (int) (110 * part), 24, Config.accent());
            }
            default -> {}
        }
    }

    private static void line(GuiGraphics g, Config.Module m, String text, int color) {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.font.width(text) + 10;
        if (m.background) {
            g.fill(0, 0, width, 14, 0xD9101010);
            g.fill(0, 0, 2, 14, Config.accent());
        }
        g.drawString(mc.font, text, 6, 3, color, true);
    }

    private static void key(GuiGraphics g, int x, int y, int w, String text, boolean down) {
        g.fill(x, y, x + w, y + 17, down ? Config.accent() : 0xD9101010);
        g.drawCenteredString(Minecraft.getInstance().font, text, x + w / 2, y + 5, 0xFFF4F4F4);
    }
}
