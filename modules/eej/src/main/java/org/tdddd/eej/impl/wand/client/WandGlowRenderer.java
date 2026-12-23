package org.tdddd.eej.impl.wand.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.tdddd.eej.impl.eej;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws a pulsing outline from the altar's baked block model. */
@EventBusSubscriber(modid = eej.MODID, value = Dist.CLIENT)
public final class WandGlowRenderer {


    /** Z-fighting guard: the outline sits a hair outside the block faces. */
    private static final double INFLATE = 0.002D;

    /** The second, wider pass that turns the hairline into a glow. */
    private static final double GLOW_INFLATE = 0.012D;

    /** Above this many blocks along an axis a quad position cannot be in block units (see the class javadoc). */
    private static final float PIXEL_SPACE_THRESHOLD = 1.5F;

    /** Block model baking turns 16 pixel model coordinates into one block, so pixel-space quads are divided by 16. */
    private static final float PIXEL_TO_BLOCK = 1.0F / 16.0F;

    /** Upper bound of boxes drawn per block; above it the union of all boxes is drawn instead. */
    private static final int MAX_BOXES = 64;

    /** Two boxes whose matching coordinates differ by less than this are treated as the same box. */
    private static final double MERGE_EPSILON = 0.01D;

    /** Fixed seed of the quad random source, so that a state always bakes to the same outline. */
    private static final long MODEL_SEED = 0L;

    private static final int VERTICES_PER_QUAD = 4;

    /** Boxes per state, keyed by state and invalidated by a change of the baked model instance. */
    private static final Map<BlockState, ModelOutline> OUTLINE_CACHE = new HashMap<>();

    /** Safety valve: a server with thousands of states should not grow this map without bound. */
    private static final int MAX_CACHED_STATES = 4096;

    private WandGlowRenderer() {
    }

    /** Cached result: the model the boxes were baked from plus the boxes themselves. */
    private record ModelOutline(BakedModel model, List<AABB> boxes) {
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;

