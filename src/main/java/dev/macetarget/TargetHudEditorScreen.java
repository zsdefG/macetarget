package dev.macetarget;

import dev.macekill.api.MaceApi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Drag-to-position editor for the TargetHUD panel.
 *
 * <p>Jade (玉) draws its own entity tooltip at the top centre of the screen, so the TargetHUD
 * panel needs to be movable out of its way. This screen previews the panel at its current
 * {@code hud-offset-x} / {@code hud-offset-y}, lets the player drag it anywhere inside the
 * screen, and persists every NightX setting on close.</p>
 */
final class TargetHudEditorScreen extends Screen {

    private final TargetSettings settings;
    private boolean dragging;
    private int grabDx;
    private int grabDy;

    TargetHudEditorScreen(TargetSettings settings) {
        super(Component.literal("TargetHUD 位置"));
        this.settings = settings;
    }

    private int[] geometry() {
        double scale = settings.hudScale;
        int panelWidth = (int) (110 * scale);
        int panelHeight = (int) ((settings.showHealth ? 30 : 18) * scale);
        int x = (width - panelWidth) / 2 + settings.hudOffsetX;
        x = Math.max(4, Math.min(width - panelWidth - 4, x));
        int y = Math.max(4, Math.min(height - panelHeight - 4,
                (int) (14 * scale) + settings.hudOffsetY));
        return new int[]{x, y, panelWidth, panelHeight, (int) (30 * scale)};
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x66000000);
        graphics.drawCenteredString(font, "拖动 TargetHUD 调整位置（可移开 Jade/玉 的提示框） · Esc 保存并退出",
                width / 2, 8, 0xFFE6EAF2);

        int[] g = geometry();
        int x = g[0];
        int y = g[1];
        int panelWidth = g[2];
        int panelHeight = g[3];
        int pad = (int) (6 * Math.max(0.5, settings.hudScale));
        graphics.fill(x - 2, y - 2, x + panelWidth + 2, y + panelHeight + 2,
                dragging ? 0x886C7BFF : 0x44FFFFFF);
        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xCC101014);
        graphics.fill(x, y, x + panelWidth, y + Math.max(1, (int) settings.hudScale), 0xFF7CD8FF);
        if (settings.showName) {
            graphics.drawString(font, "Target", x + pad, y + (int) (5 * settings.hudScale), 0xFFF2F2F2);
        }
        graphics.drawString(font, "12.0m", x + panelWidth - pad - font.width("12.0m"),
                y + (int) (5 * settings.hudScale), 0xFFB9BEC7);
        if (settings.showHealth) {
            int barX = x + pad;
            int barY = y + (int) (17 * settings.hudScale);
            int barW = panelWidth - pad * 2;
            int barH = Math.max(3, (int) (4 * settings.hudScale));
            graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0x66000000);
            graphics.fill(barX, barY, barX + barW, barY + barH, 0x33FFFFFF);
            graphics.fill(barX, barY, barX + (int) (barW * 0.7F), barY + barH, 0xFF7CFC8A);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int[] g = geometry();
            if (mouseX >= g[0] - 2 && mouseX <= g[0] + g[2] + 2
                    && mouseY >= g[1] - 2 && mouseY <= g[1] + g[3] + 2) {
                dragging = true;
                grabDx = (int) mouseX - g[0];
                grabDy = (int) mouseY - g[1];
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            double scale = settings.hudScale;
            int panelWidth = (int) (110 * scale);
            int panelHeight = (int) ((settings.showHealth ? 30 : 18) * scale);
            int targetX = Math.max(4, Math.min(width - panelWidth - 4, (int) Math.round(mouseX) - grabDx));
            int targetY = Math.max(4, Math.min(height - panelHeight - 4, (int) Math.round(mouseY) - grabDy));
            settings.hudOffsetX = targetX - (width - panelWidth) / 2;
            settings.hudOffsetY = targetY - (int) (14 * scale);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        MaceApi.saveAll();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
