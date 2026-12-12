package foundry.veil.api.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Native layered texture provider. The texture manager owns the reload lifecycle and this
 * provider allocates the real array/cube storage for it. A failed upload leaves the
 * previous handle untouched, since the manager only replaces the current entry after
 * {@link #createTexture} returns.
 */
public abstract class NativeLayeredTexture implements TextureProvider<TextureContents, NativeLayeredTexture.Handle> {
    private final Identifier location;
    private final int layers;
    private final boolean cube;
    @Nullable private Handle current;

    protected NativeLayeredTexture(Identifier location, int layers, boolean cube) {
        if (layers < 1) throw new IllegalArgumentException("Texture needs at least one layer");
        this.location = location;
        this.layers = layers;
        this.cube = cube;
    }

    public Identifier location() { return this.location; }
    public int layers() { return this.layers; }
    public boolean cube() { return this.cube; }
    protected @Nullable Handle current() { return this.current; }

    @Override public TextureContents prepareState(ResourceManager resources, Identifier id) throws IOException {
        return TextureContents.load(resources, this.location);
    }

    @Override public TextureContents missingState() { return TextureContents.createMissing(); }

    @Override public Handle createTexture(TextureContents contents, Identifier id) {
        try (contents) {
            return this.upload(contents);
        }
    }

    @Override public void dumpContents(Identifier id, Path outputDirectory, Handle texture) {
        texture.dumpContents(id, outputDirectory);
    }

    @Override public void releaseTexture(Handle texture) {
        if (this.current == texture) this.current = null;
        texture.close();
    }

    /** Native layer upload; the returned handle owns the storage until the manager releases it. */
    protected Handle upload(TextureContents contents) {
        RenderSystem.assertOnRenderThread();
        final NativeImage image = contents.image();
        if (image.format() != NativeImage.Format.RGBA || image.getHeight() % this.layers != 0)
            throw new IllegalArgumentException("Layer upload requires a vertically stacked RGBA image");
        final int width = image.getWidth(), height = image.getHeight() / this.layers;
        if (this.cube && width != height) throw new IllegalArgumentException("Cubemap faces must be square");
        final var device = RenderSystem.getDevice();
        if (!this.cube) NativeArrayTextureViews.requireBackend(device);
        final int usage = GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING
                | (this.cube ? GpuTexture.USAGE_CUBEMAP_COMPATIBLE : 0);
        final GpuTexture texture = this.cube
                ? device.createTexture(this.location::toString, usage, GpuFormat.RGBA8_UNORM, width, height, this.layers, 1)
                : NativeArrayTextureViews.allocate(device, this.location.toString(), width, height, this.layers);
        GpuTextureView view = null;
        try {
            view = this.cube ? device.createTextureView(texture) : NativeArrayTextureViews.create(device, texture);
            final var encoder = device.createCommandEncoder();
            final var staging = encoder.transientMemory().uploadStaging(image.getPixelBytes(), 1, 16);
            for (int layer = 0; layer < this.layers; layer++)
                encoder.copyBufferToTexture(staging, 0, layer * height, width, image.getHeight(),
                        texture, 0, 0, width, height, 0, layer);
            encoder.submit();
            final AddressMode addressMode = contents.clamp() ? AddressMode.CLAMP_TO_EDGE : AddressMode.REPEAT;
            final GpuSampler sampler = RenderSystem.getSamplerCache().getSampler(addressMode, addressMode,
                    FilterMode.LINEAR, contents.blur() ? FilterMode.LINEAR : FilterMode.NEAREST, true);
            final Handle handle = new Handle(texture, view, sampler);
            this.current = handle;
            return handle;
        } catch (RuntimeException | Error failure) {
            if (view != null) view.close();
            texture.close();
            throw failure;
        }
    }

    /** Real native layered storage; borrowed samplers stay owned by the render system cache. */
    public static final class Handle implements TextureHandle, AutoCloseable {
        private final GpuTexture texture;
        private final GpuTextureView textureView;
        private final GpuSampler sampler;
        private boolean closed;

        private Handle(GpuTexture texture, GpuTextureView textureView, GpuSampler sampler) {
            this.texture = texture;
            this.textureView = textureView;
            this.sampler = sampler;
        }

        @Override public GpuTextureView textureView() { this.ensureOpen(); return this.textureView; }
        @Override public GpuSampler sampler() { return this.sampler; }
        public GpuTexture texture() { this.ensureOpen(); return this.texture; }
        public boolean isClosed() { return this.closed; }

        public void dumpContents(Identifier id, Path outputDirectory) {
            this.ensureOpen();
            if ((this.texture.usage() & GpuTexture.USAGE_COPY_SRC) != 0)
                TextureUtil.writeAsPNG(outputDirectory, id.toDebugFileName(), this.texture, 0, argb -> argb);
        }

        private void ensureOpen() {
            if (this.closed || this.texture.isClosed() || this.textureView.isClosed())
                throw new IllegalStateException("Layered texture storage is closed");
        }

        @Override public void close() {
            if (this.closed) return;
            this.closed = true;
            try { this.textureView.close(); } finally { this.texture.close(); }
        }
    }
}