        Outline outline = extract(minecraft.level, event.getCamera().getPosition());
        if (outline.boxes().isEmpty()) return;
        var buffers = minecraft.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());
        for (AABB box : outline.boxes()) {
            LevelRenderer.renderLineBox(event.getPoseStack(), lines, box.inflate(INFLATE),
                    1.0F, 1.0F, 1.0F, 0.55F + 0.45F * outline.pulse());
            LevelRenderer.renderLineBox(event.getPoseStack(), lines, box.inflate(GLOW_INFLATE),
                    1.0F, 1.0F, 1.0F, 0.25F + 0.35F * outline.pulse());
        }
        buffers.endBatch(RenderType.lines());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        WandGlowClient.clear();
    }

    private record Outline(List<AABB> boxes, float pulse) {}

    static Outline extract(ClientLevel level, Vec3 camera) {
        Map<BlockPos, Long> glowing = WandGlowClient.active();
        if (glowing.isEmpty()) return new Outline(List.of(), 0);
        double seconds = (System.currentTimeMillis() % 2000L) / 1000.0D;
        float pulse = (float) (0.5D + 0.5D * Math.sin(seconds * Math.PI));
        List<AABB> boxes = new ArrayList<>();
        for (BlockPos pos : glowing.keySet()) {
            for (AABB box : outlineBoxes(level, pos)) {
                boxes.add(box.move(-camera.x, -camera.y, -camera.z));
            }
        }
        return new Outline(boxes, pulse);
    }

    /**
     * The world-space boxes the outline is drawn for.
     *
     * <p>Model geometry first (that is what the player sees), and only when a state has no model geometry at all the
     * old shape based fallback, so a block that is already gone keeps its glow on the plain cube.</p>
     */
    private static List<AABB> outlineBoxes(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        List<AABB> modelBoxes = modelBoxes(level, pos, state);
        if (!modelBoxes.isEmpty()) {
            List<AABB> world = new ArrayList<>(modelBoxes.size());
            for (AABB box : modelBoxes) {
                world.add(box.move(pos));
            }
            return world;
        }
        return shapeBoxes(level, state, pos);
    }

    /** The cached, block-relative boxes of the state's baked model, or an empty list when it has no quads. */
    private static List<AABB> modelBoxes(ClientLevel level, BlockPos pos, BlockState state) {
        BakedModel model;
        try {
            // The very model the chunk renderer draws, including the models a mod supplied through ModelEvent.
            model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        } catch (RuntimeException exception) {
            // model manager not initialised yet (first frames of a resource reload) - fall back to the shape
            return List.of();
        }
        ModelOutline cached = OUTLINE_CACHE.get(state);
        if (cached != null && cached.model() == model) {
            return cached.boxes();
        }
        List<AABB> boxes = bakeModelBoxes(level, pos, state, model);
        if (OUTLINE_CACHE.size() > MAX_CACHED_STATES) {
            OUTLINE_CACHE.clear();
        }
        OUTLINE_CACHE.put(state, new ModelOutline(model, boxes));
        return boxes;
    }

    /** Collects every quad of the model and turns it into merged, capped block-relative boxes. */
    private static List<AABB> bakeModelBoxes(ClientLevel level, BlockPos pos, BlockState state, BakedModel model) {
        if (model == null) {
            return List.of();
        }
        var random = RandomSource.create(MODEL_SEED);
        var modelData = model.getModelData(level, pos, state, level.getModelData(pos));
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, random, modelData, null));
        for (Direction direction : Direction.values()) {
            random.setSeed(MODEL_SEED);
            quads.addAll(model.getQuads(state, direction, random, modelData, null));
        }
        if (quads.isEmpty()) {
            return List.of();
        }

        float unit = 1.0F;
        for (BakedQuad quad : quads) {
            if (maxAbsoluteVertex(quad) > PIXEL_SPACE_THRESHOLD) {
                unit = PIXEL_TO_BLOCK;
                break;
            }
        }

        List<AABB> boxes = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            AABB box = quadBounds(quad, unit);
            if (box != null) {
                boxes.add(box);
            }
        }
        return mergeBoxes(boxes);
    }

    /** Largest absolute coordinate of the quad's four vertices, in the unit the model was baked in. */
    private static double maxAbsoluteVertex(BakedQuad quad) {
        double max = 0.0D;
        for (int vertex = 0; vertex < VERTICES_PER_QUAD; vertex++) {
            int[] vertices = quad.getVertices();
            int offset = vertex * (vertices.length / VERTICES_PER_QUAD);
            max = Math.max(max, Math.abs(Float.intBitsToFloat(vertices[offset])));
            max = Math.max(max, Math.abs(Float.intBitsToFloat(vertices[offset + 1])));
            max = Math.max(max, Math.abs(Float.intBitsToFloat(vertices[offset + 2])));
        }
        return max;
    }

    /** Axis aligned bounds of one quad, converted to block units with {@code unit}. */
    private static AABB quadBounds(BakedQuad quad, float unit) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (int vertex = 0; vertex < VERTICES_PER_QUAD; vertex++) {
            int[] vertices = quad.getVertices();
            int offset = vertex * (vertices.length / VERTICES_PER_QUAD);
            double x = Float.intBitsToFloat(vertices[offset]) * (double) unit;
            double y = Float.intBitsToFloat(vertices[offset + 1]) * (double) unit;
            double z = Float.intBitsToFloat(vertices[offset + 2]) * (double) unit;
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Collapses coincident boxes, then caps the amount of boxes by their common bounding box. */
    private static List<AABB> mergeBoxes(List<AABB> boxes) {
        List<AABB> merged = new ArrayList<>(boxes.size());
        for (AABB box : boxes) {
            boolean absorbed = false;
            for (int index = 0; index < merged.size(); index++) {
                if (nearlySame(merged.get(index), box)) {
                    merged.set(index, merged.get(index).minmax(box));
                    absorbed = true;
                    break;
                }
            }
            if (!absorbed) {
                merged.add(box);
            }
        }
        if (merged.size() > MAX_BOXES) {
            AABB union = merged.get(0);
            for (AABB box : merged) {
                union = union.minmax(box);
            }
            return List.of(union);
        }
        return merged;
    }

    /** Whether the two boxes describe the same box within {@link #MERGE_EPSILON}. */
    private static boolean nearlySame(AABB first, AABB second) {
        return Math.abs(first.minX - second.minX) <= MERGE_EPSILON
                && Math.abs(first.minY - second.minY) <= MERGE_EPSILON
                && Math.abs(first.minZ - second.minZ) <= MERGE_EPSILON
                && Math.abs(first.maxX - second.maxX) <= MERGE_EPSILON
                && Math.abs(first.maxY - second.maxY) <= MERGE_EPSILON
                && Math.abs(first.maxZ - second.maxZ) <= MERGE_EPSILON;
    }

    /**
     * Old shape based fallback: the outline / collision / occlusion boxes of the state moved to {@code pos}, and the
     * plain cube when the state has no shape at all.
     */
    private static List<AABB> shapeBoxes(ClientLevel level, BlockState state, BlockPos pos) {
        VoxelShape shape = state.getShape(level, pos);
        if (shape.isEmpty()) {
            shape = state.getCollisionShape(level, pos);
        }
        if (shape.isEmpty()) {
            shape = state.getOcclusionShape(level, pos);
        }
        List<AABB> boxes = new ArrayList<>();
        if (!shape.isEmpty()) {
            for (AABB box : shape.toAabbs()) {
                boxes.add(box.move(pos));
            }
        }
        if (boxes.isEmpty()) {
            // the block is gone (the glow outlives it) - fall back to the full cube
            boxes.add(new AABB(pos));
        }
        return boxes;
    }

}
