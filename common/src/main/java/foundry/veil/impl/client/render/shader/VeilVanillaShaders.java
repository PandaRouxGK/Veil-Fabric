package foundry.veil.impl.client.render.shader;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.oit.OitStage;
import org.jetbrains.annotations.ApiStatus;

/** Actual native world-border definitions; Minecraft owns their compiled cache and disposal. */
@ApiStatus.Internal
public final class VeilVanillaShaders {
    private VeilVanillaShaders() { }
    public static RenderPipeline getWorldborder() { return RenderPipelines.worldBorder(null); }
    public static RenderPipeline getOitWorldborder(OitStage stage) { return RenderPipelines.worldBorder(stage); }
}
