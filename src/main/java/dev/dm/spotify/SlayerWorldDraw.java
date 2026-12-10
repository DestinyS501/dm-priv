package dev.dm.spotify;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import org.joml.Vector3f;
import java.lang.reflect.*;

/** Shares Athen/Ionic's installed Parallax renderer instead of introducing another framebuffer stack. */
final class SlayerWorldDraw {
    private Object box,line,circle;
    private Method frame,fill,tracer,circleFrame,singular;
    private static final int VEIL_SEGMENTS=60;
    private static final double[] VEIL_X=new double[VEIL_SEGMENTS],VEIL_Z=new double[VEIL_SEGMENTS];
    static{for(int i=0;i<VEIL_SEGMENTS;i++){double a=i*Math.PI*2/VEIL_SEGMENTS;VEIL_X[i]=Math.cos(a);VEIL_Z[i]=Math.sin(a);}}
    private boolean available;
    private boolean textChecked;
    private Object text;
    private Method textComponent;
    @SuppressWarnings("unchecked")
    void initialize(Runnable draw){
        if(!FabricLoader.getInstance().isModLoaded("parallax"))return;
        try{
            var boxes=Class.forName("foo.starred.parallax.api.primitives.ParallaxBox");box=boxes.getField("INSTANCE").get(null);
            frame=boxes.getMethod("frame",AABB.class,int.class,float.class,boolean.class);fill=boxes.getMethod("fill",AABB.class,int.class,boolean.class);
            var lines=Class.forName("foo.starred.parallax.api.primitives.ParallaxLine");line=lines.getField("INSTANCE").get(null);
            tracer=lines.getMethod("tracer",Vector3f.class,int.class,float.class,boolean.class);
            singular=lines.getMethod("singular",Vector3f.class,Vector3f.class,int.class,float.class,boolean.class);
            var circles=Class.forName("foo.starred.parallax.api.primitives.ParallaxCircle");circle=circles.getField("INSTANCE").get(null);
            circleFrame=circles.getMethod("frame",Vec3.class,double.class,int.class,Vec3.class,float.class,boolean.class);
            Object events=SlayerReflect.singleton("parallax","foo.starred.parallax.api.events.ParallaxEvents");
            var event=(Event<Object>)SlayerReflect.get(events,"getEXTRACT");
            var callback=Class.forName("foo.starred.parallax.api.events.ParallaxEvents$Extract");
            Object proxy=Proxy.newProxyInstance(callback.getClassLoader(),new Class<?>[]{callback},(p,m,args)->{
                if(m.getDeclaringClass()==Object.class)return switch(m.getName()){case "hashCode"->System.identityHashCode(p);case "equals"->p==args[0];default->"DM Slayer renderer";};
                draw.run();return null;
            });
            event.register(proxy);available=true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){available=false;}
    }
    boolean available(){return available;}
    void veil(Vec3 center,double radius,boolean wall,int color,float width,boolean depth){
        if(!available)return;
        try{
            circleFrame.invoke(circle,center,radius,color,new Vec3(0,1,0),width,depth);
            if(wall){
                circleFrame.invoke(circle,center.add(0,1,0),radius,color,new Vec3(0,1,0),width,depth);
                for(int i=0;i<VEIL_SEGMENTS;i++){
                    float x=(float)(center.x+VEIL_X[i]*radius),z=(float)(center.z+VEIL_Z[i]*radius);
                    singular.invoke(line,new Vector3f(x,(float)center.y,z),new Vector3f(x,(float)(center.y+1),z),color,width,depth);
                }
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){available=false;}
    }
    void label(Component component,Vec3 pos,int color,float scale,boolean depth){
        label(component,pos,color,0,scale,depth);
    }
    void label(Component component,Vec3 pos,int color,int background,float scale,boolean depth){
        if(!available)return;
        if(!textChecked){
            textChecked=true;
            try{
                var type=Class.forName("foo.starred.parallax.api.primitives.ParallaxText");
                text=type.getField("INSTANCE").get(null);
                textComponent=type.getMethod("component",Component.class,Vec3.class,int.class,int.class,float.class,boolean.class,boolean.class,boolean.class,float.class);
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){textComponent=null;}
        }
        if(textComponent==null)return;
        // Parallax's public argument order is depth, shadow, distance scaling.
        try{textComponent.invoke(text,component,pos,color,background,scale,depth,true,false,3f);}
        catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){textComponent=null;}
    }
    void marker(Vec3 pos,double radius,double height,int cyan,int green,double alpha,double pulse,boolean depth,boolean ring,boolean beacon){
        if(!available||alpha<=0)return;
        try{
            if(ring){
                circleFrame.invoke(circle,pos,radius,SlayerVisuals.argb(cyan,alpha),new Vec3(0,1,0),3f,depth);
                circleFrame.invoke(circle,pos.add(0,.005,0),radius*(.84+.12*pulse),SlayerVisuals.argb(green,alpha*(.4+.3*pulse)),new Vec3(0,1,0),2f,depth);
            }
            if(beacon){
                double w=.085;var outer=new AABB(pos.x-w,pos.y,pos.z-w,pos.x+w,pos.y+height,pos.z+w);
                fill.invoke(box,outer,SlayerVisuals.argb(cyan,alpha*.22),depth);
                frame.invoke(box,outer,SlayerVisuals.argb(green,alpha*.7),1.5f,depth);
                double inner=.026;fill.invoke(box,new AABB(pos.x-inner,pos.y,pos.z-inner,pos.x+inner,pos.y+height,pos.z+inner),SlayerVisuals.argb(green,alpha*.6),depth);
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){available=false;}
    }
    void draw(AABB bounds,int outline,int fillColor,float width,boolean depth,boolean outlined,boolean filled,boolean traced){
        if(!available)return;
        try{
            if(filled&&(fillColor>>>24)>0)fill.invoke(box,bounds,fillColor,depth);
            if(outlined&&(outline>>>24)>0)frame.invoke(box,bounds,outline,width,depth);
            if(traced&&(outline>>>24)>0)tracer.invoke(line,bounds.getCenter().toVector3f(),outline,width,depth);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){available=false;}
    }
}
