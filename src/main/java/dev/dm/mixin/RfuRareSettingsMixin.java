package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dm.spotify.RfuRareBridge;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="cloud.glitchdev.rfu.config.TitleSettings",remap=false)
abstract class RfuRareSettingsMixin {
    @Inject(method="show([Lkotlin/Pair;Lkotlin/jvm/functions/Function0;)V",at=@At("HEAD"),require=0,remap=false)
    private void dm$metadata(kotlin.Pair<?,?>[] placeholders,kotlin.jvm.functions.Function0<?> condition,CallbackInfo ci){RfuRareBridge.capture(this,placeholders);}
    @WrapOperation(method="show([Lkotlin/Pair;Lkotlin/jvm/functions/Function0;)V",
        at=@At(value="INVOKE",target="Lcloud/glitchdev/rfu/utils/Title;showTitle(Ljava/lang/String;Ljava/lang/String;IIILkotlin/jvm/functions/Function0;)V"),require=0,remap=false)
    private void dm$scope(@Coerce Object service,String title,String subtitle,int in,int stay,int out,@Coerce Object condition,Operation<Void> original){
        Object old=RfuRareBridge.enter();try{original.call(service,title,subtitle,in,stay,out,condition);}finally{RfuRareBridge.leave(old);}
    }
}
