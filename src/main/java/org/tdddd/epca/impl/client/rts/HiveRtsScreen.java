package org.tdddd.epca.impl.client.rts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;
import org.tdddd.epca.impl.client.command.HiveCommandClientData;
import org.tdddd.epca.impl.client.command.HiveCommandKeys;
import org.tdddd.epca.impl.events.ParasiteEvents;
import org.tdddd.epca.impl.network.ModNetwork;
import org.tdddd.epca.impl.network.packet.c2s.HiveCommandActionPacket;
import org.tdddd.epca.impl.overworld.data.command.HiveCommandHighlight;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * RTS 视角的输入与 HUD（不暂停游戏的 {@link Screen}）。
 *
 * <p>为什么是 {@code Screen}：世界照常渲染，相机由 {@code HiveRtsCameraMixin} 覆盖；
 * 而 {@code Minecraft#setScreen} 会 {@code releaseMouse}，于是玩家得到<b>正常可见的鼠标指针</b>，
 * 可以点选、框选、拖拽。{@code isPauseScreen() == false} 保证单人游戏里世界继续跑。</p>
 *
 * <h2>鼠标 / 键盘</h2>
 * <ul>
 *     <li><b>左键单击实体</b>：寄生体 -> 加入选中（服务端 {@code RTS_SELECT}）；其它生物 -> 攻击目标
 *     （{@code RTS_ATTACK}，追击与攻击交给寄生体自身 AI）；</li>
 *     <li><b>左键单击空地</b>：把选中的寄生体移动到该点（{@code RTS_MOVE}）；
 *     拖拽超过 {@link #DRAG_THRESHOLD} 像素就变成<b>框选</b>；</li>
 *     <li><b>按住 Shift</b>：框选 = 追加选择；单击空地 = 这次用“游荡”而不是当前 HUD 上的行为；</li>
 *     <li><b>按住 {@link HiveCommandKeys#ADD_ROUTE_POINT}</b> + 左键：在点击位置给当前编辑路线追加节点
 *     （复用现有路线库与“点连成线”，服务端仍是同一套 {@code ROUTE_ADD_POINT} 校验）；</li>
 *     <li><b>右键拖拽</b>：环绕旋转（yaw/pitch）；<b>滚轮</b>：缩放距离；<b>WASD/方向键</b>：平移观察中心；
 *     <b>Q/E</b>：上下平移；<b>中键</b>：清空选择；</li>
 *     <li><b>ESC</b>：退出 RTS；聊天键 / 命令键：正常打开聊天（关闭后 RTS 界面自动接回来）。</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public class HiveRtsScreen extends Screen {

    /** 超过这么多像素的拖拽算框选，否则算单击。 */
    private static final int DRAG_THRESHOLD = 4;

    private static final int COLOR_PANEL = 0xB00A0E12;
    private static final int COLOR_BORDER = 0xFF2FBF63;
    private static final int COLOR_TITLE = 0xFF7CFFB0;
    private static final int COLOR_TEXT = 0xFFD8F0E0;
    private static final int COLOR_HINT = 0xFF8FA89A;
    private static final int COLOR_WARN = 0xFFFFC15E;
    private static final int COLOR_SELECT_BOX = 0x333CFF88;
    private static final int COLOR_SELECT_BORDER = 0xFF3CFF88;

    private boolean dragging;
    private boolean rotating;
    private double dragStartX;
    private double dragStartY;
    private int dragButton;
    private boolean additiveDrag;

    private double lastMouseX;
    private double lastMouseY;
    /** 最近一次框选选中的数量（HUD 反馈 / 调试用）。 */
    private int lastBoxCount;

    public HiveRtsScreen() {
        super(Component.translatable("epca.hive_rts.hud.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 不画任何背景：世界要完整透出来。 */
    @Override
    public void renderBackground(GuiGraphics guiGraphics) {
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        drawHud(guiGraphics, mouseX, mouseY);
        drawDragRectangle(guiGraphics, mouseX, mouseY);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    // ------------------------------------------------------------------
    // 鼠标
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            rotating = true;
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            ModNetwork.sendToServer(HiveCommandActionPacket.clearSelection());
            lastBoxCount = 0;
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = true;
            dragStartX = mouseX;
            dragStartY = mouseY;
            dragButton = button;
            additiveDrag = Screen.hasShiftDown();
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (rotating && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            // 拖拽方向 = “抓住世界”的方向：向右拖，世界整体右移（视线偏西）
            HiveRtsClientState.addYaw((float) (mouseX - lastMouseX) * 0.32F);
            HiveRtsClientState.addPitch((float) (lastMouseY - mouseY) * 0.32F);
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            rotating = false;
            return true;
        }
        if (button == dragButton && dragging) {
            dragging = false;
            double dx = mouseX - dragStartX;
            double dy = mouseY - dragStartY;
            if (Math.abs(dx) < DRAG_THRESHOLD && Math.abs(dy) < DRAG_THRESHOLD) {
                handleSingleClick(mouseX, mouseY);
            } else {
                handleBoxSelect(dragStartX, dragStartY, mouseX, mouseY, additiveDrag);
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (scrollY != 0.0D) {
            HiveRtsClientState.zoom(scrollY > 0.0D ? 0.88D : 1.14D);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // 键
    // ------------------------------------------------------------------

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        Minecraft minecraft = Minecraft.getInstance();
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            HiveRtsClientState.exit();
            return true;
        }
        if (HiveCommandKeys.TOGGLE_RTS.matches(keyCode, scanCode)) {
            HiveRtsClientState.exit();
            return true;
        }
        if (HiveCommandKeys.TOGGLE_RTS_MOVE_MODE.matches(keyCode, scanCode)) {
            HiveRtsClientState.toggleWander();
            return true;
        }
        if (HiveCommandKeys.OPEN_MENU.matches(keyCode, scanCode)) {
            // 请求服务端回一份最新路线库并弹路线面板；面板关掉后本界面会自动接回来
            ModNetwork.sendToServer(HiveCommandActionPacket.open());
            return true;
        }
        // 聊天 / 命令照常可用（需求：不要禁用聊天）
        if (minecraft.options.keyChat.matches(keyCode, scanCode)) {
            minecraft.setScreen(new ChatScreen(""));
            return true;
        }
        if (minecraft.options.keyCommand.matches(keyCode, scanCode)) {
            minecraft.setScreen(new ChatScreen("/"));
            return true;
        }
        // 其它按键一律吞掉：避免在 RTS 里触发原版键位（背包、切换视角、丢弃物品……）
        return true;
    }

    @Override
    public void onClose() {
        // ESC / 关闭界面 = 退出 RTS（相机与输入随之恢复正常）
        HiveRtsClientState.exit();
    }

    // ------------------------------------------------------------------
    // 左键行为
    // ------------------------------------------------------------------

    /** 单击：巡逻键按住 -> 加路线节点；命中实体 -> 选中/攻击；空地 -> 移动。 */
    private void handleSingleClick(double mouseX, double mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        double guiW = minecraft.getWindow().getGuiScaledWidth();
        double guiH = minecraft.getWindow().getGuiScaledHeight();

        // 1) 按住“加路线节点”键：在点击位置追加节点（复用路线库，服务端负责去重/上限/跨维度校验）
        if (HiveCommandKeys.ADD_ROUTE_POINT.isDown()) {
            BlockPos pos = HiveRtsClientState.pickGround(mouseX, mouseY, guiW, guiH);
            if (pos != null) {
                ModNetwork.sendToServer(HiveCommandActionPacket.routeAddPoint("", pos));
            }
            return;
        }

        // 2) 命中实体
        Entity hit = HiveRtsClientState.pickEntity(mouseX, mouseY, guiW, guiH,
                entity -> entity instanceof LivingEntity && entity.isAlive());
        if (hit != null) {
            if (ParasiteEvents.isParasiteEntity(hit)) {
                // 寄生体：加入选择（走服务端校验的那套选中名单）
                ModNetwork.sendToServer(HiveCommandActionPacket.rtsSelect(new int[]{hit.getId()}, true));
                lastBoxCount = -1;
            } else {
                // 非寄生体：指定为攻击目标，追击/攻击由寄生体自身 AI 完成
                ModNetwork.sendToServer(HiveCommandActionPacket.rtsAttack(hit.getId()));
            }
            return;
        }

        // 3) 空地：移动
        BlockPos pos = HiveRtsClientState.pickGround(mouseX, mouseY, guiW, guiH);
        if (pos != null) {
            ModNetwork.sendToServer(HiveCommandActionPacket.rtsMove(pos, wanderOrder()));
        }
    }

    /**
     * 框选：屏幕矩形内的寄生体全部加入（Shift = 追加，否则整表替换）。
     *
     * <p>可选行为（需求里“可选”的那条）：如果矩形里<b>只有一个</b>非寄生体生物，就顺手把它当成
     * 攻击目标下达出去 —— 这就是“框住小兵 + 框住敌人 = 集火”的 RTS 习惯。
     * 攻击目标永远只可能是非寄生体（服务端还会再校验一遍）。</p>
     */
    private void handleBoxSelect(double x1, double y1, double x2, double y2, boolean additive) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        double guiW = minecraft.getWindow().getGuiScaledWidth();
        double guiH = minecraft.getWindow().getGuiScaledHeight();
        double[] scratch = new double[2];
        Vec3 anchor = HiveRtsClientState.anchor();
        // 服务端只接受“领巢者 64 格内的寄生体”，这里先过滤，避免玩家框到一堆看不见会被拒绝的目标
        double radiusSq = 64.0D * 64.0D;

        List<Integer> parasites = new ArrayList<>();
        List<Entity> enemies = new ArrayList<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == null || !entity.isAlive()) {
                continue;
            }
            if (!(entity instanceof LivingEntity)) {
                continue;
            }
            AABB box = entity.getBoundingBox();
            if (!HiveRtsClientState.intersectsScreenRect(box, x1, y1, x2, y2, guiW, guiH, scratch)) {
                continue;
            }
            if (ParasiteEvents.isParasiteEntity(entity)) {
                if (entity instanceof Mob mob && mob.position().distanceToSqr(anchor) <= radiusSq) {
                    parasites.add(entity.getId());
                }
            } else if (!(entity instanceof net.minecraft.world.entity.player.Player)) {
                enemies.add(entity);
            }
        }

        lastBoxCount = parasites.size();
        if (parasites.isEmpty()) {
            // 空框：不改动现有选择（避免手抖清空），也不下攻击指令
            return;
        }
        int[] ids = new int[parasites.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = parasites.get(i);
        }
        ModNetwork.sendToServer(HiveCommandActionPacket.rtsSelect(ids, additive));
        if (enemies.size() == 1) {
            ModNetwork.sendToServer(HiveCommandActionPacket.rtsAttack(enemies.get(0).getId()));
        }
    }

    /** 这次“移动”用游荡还是待机：HUD 上的开关，或临时按住 Shift。 */
    private boolean wanderOrder() {
        return HiveRtsClientState.wander() || Screen.hasShiftDown();
    }

    // ------------------------------------------------------------------
    // HUD
    // ------------------------------------------------------------------

    private void drawHud(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        UUID self = minecraft.player.getUUID();
        int selected = selectedCount(self);
        int panelW = 236;
        int panelH = 62;
        guiGraphics.fill(8, 8, 8 + panelW, 8 + panelH, COLOR_PANEL);
        guiGraphics.fill(8, 8, 8 + panelW, 9, COLOR_BORDER);
        guiGraphics.fill(8, 8 + panelH - 1, 8 + panelW, 8 + panelH, COLOR_BORDER);
        guiGraphics.fill(8, 8, 9, 8 + panelH, COLOR_BORDER);
        guiGraphics.fill(8 + panelW - 1, 8, 8 + panelW, 8 + panelH, COLOR_BORDER);

        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.title"),
                14, 14, COLOR_TITLE, false);
        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.selected", selected),
                14, 26, selected > 0 ? COLOR_TEXT : COLOR_HINT, false);
        Component modeLabel = Component.translatable(wanderOrder()
                ? "epca.hive_rts.hud.mode_wander" : "epca.hive_rts.hud.mode_hold");
        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.mode", modeLabel),
                14, 38, COLOR_TEXT, false);
        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.camera",
                        (int) Math.round(HiveRtsClientState.distance()),
                        (int) Math.round(HiveRtsClientState.pitch())),
                14, 50, COLOR_HINT, false);

        // 屏幕中心小十字：旋转/平移时给个参考点
        int cx = width / 2;
        int cy = height / 2;
        guiGraphics.fill(cx - 6, cy, cx + 7, cy + 1, 0x60FFFFFF);
        guiGraphics.fill(cx, cy - 6, cx + 1, cy + 7, 0x60FFFFFF);

        drawHints(guiGraphics);
    }

    private void drawHints(GuiGraphics guiGraphics) {
        int x = 10;
        int y = height - 44;
        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.help1"), x, y,
                COLOR_HINT, true);
        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.help2"), x, y + 11,
                COLOR_HINT, true);
        guiGraphics.drawString(font, Component.translatable("epca.hive_rts.hud.help3"), x, y + 22,
                COLOR_WARN, true);
    }

    private void drawDragRectangle(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!dragging) {
            return;
        }
        double dx = mouseX - dragStartX;
        double dy = mouseY - dragStartY;
        if (Math.abs(dx) < DRAG_THRESHOLD && Math.abs(dy) < DRAG_THRESHOLD) {
            return;
        }
        int x1 = (int) Math.min(dragStartX, mouseX);
        int x2 = (int) Math.max(dragStartX, mouseX);
        int y1 = (int) Math.min(dragStartY, mouseY);
        int y2 = (int) Math.max(dragStartY, mouseY);
        guiGraphics.fill(x1, y1, x2, y2, COLOR_SELECT_BOX);
        guiGraphics.fill(x1, y1, x2, y1 + 1, COLOR_SELECT_BORDER);
        guiGraphics.fill(x1, y2 - 1, x2, y2, COLOR_SELECT_BORDER);
        guiGraphics.fill(x1, y1, x1 + 1, y2, COLOR_SELECT_BORDER);
        guiGraphics.fill(x2 - 1, y1, x2, y2, COLOR_SELECT_BORDER);
    }

    /** 服务端同步回来的“我选中的寄生体”数量（选中集合以服务端为准，客户端只显示）。 */
    private int selectedCount(UUID self) {
        int count = 0;
        for (HiveCommandHighlight highlight : HiveCommandClientData.entries()) {
            if (self.equals(highlight.owner()) && highlight.selected()) {
                count++;
            }
        }
        return count;
    }

    /** 调试/未来扩展用：最近一次框选命中数（-1 = 上一次是点选）。 */
    public int lastBoxCount() {
        return lastBoxCount;
    }
}
