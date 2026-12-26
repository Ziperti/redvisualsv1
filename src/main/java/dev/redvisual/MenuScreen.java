package dev.redvisual;

import dev.redvisual.hud.HudOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/** ClickGUI and HUD editor. Left click: toggle. Right click: background. Wheel: scale. */
public final class MenuScreen extends Screen {
    private boolean editor;
    private String dragging;
    private int dragX, dragY;
    private String notice = "";
    private long noticeUntil;

    public MenuScreen() {
        super(Component.literal("RedVisual"));
    }

    private int left() { return width / 2 - 100; }
    private int top() { return Math.max(4, height / 2 - 100); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int accent = Config.accent();
        if (editor) {
            for (Map.Entry<String, Config.Module> e : Config.data.modules.entrySet()) {
                if (e.getValue().enabled) HudOverlay.draw(g, e.getKey(), e.getValue(), true);
            }
            g.drawCenteredString(font, "HUD Editor: drag elements, wheel = size, Right Shift = back", width / 2, height - 20, accent);
            return;
        }
        int x = left(), y = top();
        g.fill(x, y, x + 200, y + 200, 0xF00B0B0B);
        g.fill(x, y, x + 200, y + 2, accent);
        g.drawString(font, "RedVisual", x + 8, y + 8, accent, true);
        int row = y + 22;
        for (Map.Entry<String, Config.Module> e : Config.data.modules.entrySet()) {
            Config.Module m = e.getValue();
            button(g, x + 6, row, 188, e.getKey() + "  x" + String.format("%.1f", m.scale) + (m.background ? "  [bg]" : ""),
                    m.enabled ? accent : 0xFF333333, mx, my);
            row += 16;
        }
        button(g, x + 6, row, 60, "Theme", accent, mx, my);
        button(g, x + 70, row, 66, "Edit HUD", accent, mx, my);
        button(g, x + 140, row, 54, "Notify", Config.data.notifications ? accent : 0xFF333333, mx, my);
        if (System.currentTimeMillis() < noticeUntil) {
            g.drawCenteredString(font, notice, width / 2, y + 204, accent);
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, String text, int mark, int mx, int my) {
        g.fill(x, y, x + w, y + 14, inside(mx, my, x, y, w, 14) ? 0xFF2A1010 : 0xFF161616);
        g.fill(x, y, x + 3, y + 14, mark);
        g.drawString(font, text, x + 8, y + 3, 0xFFF4F4F4, false);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void notify(String text) {
        if (!Config.data.notifications) return;
        notice = text;
        noticeUntil = System.currentTimeMillis() + 1500;
    }

    /** Module under the cursor in the HUD editor, or null. */
    private String hovered(double mx, double my) {
        for (Map.Entry<String, Config.Module> e : Config.data.modules.entrySet()) {
            Config.Module m = e.getValue();
            int[] size = HudOverlay.size(e.getKey());
            if (m.enabled && inside(mx, my, m.x, m.y, (int) (size[0] * m.scale), (int) (size[1] * m.scale))) return e.getKey();
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (editor) {
            dragging = hovered(mx, my);
            if (dragging != null) {
                Config.Module m = Config.data.modules.get(dragging);
                dragX = (int) mx - m.x;
                dragY = (int) my - m.y;
            }
            return true;
        }
        int x = left(), row = top() + 22;
        for (Map.Entry<String, Config.Module> e : Config.data.modules.entrySet()) {
            if (inside(mx, my, x + 6, row, 188, 14)) {
                Config.Module m = e.getValue();
                if (event.button() == 1) m.background = !m.background;
                else m.enabled = !m.enabled;
                notify(e.getKey() + (m.enabled ? " ON" : " OFF"));
                Config.save();
                return true;
            }
            row += 16;
        }
        if (inside(mx, my, x + 6, row, 60, 14)) Config.data.theme = Math.floorMod(Config.data.theme + 1, Config.THEMES.length);
        else if (inside(mx, my, x + 70, row, 66, 14)) editor = true;
        else if (inside(mx, my, x + 140, row, 54, 14)) Config.data.notifications = !Config.data.notifications;
        Config.save();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        Config.Module m = Config.data.modules.get(dragging);
        m.x = Math.max(0, Math.min(width - 10, (int) event.x() - dragX));
        m.y = Math.max(0, Math.min(height - 10, (int) event.y() - dragY));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        String name = null;
        if (editor) {
            name = hovered(mx, my);
        } else {
            int row = top() + 22;
            for (String key : Config.data.modules.keySet()) {
                if (inside(mx, my, left() + 6, row, 188, 14)) name = key;
                row += 16;
            }
        }
        if (name == null) return false;
        Config.Module m = Config.data.modules.get(name);
        m.scale = Math.max(0.5f, Math.min(2f, m.scale + (vertical > 0 ? 0.1f : -0.1f)));
        Config.save();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (editor) editor = false;
            else onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
