package org.tdddd.epca.impl.network.packet.s2c;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.tdddd.epca.impl.overworld.data.LikeBiome;
import org.tdddd.epca.impl.overworld.data.LikeBiomeClientCache;
import org.tdddd.epca.impl.overworld.data.LikeBiomeManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Incremental (batched) like biome synchronisation.
 *
 * <p>All unit changes of a server tick are aggregated by
 * {@link org.tdddd.epca.impl.overworld.data.LikeBiomeSync} and sent with this packet at the end of
 * the tick. Layout is compact:</p>
 * <pre>
 *   dimension          ResourceLocation
 *   palette length     VarInt, then that many ResourceLocations (biome ids)
 *   upsert count       VarInt
 *     per upsert: unit coords as 3 zig-zag VarInts, palette index VarInt,
 *                 flags byte (1=colors, 2=rain, 4=explicit erosion stage),
 *                 spawn mode VarInt, erosion stage zig-zag VarInt (only when flag 4 is set)
 *   removal count      VarInt, then that many unit coordinate triplets
 * </pre>
 * A typical upsert costs 6-8 bytes, a removal 3-6 bytes, so even a few thousand units per tick stay
 * far below the vanilla payload limit.
 */
public class SyncLikeBiomeBatchPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncLikeBiomeBatchPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath("epca", "sync_like_biome_batch_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncLikeBiomeBatchPacket> CODEC =
            StreamCodec.ofMember(SyncLikeBiomeBatchPacket::encode, SyncLikeBiomeBatchPacket::decode);

    @Override
    public CustomPacketPayload.Type<?> type() { return TYPE; }


    private static final int FLAG_COLORS = 1;

    private static final int FLAG_RAIN = 2;

    private static final int FLAG_STAGE = 4;

    /** Upper bound for any length field read from the wire, so a corrupt size cannot pre-allocate. */
    private static final int MAX_DECODED_ENTRIES = 4_194_304;

    private final ResourceLocation dimension;
    private final Map<Long, LikeBiome> upserts;
    private final List<Long> removals;

    /**
     * {@code true} for the first page of a paged login snapshot: the client drops every cached unit
     * before applying the page. This lets a huge snapshot be spread over many small packets instead
     * of one packet that would exceed the protocol limit.
     */
    private final boolean reset;

    public SyncLikeBiomeBatchPacket(ResourceLocation dimension, Map<Long, LikeBiome> upserts,
                                    List<Long> removals) {
        this(dimension, upserts, removals, false);
    }

    public SyncLikeBiomeBatchPacket(ResourceLocation dimension, Map<Long, LikeBiome> upserts,
                                    List<Long> removals, boolean reset) {
        this.dimension = dimension;
        this.upserts = upserts;
        this.removals = removals;
        this.reset = reset;
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeResourceLocation(this.dimension);
        buf.writeBoolean(this.reset);

        List<ResourceLocation> palette = new ArrayList<>();
        Map<ResourceLocation, Integer> paletteIndex = new HashMap<>();
        for (LikeBiome value : this.upserts.values()) {
            if (!paletteIndex.containsKey(value.biomeId())) {
                paletteIndex.put(value.biomeId(), palette.size());
                palette.add(value.biomeId());
            }
        }
        buf.writeVarInt(palette.size());
        for (ResourceLocation id : palette) {
            buf.writeResourceLocation(id);
        }

        buf.writeVarInt(this.upserts.size());
        for (Map.Entry<Long, LikeBiome> entry : this.upserts.entrySet()) {
            long key = entry.getKey();
            writeUnitKey(buf, key);
            LikeBiome value = entry.getValue();
            buf.writeVarInt(paletteIndex.get(value.biomeId()));
            int flags = (value.overrideColors() ? FLAG_COLORS : 0)
                    | (value.overrideRain() ? FLAG_RAIN : 0)
                    | (value.hasExplicitStage() ? FLAG_STAGE : 0);
            buf.writeByte(flags);
            buf.writeVarInt(value.spawnMode());
            if (value.hasExplicitStage()) {
                writeSignedVarInt(buf, value.erosionStage());
            }
        }

        buf.writeVarInt(this.removals.size());
        for (Long key : this.removals) {
            writeUnitKey(buf, key);
        }
    }

    public static SyncLikeBiomeBatchPacket decode(RegistryFriendlyByteBuf buf) {
        ResourceLocation dimension = buf.readResourceLocation();
        boolean reset = buf.readBoolean();

        // A corrupt/hostile length must not pre-size a collection out of the packet budget: the
        // packet reader would happily allocate gigabytes for a size that the buffer cannot hold.
        int paletteSize = Math.min(Math.max(0, buf.readVarInt()), MAX_DECODED_ENTRIES);
        List<ResourceLocation> palette = new ArrayList<>(Math.min(paletteSize, 256));
        for (int i = 0; i < paletteSize; i++) {
            palette.add(buf.readResourceLocation());
        }

        int upsertCount = Math.min(Math.max(0, buf.readVarInt()), MAX_DECODED_ENTRIES);
        Map<Long, LikeBiome> upserts = new LinkedHashMap<>(Math.min(Math.max(4, upsertCount), 1024));
        for (int i = 0; i < upsertCount; i++) {
            long key = readUnitKey(buf);
            int paletteIdx = buf.readVarInt();
            int flags = buf.readUnsignedByte();
            int spawnMode = buf.readVarInt();
            int stage = (flags & FLAG_STAGE) != 0 ? readSignedVarInt(buf) : LikeBiome.STAGE_INHERIT;
            ResourceLocation id;
            if (palette.isEmpty()) {
                id = ResourceLocation.fromNamespaceAndPath("minecraft", "plains");
            } else {
                id = palette.get(Math.max(0, Math.min(paletteIdx, palette.size() - 1)));
            }
            upserts.put(key, new LikeBiome(id, (flags & FLAG_COLORS) != 0, (flags & FLAG_RAIN) != 0,
                    spawnMode, stage));
        }

        int removalCount = Math.min(Math.max(0, buf.readVarInt()), MAX_DECODED_ENTRIES);
        List<Long> removals = new ArrayList<>(Math.min(Math.max(4, removalCount), 1024));
        for (int i = 0; i < removalCount; i++) {
            removals.add(readUnitKey(buf));
        }
        return new SyncLikeBiomeBatchPacket(dimension, upserts, removals, reset);
    }

    public void handle(IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (this.reset) {
                // first page of a paged snapshot: forget everything the previous session cached
                LikeBiomeClientCache.clear();
            }
            Set<Long> dirtySections = LikeBiomeClientCache.applyBatch(this.dimension, this.upserts,
                    this.removals);
            if (!dirtySections.isEmpty()) {
                org.tdddd.epca.impl.client.LikeBiomeClientRerender.invalidateSections(dirtySections);
            }
        });

    }

    private static void writeUnitKey(RegistryFriendlyByteBuf buf, long key) {
        writeSignedVarInt(buf, LikeBiomeManager.unitX(key));
        writeSignedVarInt(buf, LikeBiomeManager.unitY(key));
        writeSignedVarInt(buf, LikeBiomeManager.unitZ(key));
    }

    private static long readUnitKey(RegistryFriendlyByteBuf buf) {
        int x = readSignedVarInt(buf);
        int y = readSignedVarInt(buf);
        int z = readSignedVarInt(buf);
        return LikeBiomeManager.unitKey(x, y, z);
    }

    private static void writeSignedVarInt(RegistryFriendlyByteBuf buf, int value) {
        buf.writeVarInt((value << 1) ^ (value >> 31));
    }

    private static int readSignedVarInt(RegistryFriendlyByteBuf buf) {
        int raw = buf.readVarInt();
        return (raw >>> 1) ^ -(raw & 1);
    }
}
