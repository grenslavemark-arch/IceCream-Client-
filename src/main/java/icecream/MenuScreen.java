package icecream;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final String[] NAMES = {"Client name", "FPS", "Coordinates", "Armor and tool", "Base waypoint", "Farmer hat"};

    public MenuScreen() { super(Component.literal("IceCream Client")); }

    private float scale() { return height / 260f; }
    private double unscaleX(double v) { return (v - width / 2.0) / scale() + width / 2.0; }
    private double unscaleY(double v) { return (v - height / 2.0) / scale() + height / 2.0; }

    private int panelWidth() { return (int) (width / scale()) - 16; }
    private int left() { return width / 2 - panelWidth() / 2; }
    private int top() { return height / 2 - 110; }

    // rounded-corner rectangle
    private void glass(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = left(), y = top(), w = panelWidth();
        int mx = (int) unscaleX(mouseX), my = (int) unscaleY(mouseY);
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f);
        g.pose().scale(scale(), scale());
        g.pose().translate(-width / 2f, -height / 2f);
        glass(g, x + 3, y - 9, w, 244, 0x20000000); // shadow
        glass(g, x, y - 12, w, 244, 0x66FFF6FA);
        glass(g, x, y - 12, w, 36, IceCreamClient.accent(0x66));
        // ice cream icon
        glass(g, x + 12, y - 7, 14, 13, 0xFFFFF1C9);
        for (int i = 0; i < 6; i++) g.fill(x + 13 + i, y + 6 + i * 2, x + 25 - i, y + 8 + i * 2, 0xFFD99A52);
        g.drawString(font, "IceCream Client", x + 34, y - 3, 0xFFFFFFFF, true);
        g.drawString(font, "HUD settings", x + 34, y + 9, 0xFFFFE3F0, false);
        for (int i = 0; i < NAMES.length; i++) {
            int row = y + 30 + i * 28;
            boolean hover = mx >= x + 8 && mx < x + w - 8 && my >= row && my < row + 22;
            glass(g, x + 8, row, w - 16, 22, hover ? 0x99FFFFFF : 0x66FFFFFF);
            g.drawString(font, NAMES[i], x + 16, row + 7, 0xFF333344, false);
            boolean on = IceCreamClient.enabled[i];
            glass(g, x + w - 42, row + 5, 26, 12, on ? IceCreamClient.accent(0xFF) : 0xFFC6C3CE);
            glass(g, x + w - (on ? 27 : 40), row + 7, 9, 8, 0xFFFFFFFF);
        }
        int colorRow = y + 30 + NAMES.length * 28;
        glass(g, x + 8, colorRow, w - 16, 22, 0x66FFFFFF);
        g.drawString(font, "Color: " + IceCreamClient.COLOR_NAMES[IceCreamClient.color] + " (click to change)",
                x + 16, colorRow + 7, 0xFF333344, false);
        glass(g, x + w - 42, colorRow + 5, 26, 12, IceCreamClient.accent(0xFF));
        g.pose().popMatrix();
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        for (int i = 0; i < NAMES.length; i++) {
            int row = top() + 30 + i * 28;
            double mx = unscaleX(event.x()), my = unscaleY(event.y());
            if (event.button() == 0 && mx >= left() + 8 && mx < left() + panelWidth() - 8
                    && my >= row && my < row + 22) {
                IceCreamClient.enabled[i] = !IceCreamClient.enabled[i];
                return true;
            }
        }
        double cx = unscaleX(event.x()), cy = unscaleY(event.y());
        int colorRow = top() + 30 + NAMES.length * 28;
        if (event.button() == 0 && cx >= left() + 8 && cx < left() + panelWidth() - 8
                && cy >= colorRow && cy < colorRow + 22) {
            IceCreamClient.color = (IceCreamClient.color + 1) % IceCreamClient.COLOR_NAMES.length;
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
