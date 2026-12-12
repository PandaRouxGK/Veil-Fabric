package foundry.veil.mixin.shader.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import foundry.veil.api.client.render.shader.NativePipelineBridge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(PipelineCache.class)
public class NativePipelineCacheMixin {
    private static final String GET_KEY = "get(Lcom/mojang/blaze3d/pipeline/PipelineCache$Key;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;";

    @Shadow @Final private Map<PipelineCache.Key, CompiledRenderPipeline> cache;
    @Unique private final Map<PipelineCache.Key, Long> veil$sourceRevisions = new HashMap<>();

    /** Keep the genuine last working owner until a changed source successfully finishes its real native compilation. */
    @WrapMethod(method = GET_KEY)
    private CompiledRenderPipeline veil$refreshSources(PipelineCache.Key key, Operation<CompiledRenderPipeline> original) {
        long revision = NativePipelineBridge.sourceRevision();
        CompiledRenderPipeline previous = this.cache.get(key);
        Long observed = this.veil$sourceRevisions.get(key);
        if (previous == null || observed == null || observed == revision) {
            CompiledRenderPipeline result = original.call(key);
            if (result != null && !result.isClosed()) this.veil$sourceRevisions.put(key, revision);
            return result;
        }
        this.cache.remove(key);
        try {
            CompiledRenderPipeline replacement = original.call(key);
            if (replacement == null || replacement.isClosed()) {
                this.cache.put(key, previous); this.veil$sourceRevisions.put(key, revision); return previous;
            }
            this.veil$sourceRevisions.put(key, revision);
            previous.close(); return replacement;
        } catch (RuntimeException failure) {
            this.cache.put(key, previous); this.veil$sourceRevisions.put(key, revision);
            org.slf4j.LoggerFactory.getLogger("Veil").error("Cannot refresh native pipeline {}; retaining its last working owner", key.pipeline().getLocation(), failure);
            return previous;
        } catch (Error failure) { this.cache.put(key, previous); throw failure; }
    }

    @Inject(method = "clear", at = @At("RETURN"))
    private void veil$clearRevisions(CallbackInfo ci) { this.veil$sourceRevisions.clear(); }

    @WrapOperation(method = GET_KEY, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/PipelineBuilder;compilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;Lcom/mojang/blaze3d/pipeline/ShaderSource;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;"))
    private CompiledRenderPipeline.Pending veil$extend(PipelineBuilder builder, RenderPipeline pipeline, RenderPassLayout.Subpass subpass,
                                                       ShaderSource source, Operation<CompiledRenderPipeline.Pending> call) {
        return NativePipelineBridge.compileSync(com.mojang.blaze3d.systems.RenderSystem.getDevice(), pipeline, subpass, source,
                (modified, target, inputs) -> call.call(builder, modified, target, inputs));
    }
}
