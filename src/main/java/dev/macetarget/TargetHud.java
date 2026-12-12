package dev.macetarget;

import dev.macekill.api.HudService;
import dev.macekill.api.MaceApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Target HUD and box, drawn through the host's HUD service. */
final class TargetHud {

    private final TargetModule module;

    TargetHud(TargetModule module) {
        this.module = module;
    }

    void render2D(GuiGraphics graphics, float tickDelta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        LivingEntity target = module.current();
        if (target == null || !target.isAlive() || target.distanceTo(minecraft.player) > 64.0) {
            return;
        }
        TargetSettings settings = module.settings();
        if (settings.showBox) {
            drawBox(graphics, target, 0xFF7CD8FF);
        }
        String name = settings.showName ? target.getName().getString() : "";
        float health = Math.max(0.0F, target.getHealth());
        float maxHealth = Math.max(1.0F, target.getMaxHealth());
        String dist = String.format(Locale.ROOT, "%.1fm", target.distanceTo(minecraft.player));
        double scale = settings.hudScale;
        int textWidth = Math.max(minecraft.font.width(name), minecraft.font.width(dist));
        int panelWidth = (int) (Math.max(96, textWidth + 26) * scale);
        int panelHeight = (int) ((settings.showHealth ? 30 : 18) * scale);
        int x = (graphics.guiWidth() - panelWidth) / 2;
        int y = Math.max(4, (int) (14 * scale) + settings.hudOffsetY);
        int pad = (int) (6 * scale);

        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0x99101014);
        graphics.fill(x, y, x + panelWidth, y + Math.max(1, (int) scale), 0xFF7CD8FF);
        if (!name.isEmpty()) {
            graphics.drawString(minecraft.font, name, x + pad, y + (int) (5 * scale), 0xFFF2F2F2);
        }
        graphics.drawString(minecraft.font, dist,
                x + panelWidth - pad - minecraft.font.width(dist), y + (int) (5 * scale), 0xFFB9BEC7);
        if (settings.showHealth) {
            int barX = x + pad;
            int barY = y + (int) (17 * scale);
            int barW = panelWidth - pad * 2;
            int barH = Math.max(3, (int) (4 * scale));
            float fraction = Math.max(0.0F, Math.min(1.0F, health / maxHealth));
            int rgb = fraction > 0.5F
                    ? lerp(0x7CFC8A, 0xFFD166, (1.0F - fraction) * 2.0F)
                    : lerp(0xFFD166, 0xFF5555, (0.5F - fraction) * 2.0F);
            graphics.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0x66000000);
            graphics.fill(barX, barY, barX + barW, barY + barH, 0x33FFFFFF);
            graphics.fill(barX, barY, barX + (int) (barW * fraction), barY + barH, 0xFF000000 | rgb);
        }
    }

    private static int lerp(int from, int to, float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        int r = (int) (((from >> 16) & 0xFF) + ((((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * k));
        int g = (int) (((from >> 8) & 0xFF) + ((((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * k));
        int b = (int) ((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * k));
        return (r << 16) | (g << 8) | b;
    }

    private void drawBox(GuiGraphics graphics, LivingEntity target, int color) {
        var box = target.getBoundingBox().inflate(0.05);
        Vec3[] corners = {
                new Vec3(box.minX, box.minY, box.minZ), new Vec3(box.maxX, box.minY, box.minZ),
                new Vec3(box.maxX, box.minY, box.maxZ), new Vec3(box.minX, box.minY, box.maxZ),
                new Vec3(box.minX, box.maxY, box.minZ), new Vec3(box.maxX, box.maxY, box.minZ),
                new Vec3(box.maxX, box.maxY, box.maxZ), new Vec3(box.minX, box.maxY, box.maxZ)};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] edge : edges) {
            HudService.ScreenPos first = MaceApi.hud().worldToScreen(corners[edge[0]]);
            HudService.ScreenPos second = MaceApi.hud().worldToScreen(corners[edge[1]]);
            if (first == null || second == null) {
                continue;
            }
            segment(graphics, first.x(), first.y(), second.x(), second.y(), color);
        }
    }

    private static void segment(GuiGraphics graphics, float x1, float y1, float x2, float y2, int color) {
        int steps = Math.max(1, (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            graphics.fill((int) (x1 + (x2 - x1) * t), (int) (y1 + (y2 - y1) * t),
                    (int) (x1 + (x2 - x1) * t) + 1, (int) (y1 + (y2 - y1) * t) + 1, color);
        }
    }
}
