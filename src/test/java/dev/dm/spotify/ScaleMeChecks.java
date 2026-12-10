package dev.dm.spotify;

import com.google.gson.Gson;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

final class ScaleMeChecks {
    static int run(){
        int n=0;
        var fresh=new ScaleMe.Settings();check(!fresh.enabled&&fresh.scale==1&&fresh.showName);n++;
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
            check(ScaleMe.validScale(invalid)==1);n++;
        }
        check(ScaleMe.validScale(0)==.25&&ScaleMe.validScale(-2)==.25&&ScaleMe.validScale(10)==3);n++;
        var loaded=new Gson().fromJson("{\"enabled\":true,\"scale\":0.5}",ScaleMe.Settings.class);
        loaded.normalize();check(loaded.enabled&&loaded.scale==.5&&loaded.showName);n++;
        for(float factor:new float[]{.25f,.5f,1f,1.5f,3f}){
            for(double head:new double[]{1.8,1.5,.6}){
                var state=new AvatarRenderState();state.scale=1.2f;
                var label=Component.literal("My Name");state.nameTag=label;
                state.nameTagAttachment=new Vec3(.1,head,-.2);
                state.boundingBoxHeight=1.8f;state.boundingBoxWidth=.6f;state.eyeHeight=1.62f;
                ScaleMe.transform(state,factor);
                check(Math.abs(state.scale-1.2f*factor)<1e-6);n++;
                check(Math.abs(state.nameTagAttachment.y-head*factor)<1e-6);n++;
                check(state.nameTag==label);n++;
                check(state.boundingBoxHeight==1.8f&&state.boundingBoxWidth==.6f&&state.eyeHeight==1.62f);n++;
            }
        }
        var unnamed=new AvatarRenderState();ScaleMe.transform(unnamed,.5f);
        check(unnamed.nameTagAttachment==null&&unnamed.nameTag==null&&unnamed.scale==.5f);n++;
        check(!ScaleMe.inventoryPreview());n++;
        try{
            ScaleMe.beginInventoryPreview();check(ScaleMe.inventoryPreview());n++;
            ScaleMe.beginInventoryPreview();check(ScaleMe.inventoryPreview());n++;
            ScaleMe.endInventoryPreview();check(ScaleMe.inventoryPreview());n++;
            throw new IllegalStateException("test renderer failure");
        }catch(IllegalStateException expected){
            // The mixin uses this same finally boundary: failure cannot leak into world rendering.
        }finally{ScaleMe.endInventoryPreview();}
        check(!ScaleMe.inventoryPreview());n++;
        return n;
    }
    private static void check(boolean value){if(!value)throw new AssertionError("Scale Me invariant failed");}
}
