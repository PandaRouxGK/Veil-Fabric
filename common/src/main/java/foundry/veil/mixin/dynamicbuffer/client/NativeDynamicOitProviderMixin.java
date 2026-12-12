package foundry.veil.mixin.dynamicbuffer.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import foundry.veil.impl.client.render.dynamicbuffer.NativeDynamicBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Supplier;

@Mixin(LevelRenderer.class)
public class NativeDynamicOitProviderMixin {
    /** 26.4 records every OIT stage inside one multi-subpass pass, so the dynamic OIT scope covers that pass. */
    @WrapMethod(method = "executeOit")
    private void veil$stage(ChunkSectionsToRender chunks, FeatureRenderDispatcher.PreparedFrame frame, boolean hasWaterMask,
                            Operation<Void> original) {
        try (var ignored = NativeDynamicBuffers.beginOit(null)) { original.call(chunks, frame, hasWaterMask); }
    }
}
