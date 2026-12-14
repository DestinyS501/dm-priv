package dev.dm.mixin;

import dev.dm.spotify.DarkEnd;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.Map;

@Mixin(BlockStateModelSet.class)
abstract class DarkEndModelMixin {
    @Shadow @Final private Map<BlockState,BlockStateModel> modelByState;
    @Unique private boolean dm$paletteLoaded;
    @Inject(method="<init>",at=@At("RETURN"))
    private void dm$available(CallbackInfo ci){
        var marker=modelByState.get(DarkEnd.STONE_MODEL);
        dm$paletteLoaded=marker!=null&&marker.particleMaterial().sprite().contents().name().equals(DarkEnd.MARKER);
    }
    @Inject(method="get",at=@At("HEAD"),cancellable=true)
    private void dm$endModel(BlockState state,CallbackInfoReturnable<BlockStateModel> cir){
        if(!dm$paletteLoaded)return;var replacement=DarkEnd.replacement(state);if(replacement==null)return;
        var model=modelByState.get(replacement);if(model!=null)cir.setReturnValue(model);
    }
}
