package foundry.veil.mixin.pipeline.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.api.client.render.texture.*;
import foundry.veil.ext.TextureManagerExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.concurrent.*;

/** Native provider registration; the manager owns loading, reload and release of every declared type. */
@Mixin(TextureManager.class)
public abstract class PipelineTextureManagerMixin implements TextureManagerExtension {
    @Shadow @Final private ResourceManager resourceManager;
    @Unique private final Map<Identifier,CompletableFuture<?>> veil$preloads=new ConcurrentHashMap<>();
    @Unique private final Set<Identifier> veil$resolved=new HashSet<>();

    @WrapMethod(method="getTexture")
    private TextureHandle veil$nativeType(Identifier path,Operation<TextureHandle> original) {
        this.veil$registerCustomProvider(path);
        return original.call(path);
    }

    /** Ordinary 2d textures stay with the vanilla provider; array/cube declare themselves in metadata. */
    @Unique private void veil$registerCustomProvider(Identifier path) {
        if(!this.veil$resolved.add(path))return;
        final var resource=this.resourceManager.getResource(path);
        if(resource.isEmpty())return;
        try {
            final var section=resource.get().metadata().getSection(TextureTypeMetadataSection.TYPE);
            if(section.isEmpty()||section.get().type()==TextureTypeMetadataSection.TextureType.TEXTURE_2D)return;
            final NativeLayeredTexture provider=switch(section.get().type()){
                case TEXTURE_2D_ARRAY->new SimpleArrayTexture(path);
                case TEXTURE_CUBE_MAP->new SimpleCubemapTexture(path);
                case TEXTURE_2D->throw new IllegalStateException("Ordinary texture belongs to vanilla");
            };
            ((TextureManager)(Object)this).registerProvider(path,provider);
        } catch(IOException failure){throw new UncheckedIOException("Cannot read texture type: "+path,failure);}
    }

    @Override public <T extends NativeLayeredTexture & VeilPreloadedTexture> CompletableFuture<?> veil$registerPreloadedTexture(Identifier path,T texture,Executor workers) {
        RenderSystem.assertOnRenderThread();
        final var pending=this.veil$preloads.get(path);if(pending!=null)return pending;
        final var future=texture.preload(this.resourceManager,workers).thenRunAsync(()->{
            this.veil$resolved.add(path);
            ((TextureManager)(Object)this).registerProvider(path,texture);
        },Minecraft.getInstance());
        this.veil$preloads.put(path,future);future.whenComplete((unused,failure)->this.veil$preloads.remove(path,future));return future;
    }
}
