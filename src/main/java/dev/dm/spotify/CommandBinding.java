package dev.dm.spotify;

import java.util.*;

/** Immutable user binding and an input-only engine; no networking or game state here. */
record CommandBinding(String id,String name,String command,String key,int modifiers,Where where,boolean hypixelOnly,boolean enabled,Set<String> islands) {
    CommandBinding {islands=CommandIsland.normalized(islands);}
    CommandBinding(String id,String name,String command,String key,int modifiers,Where where,boolean hypixelOnly,boolean enabled){this(id,name,command,key,modifiers,where,hypixelOnly,enabled,Set.of());}
    enum Where {
        GAME("In game",1),INVENTORY("Inventories",2),BOTH("In game + inventories",3);
        final String title;final int mask;
        Where(String title,int mask){this.title=title;this.mask=mask;}
    }
    static String command(String text){
        if(text==null)return null;
        String value=text.strip();if(value.startsWith("/"))value=value.substring(1).strip();
        if(value.isEmpty()||value.length()>256||value.startsWith("/")
            ||value.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT||c==167))return null;
        return value;
    }
    boolean matches(int heldModifiers,int context,boolean hypixel){
        return matches(heldModifiers,context,hypixel,"");
    }
    boolean matches(int heldModifiers,int context,boolean hypixel,String island){
        return enabled&&(heldModifiers&modifiers)==modifiers&&(where.mask&context)!=0&&(!hypixelOnly||hypixel)&&(islands.isEmpty()||hypixel&&!island.isEmpty()&&islands.contains(island));
    }
    static final class Engine {
        record Result(boolean consume,String command){static final Result NONE=new Result(false,null);}
        private Map<String,List<CommandBinding>> byKey=Map.of();
        private final Set<String> down=new HashSet<>(),claimed=new HashSet<>();
        void configure(List<CommandBinding> bindings){
            var map=new HashMap<String,List<CommandBinding>>();
            for(var b:bindings)if(b.enabled&&!b.key.isEmpty())map.computeIfAbsent(b.key,k->new ArrayList<>()).add(b);
            map.values().forEach(list->list.sort(Comparator.comparingInt((CommandBinding b)->Integer.bitCount(b.modifiers)).reversed().thenComparingInt(b->b.islands.isEmpty()?1:0)));
            byKey=map;clear();
        }
        Result input(String key,int modifiers,int action,boolean module,boolean connected,int context,boolean hypixel){
            return input(key,modifiers,action,module,connected,context,hypixel,"");
        }
        boolean needsIsland(String key){return byKey.getOrDefault(key,List.of()).stream().anyMatch(b->!b.islands.isEmpty());}
        Result input(String key,int modifiers,int action,boolean module,boolean connected,int context,boolean hypixel,String island){
            if(action==0){down.remove(key);claimed.remove(key);return Result.NONE;}
            if(action!=1)return claimed.contains(key)?new Result(true,null):Result.NONE;
            if(!down.add(key))return claimed.contains(key)?new Result(true,null):Result.NONE;
            if(!module||!connected||context==0)return Result.NONE;
            for(var b:byKey.getOrDefault(key,List.of()))if(b.matches(modifiers&15,context,hypixel,island)){
                claimed.add(key);return new Result(true,b.command);
            }
            return Result.NONE;
        }
        void clear(){down.clear();claimed.clear();}
        boolean held(){return !down.isEmpty();}
    }
}
