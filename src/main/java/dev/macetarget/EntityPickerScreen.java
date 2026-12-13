package dev.macetarget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Meteor-style per-entity-type picker. Types are grouped into sections (players / hostile /
 * passive / other), every section header toggles its whole group, and the footer uses flat
 * NightX-style buttons instead of the vanilla widgets.
 */
final class EntityPickerScreen extends Screen {

    private static final int ROW_HEIGHT = 18;
    private static final int HEADER_HEIGHT = 20;
    private static final int PANEL_WIDTH = 300;

    /** One rendered line: either a category header or a single entity type. */
    private record Row(String header, EntityType<?> type, List<EntityType<?>> members) {
    }

    private final EntitySelection selection;
    private final Screen parent;
    private final List<EntityType<?>> all = new ArrayList<>();
    private List<Row> rows = new ArrayList<>();
    private EditBox search;
    private int scroll;
    private boolean draggingScroll;

    EntityPickerScreen(EntitySelection selection, Screen parent) {
        super(Component.literal("实体选择"));
        this.selection = selection;
        this.parent = parent;
        all.addAll(selection.sortedTypes());
        rebuild("");
    }

    @Override
    protected void init() {
        search = new EditBox(font, width / 2 - 100, 30, 200, 18, Component.literal("搜索"));
        search.setResponder(this::rebuild);
        addRenderableWidget(search);
    }

