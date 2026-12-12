package foundry.veil.mixin.pipeline.client;

import foundry.veil.ext.AbstractTextureExtension;
import net.minecraft.client.renderer.texture.TextureResources;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TextureResources.class)
public class PipelineAbstractTextureMixin implements AbstractTextureExtension {
}
