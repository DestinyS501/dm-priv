package dev.dm.spotify;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Proxy;
import java.util.Optional;

/** Optional official server-location events, independent of BlackAddons and sidebar styling. */
final class MineshaftLocation {
    static final class State {
        private Object connection,world;
        private Boolean shaft;
        private long receivedAt;
        void packet(Object connection,Object world,String type,String mode,long now){
            this.connection=connection;this.world=world;receivedAt=now;
            shaft="SKYBLOCK".equalsIgnoreCase(type)&&"mineshaft".equalsIgnoreCase(mode);
        }
        Boolean read(Object connection,Object world,long now){
            if(connection==null||this.connection!=connection){clear();return null;}
            if(shaft==null||world==null)return null;
            if(this.world!=world){
                // Location can arrive just before the replacement world does.
                if(now<receivedAt||now-receivedAt>5_000_000_000L){clear();return null;}
                this.world=world;
            }
            return shaft;
        }
        void clear(){connection=null;world=null;shaft=null;receivedAt=0;}
    }
    private static final State state=new State();
    private MineshaftLocation(){}
    static void initialize(){
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->state.clear());
        if(!FabricLoader.getInstance().isModLoaded("hypixel-mod-api"))return;
        try{
            var apiType=Class.forName("net.hypixel.modapi.HypixelModAPI");
            var packetType=Class.forName("net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket");
            var handlerType=Class.forName("net.hypixel.modapi.handler.ClientboundPacketHandler");
            var api=apiType.getMethod("getInstance").invoke(null);
            Object handler=Proxy.newProxyInstance(handlerType.getClassLoader(),new Class<?>[]{handlerType},(proxy,method,args)->{
                if(method.getDeclaringClass()==Object.class)return switch(method.getName()){
                    case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->"DM Mineshaft location";};
                if(args!=null&&args.length==1&&packetType.isInstance(args[0]))received(args[0]);
                return null;
            });
            apiType.getMethod("createHandler",Class.class,handlerType).invoke(api,packetType,handler);
            apiType.getMethod("subscribeToEventPacket",Class.class).invoke(api,packetType);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){ /* Sidebar fallback stays available. */ }
    }
    private static Object unwrap(Object value){return value instanceof Optional<?> optional?optional.orElse(null):value;}
    private static void received(Object packet){
        var mc=Minecraft.getInstance();var connection=mc.getConnection();
        Object type=unwrap(SlayerReflect.get(packet,"getServerType"));
        Object typeName=SlayerReflect.get(type,"name");
        Object mode=unwrap(SlayerReflect.get(packet,"getMode"));
        String serverType=typeName instanceof String s?s:"";
        String island=mode instanceof String s?s:"";
        mc.execute(()->{
            if(mc.getConnection()!=connection)return;
            var server=mc.getCurrentServer();
            if(server==null||!ChatLogic.hypixel(server.ip))return;
            state.packet(connection,mc.level,serverType,island,System.nanoTime());
        });
    }
    static Boolean current(Minecraft mc){return state.read(mc.getConnection(),mc.level,System.nanoTime());}
}