    private void rebuild(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        rows = new ArrayList<>();
        addSection("玩家", needle, type -> type == EntityType.PLAYER);
        addSection("敌对", needle, type -> type.getCategory() == MobCategory.MONSTER);
        addSection("被动", needle, type -> {
            MobCategory category = type.getCategory();
            return category == MobCategory.CREATURE || category == MobCategory.WATER_CREATURE
                    || category == MobCategory.AMBIENT
                    || category == MobCategory.UNDERGROUND_WATER_CREATURE;
        });
        addSection("其他", needle, type -> {
            MobCategory category = type.getCategory();
            return category == MobCategory.MISC || category == null;
        });
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight() - viewHeight())));
    }

    private void addSection(String title, String needle, java.util.function.Predicate<EntityType<?>> inGroup) {
        List<EntityType<?>> members = new ArrayList<>();
        for (EntityType<?> type : all) {
            if (!inGroup.test(type)) {
                continue;
            }
            String name = type.getDescription().getString();
            String id = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type));
            if (needle.isEmpty() || id.toLowerCase(Locale.ROOT).contains(needle)
                    || name.toLowerCase(Locale.ROOT).contains(needle)) {
                members.add(type);
            }
        }
        if (members.isEmpty()) {
            return;
        }
        members.sort(Comparator.comparing(type -> type.getDescription().getString()));
        rows.add(new Row(title, null, members));
        for (EntityType<?> type : members) {
            rows.add(new Row(null, type, null));
        }
    }

    private int listTop() {
        return 56;
    }

    private int listBottom() {
        return height - 40;
    }

    private int viewHeight() {
        return listBottom() - listTop();
    }

    private int contentHeight() {
        int total = 0;
        for (Row row : rows) {
            total += row.header() != null ? HEADER_HEIGHT : ROW_HEIGHT;
        }
        return total;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = width / 2 - PANEL_WIDTH / 2;
        int right = width / 2 + PANEL_WIDTH / 2;
        graphics.drawCenteredString(font, title, width / 2, 10, 0xFFFFFFFF);
        graphics.drawString(font, "已选 " + selection.count() + " / " + all.size(), left + 4, 22,
                0xFF9AA0A6, false);

        graphics.fill(left, listTop() - 2, right, listTop() - 1, 0x44FFFFFF);
        graphics.enableScissor(left, listTop(), right, listBottom());
        int y = listTop() - scroll;
        for (Row row : rows) {
            int rowHeight = row.header() != null ? HEADER_HEIGHT : ROW_HEIGHT;
            if (y + rowHeight >= listTop() && y <= listBottom()) {
                if (row.header() != null) {
                    drawHeader(graphics, row, left, right, y, mouseX, mouseY);
                } else {
                    drawType(graphics, row.type(), left, right, y, mouseX, mouseY);
                }
            }
            y += rowHeight;
        }
        graphics.disableScissor();
        drawScrollbar(graphics, left, right);
        drawFooter(graphics, mouseX, mouseY);
    }

    private void drawHeader(GuiGraphics graphics, Row row, int left, int right, int y, int mouseX, int mouseY) {
        boolean hovered = mouseX >= left && mouseX <= right && mouseY >= y && mouseY < y + HEADER_HEIGHT;
        if (hovered) {
            graphics.fill(left, y, right, y + HEADER_HEIGHT - 1, 0x22FFFFFF);
        }
        int selected = 0;
        for (EntityType<?> type : row.members()) {
            if (selection.contains(type)) {
                selected++;
            }
        }
        boolean all = selected == row.members().size();
        int markerX = left + 16;
        graphics.fill(markerX, y + 5, markerX + 10, y + 15, all ? 0xFF6C7BFF : 0xFF2A2A2E);
        if (all) {
            graphics.fill(markerX + 2, y + 7, markerX + 8, y + 13, 0xFFFFFFFF);
        } else if (selected > 0) {
            graphics.fill(markerX + 3, y + 9, markerX + 7, y + 12, 0xFFFFFFFF);
        }
        graphics.drawString(font, row.header(), left + 32, y + 6, 0xFFFFD166, false);
        String count = selected + "/" + row.members().size();
        graphics.drawString(font, count, right - 8 - font.width(count), y + 6, 0xFF9AA0A6, false);
        graphics.fill(left, y + HEADER_HEIGHT - 1, right, y + HEADER_HEIGHT, 0x33FFFFFF);
    }

    private void drawType(GuiGraphics graphics, EntityType<?> type, int left, int right, int y,
                          int mouseX, int mouseY) {
        boolean hovered = mouseX >= left && mouseX <= right && mouseY >= y && mouseY < y + ROW_HEIGHT;
        if (hovered) {
            graphics.fill(left, y, right, y + ROW_HEIGHT, 0x22FFFFFF);
        }
        boolean on = selection.contains(type);
        int boxX = left + 34;
        graphics.fill(boxX, y + 4, boxX + 10, y + 14, on ? 0xFF6C7BFF : 0xFF2A2A2E);
        if (on) {
            graphics.fill(boxX + 2, y + 6, boxX + 8, y + 12, 0xFFFFFFFF);
        }
        String name = type.getDescription().getString();
        String id = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        graphics.drawString(font, name, left + 50, y + 5, 0xFFE6E6E6, false);
        graphics.drawString(font, id, right - 8 - font.width(id), y + 5, 0xFF7A7F87, false);
    }

    private void drawScrollbar(GuiGraphics graphics, int left, int right) {
        int content = contentHeight();
        int view = viewHeight();
        if (content <= view) {
            return;
        }
        int barHeight = Math.max(16, view * view / content);
        int maxScroll = content - view;
        int barY = listTop() + (int) ((view - barHeight) * (scroll / (float) maxScroll));
        graphics.fill(right - 4, listTop(), right - 2, listBottom(), 0x33FFFFFF);
        graphics.fill(right - 4, barY, right - 2, barY + barHeight, 0xFF6C7BFF);
    }

    /** Flat NightX-style footer buttons instead of vanilla ones. */
    private void drawFooter(GuiGraphics graphics, int mouseX, int mouseY) {
        int y = height - 30;
        int left = width / 2 - 120;
        drawButton(graphics, left, y, 70, 20, "全选", mouseX, mouseY);
        drawButton(graphics, left + 80, y, 70, 20, "清空", mouseX, mouseY);
        drawButton(graphics, left + 170, y, 70, 20, "完成", mouseX, mouseY, true);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, String label,
                            int mouseX, int mouseY) {
        drawButton(graphics, x, y, w, h, label, mouseX, mouseY, false);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, String label,
                            int mouseX, int mouseY, boolean accent) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = hovered ? 0xFF262833 : 0xFF16171C;
        int border = hovered || accent ? 0xFF6C7BFF : 0xFF3A3D46;
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.fill(x, y, x + w, y + 1, border);
        graphics.fill(x, y + h - 1, x + w, y + h, border);
        graphics.fill(x, y, x + 1, y + h, border);
        graphics.fill(x + w - 1, y, x + w, y + h, border);
        graphics.drawString(font, label, x + (w - font.width(label)) / 2, y + 6,
                accent || hovered ? 0xFFF2F2F2 : 0xFFB9BEC7, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (search != null && search.isMouseOver(mouseX, mouseY)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int y = height - 30;
        int left = width / 2 - 120;
        if (mouseY >= y && mouseY <= y + 20) {
            if (mouseX >= left && mouseX <= left + 70) {
                selection.selectAll();
                return true;
            }
            if (mouseX >= left + 80 && mouseX <= left + 150) {
                selection.clear();
                return true;
            }
            if (mouseX >= left + 170 && mouseX <= left + 240) {
                onClose();
                return true;
            }
        }
        int rightEdge = width / 2 + PANEL_WIDTH / 2;
        if (contentHeight() > viewHeight() && mouseX >= rightEdge - 6 && mouseX <= rightEdge
                && mouseY >= listTop() && mouseY < listBottom()) {
            draggingScroll = true;
            scrollToMouse(mouseY);
            return true;
        }
        int px = width / 2 - PANEL_WIDTH / 2;
        if (mouseX >= px && mouseX <= px + PANEL_WIDTH && mouseY >= listTop() && mouseY < listBottom()) {
            int rowY = listTop() - scroll;
            for (Row row : rows) {
                int rowHeight = row.header() != null ? HEADER_HEIGHT : ROW_HEIGHT;
                if (mouseY >= rowY && mouseY < rowY + rowHeight) {
                    if (row.header() != null) {
                        boolean all = row.members().stream().allMatch(selection::contains);
                        for (EntityType<?> type : row.members()) {
                            boolean on = selection.contains(type);
                            if (all == on) {
                                selection.toggle(type);
                            }
                        }
                    } else {
                        selection.toggle(row.type());
                    }
                    return true;
                }
                rowY += rowHeight;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScroll) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScroll) {
            draggingScroll = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** Maps the pointer position inside the track to a scroll offset (bar centred on the cursor). */
    private void scrollToMouse(double mouseY) {
        int content = contentHeight();
        int view = viewHeight();
        int maxScroll = Math.max(0, content - view);
        if (maxScroll <= 0) {
            scroll = 0;
            return;
        }
        int barHeight = Math.max(16, view * view / content);
        int travel = Math.max(1, view - barHeight);
        double fraction = (mouseY - listTop() - barHeight / 2.0) / travel;
        scroll = (int) Math.round(Math.max(0.0, Math.min(1.0, fraction)) * maxScroll);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, contentHeight() - viewHeight());
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (scrollY * ROW_HEIGHT)));
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
