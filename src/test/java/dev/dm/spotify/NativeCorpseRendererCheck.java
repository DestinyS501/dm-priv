package dev.dm.spotify;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Run separately with the instance's actual Parallax and Kotlin jars on the test classpath. */
public final class NativeCorpseRendererCheck {
    public static void main(String[] args)throws Exception{
        // This standalone harness has no game launch to initialize Fabric's config path.
        // Use a test-only path, never the live instance's settings.
        var config=java.nio.file.Path.of("build/native-renderer-check/config").toAbsolutePath();
        java.nio.file.Files.createDirectories(config);
        var loader=net.fabricmc.loader.api.FabricLoader.getInstance();
        var configField=loader.getClass().getDeclaredField("configDir");configField.setAccessible(true);configField.set(loader,config);
        var draw=new SlayerWorldDraw();
        var available=SlayerWorldDraw.class.getDeclaredField("available");available.setAccessible(true);available.setBoolean(draw,true);
        var queueType=Class.forName("foo.starred.parallax.core.queue.impl.ParallaxRenderQueue");
        var queue=queueType.getField("INSTANCE").get(null);
        var texts=queueType.getMethod("getTexts").invoke(queue);
        var entries=(List<?>)texts.getClass().getMethod("getEntries").invoke(texts);
        texts.getClass().getMethod("clear").invoke(texts);
        draw.label(Component.literal("Umber Corpse"),new Vec3(1,2,3),0xFFECAA78,1.2f,false);
        if(entries.size()!=1)throw new AssertionError("Label not queued by installed renderer");
        var label=entries.getFirst();var type=label.getClass();
        if(!Boolean.FALSE.equals(type.getMethod("getDepth").invoke(label)))throw new AssertionError("Through-wall text has depth enabled");
        if(!Boolean.TRUE.equals(type.getMethod("getShadow").invoke(label)))throw new AssertionError("Text shadow disabled");
        if(!new Vec3(1,2,3).equals(type.getMethod("getVec3").invoke(label)))throw new AssertionError("Position changed");
        if(!Integer.valueOf(0xFFECAA78).equals(type.getMethod("getColor").invoke(label)))throw new AssertionError("Colour changed");
        if(!Float.valueOf(1.2f).equals(type.getMethod("getScale").invoke(label)))throw new AssertionError("Scale changed");
        draw.label(Component.literal("Tungsten Corpse"),new Vec3(3,4,5),0xFFD8E4EB,1f,true);
        if(entries.size()!=2||!Boolean.TRUE.equals(type.getMethod("getDepth").invoke(entries.get(1))))throw new AssertionError("Depth toggle ignored");
        draw.label(Component.literal("Umber Corpse").withStyle(net.minecraft.ChatFormatting.BOLD),new Vec3(1,2,3),0xFFECAA78,0xD0101724,1.2f,false);
        var highlighted=entries.get(2);
        if(!Integer.valueOf(0xD0101724).equals(type.getMethod("getBackground").invoke(highlighted)))throw new AssertionError("Label background missing");
        var text=(net.minecraft.util.FormattedCharSequence)type.getMethod("getText").invoke(highlighted);
        text.accept((index,style,point)->{if(!style.isBold())throw new AssertionError("Label lost bold styling");return true;});
        var boxType=Class.forName("foo.starred.parallax.api.primitives.ParallaxBox");
        for(String name:List.of("box","frame","fill")){
            var field=SlayerWorldDraw.class.getDeclaredField(name);field.setAccessible(true);
            Object value=switch(name){
                case "box"->boxType.getField("INSTANCE").get(null);
                case "frame"->boxType.getMethod("frame",net.minecraft.world.phys.AABB.class,int.class,float.class,boolean.class);
                default->boxType.getMethod("fill",net.minecraft.world.phys.AABB.class,int.class,boolean.class);
            };
            field.set(draw,value);
        }
        var fills=queueType.getMethod("getBoxes1").invoke(queue);
        var frames=queueType.getMethod("getBoxes0").invoke(queue);
        for(var boxes:List.of(fills,frames))boxes.getClass().getMethod("clear").invoke(boxes);
        draw.draw(new net.minecraft.world.phys.AABB(0,0,0,1,2,1),0xFFECAA78,0x33ECAA78,3f,false,true,true,false);
        if(!draw.available())throw new AssertionError("Corpse box rejected by renderer");
        for(var boxes:List.of(fills,frames)){
            var depthless=(List<?>)boxes.getClass().getMethod("getDepthless").invoke(boxes);
            var depth=(List<?>)boxes.getClass().getMethod("getDepth").invoke(boxes);
            if(depthless.size()!=1||!depth.isEmpty())throw new AssertionError("Corpse outline/fill not submitted through walls");
        }
        System.out.println("Installed Parallax accepted bold tags, dark backgrounds, coloured outline/fill and through-wall flags.");
        hollows(draw,texts,entries,frames);
    }
    private static void hollows(SlayerWorldDraw prepared,Object texts,List<?> entries,Object frames)throws Exception{
        var rendererField=HollowsStructures.class.getDeclaredField("renderer");rendererField.setAccessible(true);
        var renderer=(SlayerWorldDraw)rendererField.get(null);
        for(String name:List.of("box","frame","fill","available")){
            var field=SlayerWorldDraw.class.getDeclaredField(name);field.setAccessible(true);field.set(renderer,field.get(prepared));
        }
        var settingsField=HollowsStructures.class.getDeclaredField("settings");settingsField.setAccessible(true);
        var settings=(HollowsStructures.Settings)settingsField.get(null);
        boolean previous=settings.throughWalls;
        var markerType=Class.forName("dev.dm.spotify.HollowsStructures$DrawMarker");
        var constructor=markerType.getDeclaredConstructors()[0];constructor.setAccessible(true);
        var render=HollowsStructures.class.getDeclaredMethod("drawMarker",markerType);render.setAccessible(true);
        try{
            for(boolean throughWalls:List.of(true,false))for(var landmark:HollowsLandmark.values()){
                settings.throughWalls=throughWalls;
                texts.getClass().getMethod("clear").invoke(texts);
                frames.getClass().getMethod("clear").invoke(frames);
                var marker=constructor.newInstance(Component.literal(landmark.title).withStyle(net.minecraft.ChatFormatting.BOLD),
                    new Vec3(513,108,513),new net.minecraft.world.phys.AABB(512,106,512,514,108,514),landmark.color);
                render.invoke(null,marker);
                if(entries.size()!=1)throw new AssertionError(landmark+" label missing");
                var label=entries.getFirst();
                if(!Boolean.valueOf(!throughWalls).equals(label.getClass().getMethod("getDepth").invoke(label)))
                    throw new AssertionError(landmark+" label ignores through-wall setting");
                var depthless=(List<?>)frames.getClass().getMethod("getDepthless").invoke(frames);
                var depth=(List<?>)frames.getClass().getMethod("getDepth").invoke(frames);
                if(depthless.size()!=(throughWalls?1:0)||depth.size()!=(throughWalls?0:1))
                    throw new AssertionError(landmark+" outline ignores through-wall setting");
            }
        }finally{settings.throughWalls=previous;}
        System.out.println("All 10 Hollows landmark labels and outlines accepted both through-wall and terrain-hidden modes (20 cases).");
    }
}
