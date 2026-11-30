package org.tdddd.epca.impl.client.command;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;
import org.tdddd.epca.impl.client.rts.HiveRtsClientState;
import org.tdddd.epca.impl.network.ModNetwork;
import org.tdddd.epca.impl.network.packet.c2s.HiveCommandActionPacket;
import org.tdddd.epca.impl.overworld.data.command.HiveRoute;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * 「巡逻路线控制面板」：只负责<b>路线</b>（RTS 改版后其余功能全部移交给 RTS 视角的左键操作）。
 *
 * <p>保留的东西（需求 6）：</p>
 * <ul>
 *     <li><b>路线库</b>：列出服务端保存的所有路线（名称 / 节点数 / 绑定数 / 是否闭环），点击切换
 *     “正在编辑”的路线；可新建 / 重命名 / 删除。路线库是服务端权威数据，这里只发请求、只显示回传。</li>
 *     <li><b>节点编辑</b>：添加当前点 / 删除末点 / 清空路线 / 首尾相连开关；右侧是节点坐标列表，
 *     超过显示上限时给“还有 N 个节点”的提示。</li>
 *     <li><b>节点上限提示</b>：满 {@link HiveRoute#MAX_POINTS} 个节点时明确提示。</li>
 * </ul>
 *
 * <p>已被移除（改由 RTS 完成）：模式切换、攻击目标选择、准星选择寄生体、下达指令、取消指挥、
 * 附近寄生体列表 —— 这些全部变成 RTS 模式下的左键操作（移动 / 攻击 / 框选）。</p>
 *
 * <p>界面只发 C2S 请求、只读服务端同步回来的状态。RTS 内外都可以用“打开菜单”键打开；
 * 从 RTS 里打开时，关掉本面板会自动回到 RTS 界面（{@code HiveRtsClientState} 的 tick 兜底）。</p>
 */
@OnlyIn(Dist.CLIENT)
public class HiveCommandScreen extends Screen {

    private static final int PANEL_W = 424;
    private static final int PANEL_H = 276;

    private static final int LIST_X = 12;
    private static final int LIST_W = 196;
    private static final int ROUTE_ROWS = 8;
    private static final int ROW_HEIGHT = 16;
    private static final int LIST_TOP = 46;

    private static final int RX = 220;
    private static final int RW = 192;
    private static final int POINT_ROWS = 10;

    private static final int PANEL_FILL = 0xE0100618;
    private static final int PANEL_BORDER = 0xFF5A2A7A;
    private static final int COLOR_TITLE = 0xFFE9C7FF;
    private static final int COLOR_SECTION = 0xFFCC66FF;
    private static final int COLOR_TEXT = 0xFFE0D0F0;
    private static final int COLOR_HINT = 0xFF9A8AA8;
    private static final int COLOR_EDITING = 0xFFD39BFF;
    private static final int COLOR_WARN = 0xFFFFAA55;
    private static final int COLOR_OK = 0xFF7CFFB0;
    private static final int COLOR_BUTTON = 0xFF2A1236;
    private static final int COLOR_BUTTON_HOVER = 0xFF3E1B52;
    private static final int COLOR_BUTTON_ACTIVE = 0xFF5A2A7A;
    private static final int COLOR_BUTTON_OFF = 0xFF1E0A2A;
    private static final int COLOR_BUTTON_BORDER = 0xFF6A3A8A;
    private static final int COLOR_BUTTON_BORDER_ACTIVE = 0xFFB060E0;
    private static final int COLOR_BUTTON_TEXT_OFF = 0xFF7A6A88;

    private static final int MESSAGE_TICKS = 90;
    /** 与服务端 HiveCommandManager.MAX_ROUTES 保持一致（客户端不引用服务端类）。 */
    private static final int MAX_ROUTES = 32;

    private final List<PaintButton> buttons = new ArrayList<>();

    private int left;
    private int top;
    private int routeScroll;

    private boolean renaming;
    @Nullable
    private EditBox nameBox;

    @Nullable
    private Component message;
    private boolean messageWarning;
    private int messageTicks;

    public HiveCommandScreen() {
        super(Component.translatable("epca.hive_command_gui.title"));
    }

    @Override
    protected void init() {
        super.init();
        left = Math.max(2, (width - PANEL_W) / 2);
        top = Math.max(2, (height - PANEL_H) / 2);
        // 尺寸变化会重建控件：直接取消重命名，避免留下孤立的输入框状态
        renaming = false;
        nameBox = null;
        buildButtons();
        syncRouteScroll();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (messageTicks > 0 && --messageTicks == 0) {
            message = null;
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics) {
        guiGraphics.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        syncRouteScroll();
        drawPanel(guiGraphics);
        drawHeader(guiGraphics);
        drawRouteLibrary(guiGraphics, mouseX, mouseY);
        drawPointsColumn(guiGraphics);
        if (renaming) {
            drawRenameOverlay(guiGraphics);
        }
        for (PaintButton button : buttons) {
            button.render(guiGraphics, mouseX, mouseY);
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (PaintButton widget : buttons) {
                if (widget.clicked(mouseX, mouseY)) {
                    widget.action.run();
                    return true;
                }
            }
            if (!renaming) {
                int routeIndex = routeRowAt(mouseX, mouseY);
                if (routeIndex >= 0) {
                    HiveRoute route = routeAt(routeIndex);
                    if (route != null) {
                        ModNetwork.sendToServer(HiveCommandActionPacket.routeSelect(route.id()));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (isInside(mouseX, mouseY, left + LIST_X, top + LIST_TOP - 2,
                LIST_W, ROUTE_ROWS * ROW_HEIGHT + 4)) {
            int max = Math.max(0, HiveCommandClientData.routes().size() - ROUTE_ROWS);
            int next = Math.max(0, Math.min(max, routeScroll + (scrollY > 0 ? -1 : 1)));
            if (next != routeScroll) {
                routeScroll = next;
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (renaming) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                finishRename(true);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                finishRename(false);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ------------------------------------------------------------------
    // 布局 / 绘制
    // ------------------------------------------------------------------

    /** 只保留路线相关的按钮：路线库三件套 + 节点四件套（重命名时只留确定/取消）。 */
    private void buildButtons() {
        buttons.clear();
        if (renaming) {
            // 重命名浮层期间只保留确认/取消，其它按钮先隐身，避免点到浮层底下的东西
            buttons.add(new PaintButton(left + 118, top + 162, 86, 18,
                    () -> Component.translatable("epca.hive_command_gui.rename.confirm"),
                    () -> true, () -> false, () -> finishRename(true)));
            buttons.add(new PaintButton(left + 208, top + 162, 86, 18,
                    () -> Component.translatable("epca.hive_command_gui.rename.cancel"),
                    () -> true, () -> false, () -> finishRename(false)));
            return;
        }
        int lx = left + LIST_X;

        // 路线库：新建 / 重命名 / 删除
        buttons.add(new PaintButton(lx, top + 182, 62, 18,
                () -> Component.translatable("epca.hive_command_gui.route.new"),
                () -> true, () -> false, this::createRoute));
        buttons.add(new PaintButton(lx + 66, top + 182, 62, 18,
                () -> Component.translatable("epca.hive_command_gui.route.rename"),
                () -> editingRoute() != null, () -> false, this::startRename));
        buttons.add(new PaintButton(lx + 132, top + 182, 62, 18,
                () -> Component.translatable("epca.hive_command_gui.route.delete"),
                () -> editingRoute() != null, () -> false, this::deleteRoute));

        // 节点：添加 / 删除末点 / 清空 / 首尾相连（2x2）
        int rx = left + RX;
        buttons.add(new PaintButton(rx, top + 168, 92, 18,
                () -> Component.translatable("epca.hive_command_gui.route.add"),
                this::canAddPoint, () -> false, this::addRoutePoint));
        buttons.add(new PaintButton(rx + 98, top + 168, 92, 18,
                () -> Component.translatable("epca.hive_command_gui.route.remove"),
                () -> editingRoute() != null && !editingRoute().points().isEmpty(),
                () -> false, this::removeRoutePoint));
        buttons.add(new PaintButton(rx, top + 190, 92, 18,
                () -> Component.translatable("epca.hive_command_gui.route.clear"),
                () -> editingRoute() != null && !editingRoute().points().isEmpty(),
                () -> false, this::clearRoute));
        buttons.add(new PaintButton(rx + 98, top + 190, 92, 18,
                () -> Component.translatable(isEditingClosed()
                        ? "epca.hive_command_gui.route.closed_on" : "epca.hive_command_gui.route.closed_off"),
                () -> editingRoute() != null && editingRoute().points().size() > 2,
                this::isEditingClosed, this::toggleClosed));

        // 重命名浮层
    }

    private void drawPanel(GuiGraphics guiGraphics) {
        guiGraphics.fill(left, top, left + PANEL_W, top + PANEL_H, PANEL_FILL);
        guiGraphics.fill(left, top, left + PANEL_W, top + 1, PANEL_BORDER);
        guiGraphics.fill(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, PANEL_BORDER);
        guiGraphics.fill(left, top, left + 1, top + PANEL_H, PANEL_BORDER);
        guiGraphics.fill(left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, PANEL_BORDER);
        // 中缝
        guiGraphics.fill(left + 210, top + 26, left + 211, top + PANEL_H - 8, 0x805A2A7A);
    }

    private void drawHeader(GuiGraphics guiGraphics) {
        Component title = Component.translatable("epca.hive_command_gui.title_routes");
        guiGraphics.drawString(font, title, left + (PANEL_W - font.width(title)) / 2, top + 10,
                COLOR_TITLE, false);
    }

    private void drawRouteLibrary(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        List<HiveRoute> routes = HiveCommandClientData.routes();
        Component label = Component.translatable("epca.hive_command_gui.routes", routes.size());
        guiGraphics.drawString(font, label, left + LIST_X, top + 30, COLOR_SECTION, false);
        if (routes.size() > ROUTE_ROWS) {
            Component scroll = Component.translatable("epca.hive_command_gui.route.scroll");
            guiGraphics.drawString(font, scroll, left + LIST_X + LIST_W - font.width(scroll),
                    top + 30, COLOR_HINT, false);
        }
        if (routes.isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("epca.hive_command_gui.route.empty"),
                    left + LIST_X + 2, top + LIST_TOP, COLOR_HINT, false);
        } else {
            String editingId = editingRouteId();
            for (int row = 0; row < ROUTE_ROWS; row++) {
                int index = routeScroll + row;
                if (index >= routes.size()) {
                    break;
                }
                HiveRoute route = routes.get(index);
                int rowY = top + LIST_TOP + row * ROW_HEIGHT;
                boolean editing = route.id().equals(editingId);
                boolean hovered = isInside(mouseX, mouseY, left + LIST_X, rowY - 2, LIST_W, ROW_HEIGHT - 1);
                if (editing) {
                    guiGraphics.fill(left + LIST_X, rowY - 2, left + LIST_X + LIST_W, rowY + 12, 0x604A1E6E);
                } else if (hovered) {
                    guiGraphics.fill(left + LIST_X, rowY - 2, left + LIST_X + LIST_W, rowY + 12, 0x20FFFFFF);
                }
                String name = routeLabel(route, index);
                String closedTag = route.closed()
                        ? Component.translatable("epca.hive_command_gui.route.closed_tag").getString() : "";
                Component line = Component.translatable("epca.hive_command_gui.route.row",
                        editing ? "> " : "  ", trimToWidth(name, 84), route.size(),
                        HiveCommandClientData.bindCount(route.id()), closedTag);
                guiGraphics.drawString(font, trimToWidth(line.getString(), LIST_W - 4), left + LIST_X + 2,
                        rowY, editing ? COLOR_EDITING : COLOR_TEXT, false);
            }
        }

        if (message != null && messageTicks > 0) {
            guiGraphics.drawString(font, message, left + LIST_X, top + 206,
                    messageWarning ? COLOR_WARN : COLOR_OK, false);
        }
        Component hint = Component.translatable("epca.hive_command_gui.hint.routes");
        guiGraphics.drawWordWrap(font, hint, left + LIST_X, top + 220, LIST_W, COLOR_HINT);
    }

    /** 右列：编辑中路线的名字 + 节点坐标列表 + 节点上限提示。 */
    private void drawPointsColumn(GuiGraphics guiGraphics) {
        int rx = left + RX;
        HiveRoute editing = editingRoute();
        Component routeLabel = Component.translatable("epca.hive_command_gui.route.points",
                editing == null ? 0 : editing.points().size(), HiveRoute.MAX_POINTS);
        guiGraphics.drawString(font, routeLabel, rx, top + 30, COLOR_SECTION, false);
        if (editing != null) {
            String name = routeLabel(editing, Math.max(0, indexOfRoute(editing.id())));
            Component editingLabel = Component.translatable("epca.hive_command_gui.route.editing",
                    trimToWidth(name, 78));
            guiGraphics.drawString(font, editingLabel,
                    rx + RW - font.width(editingLabel), top + 30, COLOR_EDITING, false);
        } else {
            Component none = Component.translatable("epca.hive_command_gui.route.none_selected");
            guiGraphics.drawString(font, none, rx + RW - font.width(none), top + 30, COLOR_HINT, false);
        }

        if (editing == null || editing.points().isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("epca.hive_command_gui.route.empty_points"),
                    rx, top + 46, COLOR_HINT, false);
            return;
        }

        List<BlockPos> points = editing.points();
        int shown = Math.min(points.size(), POINT_ROWS);
        for (int i = 0; i < shown; i++) {
            BlockPos pos = points.get(i);
            String text = "#" + (i + 1) + "  " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
            guiGraphics.drawString(font, text, rx, top + 46 + i * 11, COLOR_TEXT, false);
        }
        if (points.size() > shown) {
            guiGraphics.drawString(font,
                    Component.translatable("epca.hive_command_gui.route.more", points.size() - shown),
                    rx, top + 46 + shown * 11, COLOR_HINT, false);
        }
        if (points.size() >= HiveRoute.MAX_POINTS) {
            guiGraphics.drawString(font,
                    Component.translatable("epca.hive_command_gui.route.point_full", HiveRoute.MAX_POINTS),
                    rx, top + 148, COLOR_WARN, false);
        } else if (editing.points().size() < 2) {
            guiGraphics.drawString(font,
                    Component.translatable("epca.hive_command_gui.hint.route_short"),
                    rx, top + 148, COLOR_WARN, false);
        }
    }

    private void drawRenameOverlay(GuiGraphics guiGraphics) {
        int x = left + 108;
        int y = top + 122;
        guiGraphics.fill(x, y, x + 208, y + 68, 0xF0140620);
        guiGraphics.fill(x, y, x + 208, y + 1, COLOR_BUTTON_BORDER_ACTIVE);
        guiGraphics.fill(x, y + 69, x + 208, y + 70, COLOR_BUTTON_BORDER_ACTIVE);
        guiGraphics.fill(x, y, x + 1, y + 70, COLOR_BUTTON_BORDER_ACTIVE);
        guiGraphics.fill(x + 207, y, x + 208, y + 70, COLOR_BUTTON_BORDER_ACTIVE);
        guiGraphics.drawString(font, Component.translatable("epca.hive_command_gui.rename.title"),
                x + 10, y + 8, COLOR_TITLE, false);
        // 输入框本身由 super.render() 统一绘制（它是通过 addRenderableWidget 注册的）
    }

    // ------------------------------------------------------------------
    // 交互：路线库
    // ------------------------------------------------------------------

    private void createRoute() {
        if (HiveCommandClientData.routes().size() >= MAX_ROUTES) {
            postMessage(true, Component.translatable("epca.hive_command_gui.route.limit", MAX_ROUTES));
            return;
        }
        ModNetwork.sendToServer(HiveCommandActionPacket.routeCreate());
        // 新路线追加在末尾：把列表滚到能看见它
        routeScroll = Math.max(0, HiveCommandClientData.routes().size() + 1 - ROUTE_ROWS);
        postMessage(false, Component.translatable("epca.hive_command_gui.route.created"));
    }

    private void startRename() {
        HiveRoute route = editingRoute();
        if (route == null) {
            return;
        }
        renaming = true;
        nameBox = new EditBox(font, left + 118, top + 140, 184, 18,
                Component.translatable("epca.hive_command_gui.rename.title"));
        nameBox.setMaxLength(HiveRoute.MAX_NAME_LENGTH);
        nameBox.setValue(route.name());
        nameBox.setFocused(true);
        addRenderableWidget(nameBox);
        buildButtons();
    }

    private void finishRename(boolean apply) {
        String value = nameBox == null ? "" : nameBox.getValue().trim();
        String routeId = editingRouteId();
        renaming = false;
        if (nameBox != null) {
            removeWidget(nameBox);
            nameBox = null;
            setFocused(null);
        }
        buildButtons();
        if (apply && routeId != null) {
            ModNetwork.sendToServer(HiveCommandActionPacket.routeRename(routeId, value));
            postMessage(false, Component.translatable("epca.hive_command_gui.route.renamed"));
        }
    }

    private void deleteRoute() {
        String routeId = editingRouteId();
        if (routeId == null) {
            return;
        }
        ModNetwork.sendToServer(HiveCommandActionPacket.routeDelete(routeId));
        postMessage(false, Component.translatable("epca.hive_command_gui.route.deleted"));
    }

    // ------------------------------------------------------------------
    // 交互：编辑中的路线节点
    // ------------------------------------------------------------------

    private boolean canAddPoint() {
        HiveRoute route = editingRoute();
        return route == null || route.points().size() < HiveRoute.MAX_POINTS;
    }

    /**
     * 添加节点：RTS 模式下取“屏幕正中央对应的地面点”（相机脱体时准星射线没有意义），
     * 普通模式下仍取准星落点。
     */
    private void addRoutePoint() {
        BlockPos pos = HiveRtsClientState.isActive()
                ? HiveRtsClientState.centerGroundPoint()
                : HiveCommandClientInput.aimPoint();
        if (pos == null) {
            return;
        }
        HiveRoute route = editingRoute();
        if (route != null) {
            if (route.points().size() >= HiveRoute.MAX_POINTS) {
                postMessage(true, Component.translatable("epca.hive_command_gui.route.point_full",
                        HiveRoute.MAX_POINTS));
                return;
            }
            double distance = route.distanceToLast(pos);
            if (distance < HiveRoute.MIN_POINT_GAP) {
                // 不再“静默忽略”，而是明确告诉玩家为什么加不上
                postMessage(true, Component.translatable("epca.hive_command_gui.route.too_close",
                        String.format("%.1f", distance)));
                return;
            }
        }
        String routeId = route == null ? "" : route.id();
        ModNetwork.sendToServer(HiveCommandActionPacket.routeAddPoint(routeId, pos));
    }

    private void removeRoutePoint() {
        String routeId = editingRouteId();
        if (routeId == null) {
            return;
        }
        ModNetwork.sendToServer(HiveCommandActionPacket.routeRemoveLast(routeId));
    }

    private void clearRoute() {
        String routeId = editingRouteId();
        if (routeId == null) {
            return;
        }
        ModNetwork.sendToServer(HiveCommandActionPacket.routeClear(routeId));
    }

    private void toggleClosed() {
        String routeId = editingRouteId();
        if (routeId == null) {
            return;
        }
        ModNetwork.sendToServer(HiveCommandActionPacket.routeToggleClosed(routeId));
    }

    // ------------------------------------------------------------------
    // 数据
    // ------------------------------------------------------------------

    private void syncRouteScroll() {
        List<HiveRoute> routes = HiveCommandClientData.routes();
        int max = Math.max(0, routes.size() - ROUTE_ROWS);
        routeScroll = Math.max(0, Math.min(routeScroll, max));
        String editingId = editingRouteId();
        if (editingId == null) {
            return;
        }
        int index = indexOfRoute(editingId);
        if (index < 0) {
            return;
        }
        if (index < routeScroll) {
            routeScroll = index;
        } else if (index >= routeScroll + ROUTE_ROWS) {
            routeScroll = Math.min(index - ROUTE_ROWS + 1, max);
        }
    }

    @Nullable
    private HiveRoute editingRoute() {
        return HiveCommandClientData.editingRoute(selfId());
    }

    @Nullable
    private String editingRouteId() {
        return HiveCommandClientData.editingRouteId(selfId());
    }

    private boolean isEditingClosed() {
        HiveRoute route = editingRoute();
        return route != null && route.closed();
    }

    private int indexOfRoute(String routeId) {
        List<HiveRoute> routes = HiveCommandClientData.routes();
        for (int i = 0; i < routes.size(); i++) {
            if (routes.get(i).id().equals(routeId)) {
                return i;
            }
        }
        return -1;
    }

    @Nullable
    private HiveRoute routeAt(int index) {
        List<HiveRoute> routes = HiveCommandClientData.routes();
        return index >= 0 && index < routes.size() ? routes.get(index) : null;
    }

    /** 鼠标在路线库列表里的第几行（没命中返回 -1）。 */
    private int routeRowAt(double mouseX, double mouseY) {
        for (int row = 0; row < ROUTE_ROWS; row++) {
            int rowY = top + LIST_TOP + row * ROW_HEIGHT;
            if (isInside(mouseX, mouseY, left + LIST_X, rowY - 2, LIST_W, ROW_HEIGHT - 1)) {
                return routeScroll + row;
            }
        }
        return -1;
    }

    private String routeLabel(HiveRoute route, int index) {
        if (!route.name().isEmpty()) {
            return route.name();
        }
        return Component.translatable("epca.hive_command_gui.route.default_name", index + 1).getString();
    }

    private void postMessage(boolean warning, Component text) {
        message = text;
        messageWarning = warning;
        messageTicks = MESSAGE_TICKS;
    }

    private UUID selfId() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null ? null : minecraft.player.getUUID();
    }

    private String trimToWidth(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String trimmed = text;
        while (trimmed.length() > 1 && font.width(trimmed + "...") > maxWidth) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "...";
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    // ------------------------------------------------------------------
    // 自绘按钮
    // ------------------------------------------------------------------

    private final class PaintButton {
        private final int x;
        private final int y;
        private final int w;
        private final int h;
        private final Supplier<Component> label;
        private final Supplier<Boolean> enabled;
        private final Supplier<Boolean> active;
        private final Runnable action;

        private PaintButton(int x, int y, int w, int h, Supplier<Component> label,
                            Supplier<Boolean> enabled, Supplier<Boolean> active, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.enabled = enabled;
            this.active = active;
            this.action = action;
        }

        private void render(GuiGraphics guiGraphics, int mouseX, int mouseY) {
            boolean on = enabled.get();
            boolean hovered = on && isInside(mouseX, mouseY, x, y, w, h);
            boolean lit = active.get();
            int fill = !on ? COLOR_BUTTON_OFF
                    : lit ? COLOR_BUTTON_ACTIVE
                    : hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON;
            int border = !on ? 0xFF4A2A5A : lit ? COLOR_BUTTON_BORDER_ACTIVE : COLOR_BUTTON_BORDER;
            guiGraphics.fill(x, y, x + w, y + h, fill);
            guiGraphics.fill(x, y, x + w, y + 1, border);
            guiGraphics.fill(x, y + h - 1, x + w, y + h, border);
            guiGraphics.fill(x, y, x + 1, y + h, border);
            guiGraphics.fill(x + w - 1, y, x + w, y + h, border);
            Component text = label.get();
            int color = on ? (lit ? COLOR_TITLE : COLOR_TEXT) : COLOR_BUTTON_TEXT_OFF;
            guiGraphics.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, color);
        }

        private boolean clicked(double mouseX, double mouseY) {
            return enabled.get() && isInside(mouseX, mouseY, x, y, w, h);
        }
    }
}
