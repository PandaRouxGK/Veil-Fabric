package foundry.veil.fabric.mixin.compat.sodium;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderCompilationParameters;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.SodiumTerrainPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.Map;

/**
 * Real Sodium 26.4 terrain pipeline inventory. OIT variants are addressed by
 * {@link ShaderCompilationParameters}, so the single programs map holds them too.
 */
@Mixin(value = SodiumTerrainPipelines.class, remap = false)
public interface NativeSodiumPipelinesAccessor {
    @Accessor("programs") static Map<ShaderCompilationParameters, RenderPipeline> veil$programs() { throw new AssertionError("Native Sodium accessor not transformed"); }
}
