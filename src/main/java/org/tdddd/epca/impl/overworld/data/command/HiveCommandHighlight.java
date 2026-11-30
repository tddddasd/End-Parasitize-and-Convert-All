package org.tdddd.epca.impl.overworld.data.command;

import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 服务器 -> 所有领巢者的高亮同步条目（纯 DTO，客户端渲染/菜单都只读它）。
 *
 * <p>一条记录 = 一只寄生体的高亮：</p>
 * <ul>
 *     <li>{@code owner}：指挥它的领巢者 UUID。客户端拿它和自己比较：
 *     自己的绿色/红色，其他领巢者的蓝色/橙色；</li>
 *     <li>{@code mode} 为 {@link #MODE_NONE} 表示“只是被选中、还没下达指令”；</li>
 *     <li>{@code targetId} 为 {@link #NO_ENTITY} 表示没有攻击目标；</li>
 *     <li>{@code routeId} 是它绑定的路线 id（路线库里的 {@link HiveRoute#id()}，空字符串 = 没绑定）。
 * 路线节点本身在同步包的路线库字段里，不在每条高亮里重复。</li>
 *     <li>{@code moveX/moveY/moveZ} + {@code wander}：RTS 下达的移动点与“到达后游荡”标记，
 *     客户端用它画绿色指令连线（有攻击目标时优先连到目标，其次才连到这个点）。</li>
 * </ul>
 */
public final class HiveCommandHighlight {

    public static final int NO_ENTITY = -1;
    /** 没有指令模式：仅被选中（绿/蓝描边，没有路线/目标）。 */
    public static final int MODE_NONE = -1;
    /** 没有移动点：三个坐标都写这个值。 */
    public static final int NO_POS = Integer.MIN_VALUE;

    private final UUID parasite;
    private final int entityId;
    private final UUID owner;
    private final int mode;
    private final int targetId;
    private final String routeId;
    private final String dimension;
    /** 这只寄生体是否还在该领巢者的“选中名单”里（菜单/渲染判断“已选”用）。 */
    private final boolean selected;
    private final int moveX;
    private final int moveY;
    private final int moveZ;
    private final boolean wander;

    public HiveCommandHighlight(UUID parasite, int entityId, UUID owner, int mode, int targetId,
                                String routeId, String dimension, boolean selected) {
        this(parasite, entityId, owner, mode, targetId, routeId, dimension, selected,
                NO_POS, NO_POS, NO_POS, false);
    }

    public HiveCommandHighlight(UUID parasite, int entityId, UUID owner, int mode, int targetId,
                                String routeId, String dimension, boolean selected,
                                int moveX, int moveY, int moveZ, boolean wander) {
        this.parasite = parasite;
        this.entityId = entityId;
        this.owner = owner;
        this.mode = mode;
        this.targetId = targetId;
        this.routeId = routeId == null ? "" : routeId;
        this.dimension = dimension == null ? "" : dimension;
        this.selected = selected;
        this.moveX = moveX;
        this.moveY = moveY;
        this.moveZ = moveZ;
        this.wander = wander;
    }

    public UUID parasite() {
        return parasite;
    }

    public int entityId() {
        return entityId;
    }

    public UUID owner() {
        return owner;
    }

    public int mode() {
        return mode;
    }

    public int targetId() {
        return targetId;
    }

    public String routeId() {
        return routeId;
    }

    public String dimension() {
        return dimension;
    }

    public boolean selected() {
        return selected;
    }

    public int moveX() {
        return moveX;
    }

    public int moveY() {
        return moveY;
    }

    public int moveZ() {
        return moveZ;
    }

    /** 到达移动点后是否游荡（RTS HUD / 调试用）。 */
    public boolean wander() {
        return wander;
    }

    /** 是否带移动点（{@link #NO_POS} 表示没有）。 */
    public boolean hasMovePos() {
        return moveX != NO_POS && moveY != NO_POS && moveZ != NO_POS;
    }

    /** 移动点（方块中心方向由调用方决定）；没有时返回 null。 */
    @Nullable
    public BlockPos movePos() {
        return hasMovePos() ? new BlockPos(moveX, moveY, moveZ) : null;
    }

    public boolean hasCommand() {
        return mode != MODE_NONE;
    }

    public HiveCommandMode commandMode() {
        return HiveCommandMode.byId(mode);
    }
}
