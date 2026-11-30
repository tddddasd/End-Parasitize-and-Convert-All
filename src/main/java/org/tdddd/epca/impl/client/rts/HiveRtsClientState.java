package org.tdddd.epca.impl.client.rts;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.tdddd.epca.impl.client.command.HiveCommandClientData;
import org.tdddd.epca.impl.client.command.HiveCommandKeys;
import org.tdddd.epca.impl.epca;
import org.tdddd.epca.impl.overworld.data.HiveLeaderClientCache;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * RTS 领巢者视角的客户端状态机：<b>相机参数 + 本体冻结 + 屏幕投影/拾取</b>。
 *
 * <p>设计取舍（为什么这样做）：</p>
 * <ul>
 *     <li><b>本体位置不动</b>：只靠 {@code MovementInputUpdateEvent} 把玩家的移动输入全部清零
 *     （原版 {@code KeyboardInput} 是直接轮询 GLFW 按键的，光靠“开着界面”并不能阻止走路）。
 *     <b>不做位置锚定</b>：RTS 期间不再每拍 {@code setPos}/清速度/归零 {@code fallDistance}，
 *     避免与击退、载具、传送等外部位移打架；本体靠"没有移动输入"自然停在原地。</li>
 *     <li><b>相机脱体</b>：真正的相机覆盖在 {@code HiveRtsCameraMixin}（{@code Camera#setup} 的 TAIL），
 *     这里只负责算出“相机应该在哪、朝哪看”。环绕中心 {@code center} 与世界坐标解耦，
 *     WASD 平移的是 {@code center}，鼠标右键拖拽改 {@code yaw/pitch}，滚轮改 {@code distance}。</li>
 *     <li><b>屏幕投影</b>：不依赖 {@code GameRenderer} 的私有投影矩阵，直接用
 *     “相机基向量 + 垂直 FOV + 画面宽高比”把世界点换算到 GUI 坐标，
 *     点选与框选共用同一套 {@link #project}，因此两者永远一致。</li>
 *     <li><b>指针可见</b>：{@link HiveRtsScreen} 是一个 {@code isPauseScreen() == false} 的界面，
 *     打开界面时 {@code Minecraft#setScreen} 会 releaseMouse，玩家拿到正常鼠标指针；
 *     世界照常渲染，相机覆盖照常生效。</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = epca.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HiveRtsClientState {

    /** 俯仰角下限（度）：接近平视，再低就看不到地面了。 */
    public static final float PITCH_MIN = 12.0F;
    /** 俯仰角上限（度）：接近垂直俯视，留 2° 免得基向量退化。 */
    public static final float PITCH_MAX = 88.0F;
    /** 相机距离范围（格）。 */
    public static final double DISTANCE_MIN = 6.0D;
    public static final double DISTANCE_MAX = 96.0D;
    /** 环绕中心允许离开本体的最大水平距离（格）：和“服务端 64 格选择半径”配合，别让镜头飞太远。 */
    public static final double PAN_RADIUS = 40.0D;
    /** 环绕中心允许离开本体的最大垂直距离（格）。 */
    public static final double PAN_VERTICAL = 32.0D;
    /** 拾取射线的最大长度（格）。 */
    private static final double PICK_RANGE = 256.0D;

    private static boolean active;
    @Nullable
    private static ClientLevel activeLevel;

    /** 本体锚点（进入 RTS 时的位置，全程不变）。 */
    private static double anchorX;
    private static double anchorY;
    private static double anchorZ;
    /** 相机环绕中心（WASD 平移它）。 */
    private static double centerX;
    private static double centerY;
    private static double centerZ;
    /** 相机环绕角与距离。 */
    private static float yaw;
    private static float pitch = 55.0F;
    private static double distance = 22.0D;
    /** 移动后行为：false = 待机（默认），true = 游荡。HUD 会显示，{@link HiveCommandKeys#TOGGLE_RTS_MOVE_MODE} 切换。 */
    private static boolean wander;

    private HiveRtsClientState() {
    }

    // ------------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------------

    public static boolean isActive() {
        return active;
    }

    /** 移动后行为：true = 游荡，false = 待机。 */
    public static boolean wander() {
        return wander;
    }

    public static void toggleWander() {
        wander = !wander;
    }

    public static double distance() {
        return distance;
    }

    public static float yaw() {
        return yaw;
    }

    public static float pitch() {
        return pitch;
    }

    public static void addYaw(float delta) {
        yaw += delta;
        yaw = (float) ((yaw % 360.0F + 360.0F) % 360.0F);
    }

    public static void addPitch(float delta) {
        pitch = Math.max(PITCH_MIN, Math.min(PITCH_MAX, pitch + delta));
    }

    public static void zoom(double factor) {
        distance = Math.max(DISTANCE_MIN, Math.min(DISTANCE_MAX, distance * factor));
    }

    /** 本体锚点（绿线/归属判断用）。 */
    public static Vec3 anchor() {
        return new Vec3(anchorX, anchorY, anchorZ);
    }

    /** 相机环绕中心。 */
    public static Vec3 center() {
        return new Vec3(centerX, centerY, centerZ);
    }

    /** 相机看向的方向（单位向量；相机位置 = center - 方向 * distance）。 */
    public static Vec3 lookDirection() {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double cosPitch = Math.cos(pitchRad);
        return new Vec3(-Math.sin(yawRad) * cosPitch, -Math.sin(pitchRad), Math.cos(yawRad) * cosPitch);
    }

    /** 相机位置。 */
    public static Vec3 cameraPosition() {
        return center().subtract(lookDirection().scale(distance));
    }

    /** 屏幕右方向（水平，和原版相机基向量同向）。 */
    public static Vec3 rightVector() {
        Vec3 forward = lookDirection();
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    /** 屏幕上方向。 */
    public static Vec3 upVector() {
        return rightVector().cross(lookDirection()).normalize();
    }

    // ------------------------------------------------------------------
    // 进入 / 退出
    // ------------------------------------------------------------------

    /** 领巢者身份判定：名单缓存或“收到过指挥同步包”（后者不依赖登录时序，和渲染器同一套判据）。 */
    public static boolean isLocalPlayerLeader() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && (HiveLeaderClientCache.isHiveLeader(player.getUUID())
                || HiveCommandClientData.hasReceivedSync());
    }

    public static void toggle() {
        if (active) {
            exit();
        } else {
            enter();
        }
    }

    /** 进入 RTS：记录锚点与相机初值，然后打开不暂停的 {@link HiveRtsScreen} 接管输入。 */
    public static void enter() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        if (!isLocalPlayerLeader()) {
            // 非领巢者：只给一条 actionbar 提示，不进入模式（需求允许“或直接无效果”）
            player.displayClientMessage(Component.translatable("epca.hive_rts.msg.only_leader"), true);
            return;
        }
        activeLevel = minecraft.level;
        active = true;
        anchorX = player.getX();
        anchorY = player.getY();
        anchorZ = player.getZ();
        centerX = anchorX;
        centerY = anchorY;
        centerZ = anchorZ;
        yaw = player.getYRot();
        pitch = 55.0F;
        distance = 22.0D;
        wander = false;
        minecraft.setScreen(new HiveRtsScreen());
    }

    /** 退出 RTS：关掉 RTS 界面、清状态；相机下一帧由原版 {@code Camera#setup} 正常算。 */
    public static void exit() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean hadScreen = minecraft.screen instanceof HiveRtsScreen;
        active = false;
        activeLevel = null;
        if (hadScreen) {
            minecraft.setScreen(null);
        }
    }

    /** 换维度 / 死亡 / 退出世界都必须自动退出 RTS（需求 2）。 */
    public static void exitIfInvalid(Minecraft minecraft) {
        if (!active) {
            return;
        }
        LocalPlayer player = minecraft.player;
        if (minecraft.level == null || player == null || minecraft.level != activeLevel
                || player.isDeadOrDying() || !player.isAlive()) {
            exit();
        }
    }

    // ------------------------------------------------------------------
    // tick：冻结本体 / 平移镜头 / 自动退出
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!active) {
            // 只在“没有界面”时响应开启键，避免和聊天/背包抢键
            if (minecraft.level != null && minecraft.player != null && minecraft.screen == null
                    && HiveCommandKeys.TOGGLE_RTS.consumeClick()) {
                enter();
            }
            return;
        }
        exitIfInvalid(minecraft);
        if (!active) {
            return;
        }
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        panCamera();
        // 聊天/路线面板关闭后界面会变回 null：把 RTS 界面接回来，否则鼠标指针和点击就没了
        if (minecraft.screen == null) {
            minecraft.setScreen(new HiveRtsScreen());
        }
    }


    /** 屏蔽移动输入：原版 KeyboardInput 直接轮询按键，界面打开并不会阻止走路，必须在这里清零。 */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!active || event == null) {
            return;
        }
        Player player = event.getEntity();
        if (player == null || player != Minecraft.getInstance().player) {
            return;
        }
        event.getInput().up = false;
        event.getInput().down = false;
        event.getInput().left = false;
        event.getInput().right = false;
        event.getInput().jumping = false;
        event.getInput().shiftKeyDown = false;
        event.getInput().forwardImpulse = 0.0F;
        event.getInput().leftImpulse = 0.0F;
    }

    /** WASD / 方向键平移环绕中心（键位直接轮询，界面打开时 KeyMapping 的点击会被吞掉）。 */
    private static void panCamera() {
        Minecraft minecraft = Minecraft.getInstance();
        long window = minecraft.getWindow().getWindow();
        boolean fast = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
        double speed = Math.max(0.30D, distance * 0.032D) * (fast ? 2.4D : 1.0D);

        double forwardInput = 0.0D;
        double rightInput = 0.0D;
        double verticalInput = 0.0D;
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_W)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_UP)) {
            forwardInput += 1.0D;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_S)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_DOWN)) {
            forwardInput -= 1.0D;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_D)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT)) {
            rightInput += 1.0D;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_A)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT)) {
            rightInput -= 1.0D;
        }
        // Q/E：镜头上下平移（Y 轴），方便看多层地形
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_Q)) {
            verticalInput += 1.0D;
        }
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_E)) {
            verticalInput -= 1.0D;
        }
        if (forwardInput == 0.0D && rightInput == 0.0D && verticalInput == 0.0D) {
            return;
        }
        Vec3 forward = lookDirection();
        Vec3 horizontalForward = new Vec3(forward.x, 0.0D, forward.z);
        horizontalForward = horizontalForward.lengthSqr() < 1.0E-6D
                ? new Vec3(0.0D, 0.0D, 1.0D) : horizontalForward.normalize();
        Vec3 right = rightVector();
        Vec3 delta = horizontalForward.scale(forwardInput * speed).add(right.scale(rightInput * speed));

        centerX = clamp(centerX + delta.x, anchorX - PAN_RADIUS, anchorX + PAN_RADIUS);
        centerZ = clamp(centerZ + delta.z, anchorZ - PAN_RADIUS, anchorZ + PAN_RADIUS);
        centerY = clamp(centerY + verticalInput * speed, anchorY - PAN_VERTICAL, anchorY + PAN_VERTICAL);
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    // ------------------------------------------------------------------
    // 屏幕投影 / 拾取
    // ------------------------------------------------------------------

    /**
     * 把世界坐标投影到 GUI 坐标（与 {@code Screen} 的鼠标坐标同一坐标系）。
     *
     * @param world 世界坐标
     * @param out   输出 [screenX, screenY]
     * @return false = 点在相机背后（不可投影）
     */
    public static boolean project(Vec3 world, double[] out) {
        Vec3 camera = cameraPosition();
        Vec3 forward = lookDirection();
        Vec3 right = rightVector();
        Vec3 up = upVector();
        Vec3 rel = world.subtract(camera);
        double depth = rel.dot(forward);
        if (depth <= 0.05D) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        double guiW = minecraft.getWindow().getGuiScaledWidth();
        double guiH = minecraft.getWindow().getGuiScaledHeight();
        if (guiW <= 0.0D || guiH <= 0.0D) {
            return false;
        }
        double tanY = tanHalfFovY();
        double tanX = tanY * aspect();
        double ndcX = rel.dot(right) / depth / tanX;
        double ndcY = rel.dot(up) / depth / tanY;
        out[0] = (ndcX + 1.0D) * 0.5D * guiW;
        out[1] = (1.0D - ndcY) * 0.5D * guiH;
        return true;
    }

    /** 垂直半 FOV 的正切（读“视角”设置；RTS 里本体被冻结，冲刺/拉弓等 FOV 修饰不会触发）。 */
    private static double tanHalfFovY() {
        int fov = Minecraft.getInstance().options.fov().get();
        return Math.tan(Math.toRadians(fov) * 0.5D);
    }

    /** 画面宽高比：用真实帧缓冲尺寸，避免 GUI 缩放的取整误差影响拾取精度。 */
    private static double aspect() {
        Minecraft minecraft = Minecraft.getInstance();
        int width = Math.max(1, minecraft.getWindow().getWidth());
        int height = Math.max(1, minecraft.getWindow().getHeight());
        return (double) width / (double) height;
    }

    /** 鼠标位置（GUI 坐标）-> 世界射线方向（单位向量）。 */
    public static Vec3 screenDirection(double mouseX, double mouseY, double guiW, double guiH) {
        if (guiW <= 0.0D || guiH <= 0.0D) {
            return lookDirection();
        }
        double tanY = tanHalfFovY();
        double tanX = tanY * aspect();
        double ndcX = 2.0D * (mouseX / guiW) - 1.0D;
        double ndcY = 1.0D - 2.0D * (mouseY / guiH);
        Vec3 direction = lookDirection()
                .add(rightVector().scale(ndcX * tanX))
                .add(upVector().scale(ndcY * tanY));
        return direction.normalize();
    }

    /**
     * 点选实体：把实体的碰撞箱 8 个角投影到屏幕，取屏幕矩形包含鼠标点、且离相机最近的那一个。
     *
     * <p>用屏幕矩形而不是射线-AABB：和框选共用同一套投影逻辑，视觉上“鼠标指着谁就选中谁”，
     * 也不会因为相机 FOV/宽高比的微小误差而点不中。</p>
     */
    @Nullable
    public static Entity pickEntity(double mouseX, double mouseY, double guiW, double guiH,
                                    Predicate<Entity> filter) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        double[] point = new double[2];
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == null || !entity.isAlive() || !filter.test(entity)) {
                continue;
            }
            double distanceSq = entity.distanceToSqr(cameraPosition());
            if (distanceSq > PICK_RANGE * PICK_RANGE || distanceSq >= bestDistance) {
                continue;
            }
            if (!intersectsScreenRect(entity.getBoundingBox(), mouseX, mouseY, mouseX, mouseY, guiW, guiH, point)) {
                continue;
            }
            bestDistance = distanceSq;
            best = entity;
        }
        return best;
    }

    /**
     * 屏幕矩形 {@code (x1,y1)-(x2,y2)} 与实体碰撞箱投影矩形是否相交。
     *
     * <p>8 个角只要有一个在相机背后就返回 false（相机贴近实体时才会出现，RTS 俯视距离下基本不会），
     * 这样不会把“跨相机平面”的实体算成一大片矩形。<b>点选</b>就是把这个矩形退化成一个点。</p>
     */
    public static boolean intersectsScreenRect(AABB box, double x1, double y1, double x2, double y2,
                                               double guiW, double guiH, double[] scratch) {
        double minX = Math.min(x1, x2);
        double maxX = Math.max(x1, x2);
        double minY = Math.min(y1, y2);
        double maxY = Math.max(y1, y2);
        double rectMinX = Double.MAX_VALUE;
        double rectMinY = Double.MAX_VALUE;
        double rectMaxX = -Double.MAX_VALUE;
        double rectMaxY = -Double.MAX_VALUE;
        for (int corner = 0; corner < 8; corner++) {
            double x = (corner & 1) == 0 ? box.minX : box.maxX;
            double y = (corner & 2) == 0 ? box.minY : box.maxY;
            double z = (corner & 4) == 0 ? box.minZ : box.maxZ;
            if (!project(new Vec3(x, y, z), scratch)) {
                return false;
            }
            rectMinX = Math.min(rectMinX, scratch[0]);
            rectMinY = Math.min(rectMinY, scratch[1]);
            rectMaxX = Math.max(rectMaxX, scratch[0]);
            rectMaxY = Math.max(rectMaxY, scratch[1]);
        }
        return rectMaxX >= minX && rectMinX <= maxX && rectMaxY >= minY && rectMinY <= maxY;
    }

    /**
     * 点选地面：从相机沿鼠标方向打一条 {@code ClipContext} 射线，命中方块就取“站立点”
     * （上表面 -> 方块上方，其它面 -> 方块本身，和菜单的准星取点同一套规则）。
     * 没命中任何方块时回落到与锚点同高的水平面（俯视天空/虚空时也能给出一个点）。
     */
    @Nullable
    public static BlockPos pickGround(double mouseX, double mouseY, double guiW, double guiH) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) {
            return null;
        }
        Vec3 origin = cameraPosition();
        Vec3 direction = screenDirection(mouseX, mouseY, guiW, guiH);
        Vec3 end = origin.add(direction.scale(PICK_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(origin, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            return hit.getDirection() == Direction.UP ? pos.above() : pos;
        }
        if (Math.abs(direction.y) < 1.0E-4D) {
            return null;
        }
        double planeY = Math.floor(anchorY);
        double distanceToPlane = (planeY - origin.y) / direction.y;
        if (distanceToPlane <= 0.0D || distanceToPlane > PICK_RANGE) {
            return null;
        }
        Vec3 point = origin.add(direction.scale(distanceToPlane));
        return BlockPos.containing(point.x, planeY, point.z);
    }

    /** 屏幕正中央对应的地面点（路线面板里“添加当前点”在 RTS 下的落点）。 */
    @Nullable
    public static BlockPos centerGroundPoint() {
        Minecraft minecraft = Minecraft.getInstance();
        return pickGround(minecraft.getWindow().getGuiScaledWidth() * 0.5D,
                minecraft.getWindow().getGuiScaledHeight() * 0.5D,
                minecraft.getWindow().getGuiScaledWidth(),
                minecraft.getWindow().getGuiScaledHeight());
    }
}
