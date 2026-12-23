package org.tdddd.epca.impl.overworld.registry.particles;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public final class ConversionParticleType extends ParticleType<ConversionParticleOptions> {
    private static final StreamCodec<RegistryFriendlyByteBuf, ConversionParticleOptions> STREAM_CODEC = StreamCodec.of(
            (buffer, data) -> { buffer.writeInt(data.color()); buffer.writeByte(data.variant()); },
            buffer -> new ConversionParticleOptions(buffer.readInt(), buffer.readUnsignedByte()));

    public ConversionParticleType() { super(false); }

    @Override
    public MapCodec<ConversionParticleOptions> codec() { return ConversionParticleOptions.CODEC; }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, ConversionParticleOptions> streamCodec() { return STREAM_CODEC; }
}
