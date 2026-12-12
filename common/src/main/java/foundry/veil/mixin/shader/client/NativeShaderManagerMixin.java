package foundry.veil.mixin.shader.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import foundry.veil.api.client.render.shader.NativePipelineBridge;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(ShaderManager.class)
public class NativeShaderManagerMixin {
    @Inject(method = "loadConfigs", at = @At("RETURN"))
    private static void veil$sourceOwner(ResourceManager resources, CallbackInfoReturnable<ShaderSource> cir) {
        NativePipelineBridge.sourceLoaded(cir.getReturnValue(), resources);
    }
    @WrapOperation(method = "lambda$compilePipelines$0", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/PipelineBuilder;compilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;Lcom/mojang/blaze3d/pipeline/ShaderSource;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<CompiledRenderPipeline.Pending> veil$extend(PipelineBuilder builder, RenderPipeline pipeline, RenderPassLayout.Subpass subpass, ShaderSource source, Executor workers, Operation<CompletableFuture<CompiledRenderPipeline.Pending>> call) {
        return NativePipelineBridge.compile(com.mojang.blaze3d.systems.RenderSystem.getDevice(), pipeline, subpass, source, workers, (modified, target, inputs, executor) -> call.call(builder, modified, target, inputs, executor));
    }
}
