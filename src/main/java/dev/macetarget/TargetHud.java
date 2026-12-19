package dev.macetarget;

import dev.macekill.api.HudService;
import dev.macekill.api.MaceApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Target HUD and box, drawn through the host's HUD service. */
final class TargetHud {

    /**
     * Depth an edge is trimmed to when one endpoint is behind the camera. The client's near plane
     * sits at 0.05, so 0.1 keeps the trimmed point comfortably inside the frustum (a point on the
     * plane itself would fail the clip-space near test).
     */
    private static final float CLIP_Z = -0.1F;
    private static final int[][] BOX_EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6},
            {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private final TargetModule module;

    // Reusable per-frame scratch: the HUD runs every frame, so projecting a corner must not allocate.
    private final float[] cameraA = new float[3];
    private final float[] cameraB = new float[3];
    private final float[] screenA = new float[2];
    private final float[] screenB = new float[2];
    private final double[] cornerX = new double[8];
    private final double[] cornerY = new double[8];
    private final double[] cornerZ = new double[8];

    // Distance label, rebuilt only when the displayed tenths change.
    private int distanceTenths = Integer.MIN_VALUE;
    private String distanceLabel = "";

    TargetHud(TargetModule module) {
        this.module = module;
    }

    void render2D(GuiGraphics graphics, float tickDelta) {
        Minecraft minecraft = Minecraft.getInstance();
        HudService.Projector projector = MaceApi.hud().projector();
        if (minecraft.player == null || minecraft.level == null || projector == null) {
            return;
        }
        LivingEntity target = module.current();
        if (target == null || !target.isAlive() || target.distanceTo(minecraft.player) > 64.0) {
            return;
        }
        TargetSettings settings = module.settings();
        if (settings.showBox) {
            drawBox(graphics, projector, target, 0xFF7CD8FF, tickDelta);
        }
        String name = settings.showName ? target.getName().getString() : "";
        float health = Math.max(0.0F, target.getHealth());
        float maxHealth = Math.max(1.0F, target.getMaxHealth());
        double distance = target.distanceTo(minecraft.player);
        int tenths = (int) Math.round(distance * 10.0);
        if (tenths != distanceTenths) {
            distanceTenths = tenths;
            distanceLabel = String.format(Locale.ROOT, "%.1fm", tenths / 10.0);
        }
        String dist = distanceLabel;
        double scale = settings.hudScale;
        int textWidth = Math.max(minecraft.font.width(name), minecraft.font.width(dist));
        int panelWidth = (int) (Math.max(96, textWidth + 26) * scale);
        int panelHeight = (int) ((settings.showHealth ? 30 : 18) * scale);
        int x = (graphics.guiWidth() - panelWidth) / 2 + settings.hudOffsetX;
        x = Math.max(4, Math.min(graphics.guiWidth() - panelWidth - 4, x));
        int y = Math.max(4, Math.min(graphics.guiHeight() - panelHeight - 4,
                (int) (14 * scale) + settings.hudOffsetY));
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

    /**
     * Box with near-plane clipping. The plain per-corner projection drops every edge whose endpoint
     * is behind the camera, which is exactly what makes a tall entity such as the Warden show a
     * broken L-shaped box when you stand close to it.
     *
     * <p>Each edge is one rotated quad ({@link HudService#line}) instead of a per-pixel fill loop;
     * together with the Aura charge HUD those loops were the frame-rate spike while charging. The
     * clipped endpoint used to be placed exactly on the -0.03 cutoff, where the projection's own
     * {@code >= -0.03} test rejected it again and the edge vanished anyway; it is now trimmed at
     * {@link #CLIP_Z}, a little further in front.</p>
     */
    private void drawBox(GuiGraphics graphics, HudService.Projector projector, LivingEntity target,
                         int color, float tickDelta) {
        AABB box = target.getBoundingBox();
        Vec3 interpolated = target.getPosition(tickDelta).subtract(target.position());
        box = box.move(interpolated).inflate(0.05);
        double x0 = box.minX, x1 = box.maxX;
        double y0 = box.minY, y1 = box.maxY;
        double z0 = box.minZ, z1 = box.maxZ;
        cornerX[0] = x0; cornerY[0] = y0; cornerZ[0] = z0;
        cornerX[1] = x1; cornerY[1] = y0; cornerZ[1] = z0;
        cornerX[2] = x1; cornerY[2] = y0; cornerZ[2] = z1;
        cornerX[3] = x0; cornerY[3] = y0; cornerZ[3] = z1;
        cornerX[4] = x0; cornerY[4] = y1; cornerZ[4] = z0;
        cornerX[5] = x1; cornerY[5] = y1; cornerZ[5] = z0;
        cornerX[6] = x1; cornerY[6] = y1; cornerZ[6] = z1;
        cornerX[7] = x0; cornerY[7] = y1; cornerZ[7] = z1;
        for (int[] edge : BOX_EDGES) {
            drawClippedEdge(graphics, projector, edge[0], edge[1], color);
        }
    }

    /** Projects one edge, trimming it at the near plane instead of dropping it. */
    private void drawClippedEdge(GuiGraphics graphics, HudService.Projector projector,
                                 int from, int to, int color) {
        projector.cameraSpace(cornerX[from], cornerY[from], cornerZ[from], cameraA);
        projector.cameraSpace(cornerX[to], cornerY[to], cornerZ[to], cameraB);
        float ax = cameraA[0], ay = cameraA[1], az = cameraA[2];
        float bx = cameraB[0], by = cameraB[1], bz = cameraB[2];
        boolean frontA = az < CLIP_Z;
        boolean frontB = bz < CLIP_Z;
        if (!frontA && !frontB) {
            return;
        }
        if (frontA != frontB) {
            float t = (CLIP_Z - az) / (bz - az);
            float cx = ax + (bx - ax) * t;
            float cy = ay + (by - ay) * t;
            if (frontA) {
                bx = cx;
                by = cy;
                bz = CLIP_Z;
            } else {
                ax = cx;
                ay = cy;
                az = CLIP_Z;
            }
        }
        if (!projector.screen(ax, ay, az, screenA) || !projector.screen(bx, by, bz, screenB)) {
            return;
        }
        HudService.line(graphics, screenA[0], screenA[1], screenB[0], screenB[1], color);
    }
}
