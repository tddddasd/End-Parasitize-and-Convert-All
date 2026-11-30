package org.tdddd.epca.impl.client.command;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * 寄生体指挥系统的按键（领巢者用）。
 *
 * <p>所有键默认都未绑定，玩家在“选项 - 控制 - 按键绑定 - 终末-归寄万物”里自行绑定；
 * 注册在 {@code ClientSetup.onRegisterKeyMappings}，轮询在 {@link HiveCommandClientInput}
 * （RTS 模式内的按键在 {@code HiveRtsScreen#keyPressed} 里处理，因为界面打开时
 * {@code KeyMapping#consumeClick} 会被界面吞掉）。</p>
 *
 * <ul>
 *     <li>{@link #OPEN_MENU}：打开路线控制面板（RTS 内外都能开）；</li>
 *     <li>{@link #ADD_ROUTE_POINT}：<b>不打开菜单</b>直接在准星位置给“当前编辑路线”加一个节点。
 *     第一次按时会自动新建一条路线；RTS 模式下<b>按住它 + 左键</b>就是“在点击位置追加一个路线节点”；</li>
 *     <li>{@link #FINISH_ROUTE}：结束编辑并下达 —— 把当前编辑路线绑给选中的寄生体（巡逻模式），
 *     各自原有的攻击目标保留。</li>
 *     <li>{@link #TOGGLE_RTS}：进入 / 退出 RTS 领巢者视角（非领巢者按下只给 actionbar 提示）；</li>
 *     <li>{@link #TOGGLE_RTS_MOVE_MODE}：RTS 内切换“移动后行为”：待机 ⇄ 游荡。</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public final class HiveCommandKeys {

    public static final String CATEGORY = "key.categories.epca";

    public static final KeyMapping OPEN_MENU = new KeyMapping(
            "key.epca.open_hive_command",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            CATEGORY);

    /** 准星处加一个路线节点（默认未绑定）。 */
    public static final KeyMapping ADD_ROUTE_POINT = new KeyMapping(
            "key.epca.hive_add_route_point",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            CATEGORY);

    /** 结束编辑并下达：当前编辑路线 -> 选中的寄生体（默认未绑定）。 */
    public static final KeyMapping FINISH_ROUTE = new KeyMapping(
            "key.epca.hive_finish_route",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            CATEGORY);

    /** 进入 / 退出 RTS 视角（默认未绑定，只有领巢者能进）。 */
    public static final KeyMapping TOGGLE_RTS = new KeyMapping(
            "key.epca.hive_rts_toggle",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            CATEGORY);

    /** RTS 内：切换“移动到点位之后”的行为（待机 / 游荡，默认未绑定）。 */
    public static final KeyMapping TOGGLE_RTS_MOVE_MODE = new KeyMapping(
            "key.epca.hive_rts_move_mode",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            CATEGORY);

    private HiveCommandKeys() {
    }
}
