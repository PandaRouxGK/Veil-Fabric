package foundry.veil.api.client.render.shader.texture;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import foundry.veil.api.client.render.dynamicbuffer.DynamicBufferType;
import foundry.veil.api.client.render.texture.TextureFilter;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Source of a shader texture using one dynamic world buffer (MRT attachment).
 *
 * @param buffer The dynamic buffer to sample
 * @param filter The texture filter to use
 */
public record DynamicBufferSource(DynamicBufferType buffer, @Nullable TextureFilter filter) implements ShaderTextureSource {

    public static final MapCodec<DynamicBufferSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DynamicBufferType.CODEC.fieldOf("name").forGetter(DynamicBufferSource::buffer),
            TextureFilter.REPEAT_DEFAULT_CODEC.optionalFieldOf("filter").forGetter(source -> Optional.ofNullable(source.filter))
    ).apply(instance, (buffer, filter) -> new DynamicBufferSource(buffer, filter.orElse(null))));

    @Override
    public GpuTextureView getTexture(Context context) {
        return context.getDynamicTexture(this.buffer);
    }

    @Override
    public Type type() {
        return Type.DYNAMIC_BUFFER;
    }
}
