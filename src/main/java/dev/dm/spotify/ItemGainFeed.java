package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * One shared "item added" signal, like SkyHanni's ItemAddEvent: positive [Sacks] changes plus
 * new items in the player's own inventory. Menu transfers, sack withdrawals and re-picking items
 * you just dropped are not gains. Inventory reads are cached per slot by stack identity and count,
 * so a quiet tick costs 41 reference comparisons.
 */
final class ItemGainFeed {
    enum Source { SACKS, INVENTORY }
    record Gain(String id,long amount,Source source,ItemStack stack) {}
    static final Pattern SACK_LINE=Pattern.compile(" *([+-][\\d,]+) (.+?) \\((.+)\\)");
    static final Pattern SACK_MOVE=Pattern.compile("^Moved ([\\d,]+) (.+) from your Sacks to your inventory\\.$");
    private static final long MENU_GRACE=1_500_000_000L,SACK_MENU_GRACE=10_000_000_000L,DROP_MEMORY=30_000_000_000L,MOVE_MEMORY=3_000_000_000L;
    private static final int SLOTS=41;

    private final List<Consumer<Gain>> listeners=new ArrayList<>();
    private final ItemStack[] slotRef=new ItemStack[SLOTS];
    private final int[] slotCount=new int[SLOTS];
    private final String[] slotId=new String[SLOTS];
    private Map<String,Long> counts=null;
    private final Map<String,long[]> dropped=new HashMap<>();   // id -> {amount, time}
    private final Map<String,long[]> withdrawn=new HashMap<>();
    private Object world;
    private long menuClosedAt,sackMenuClosedAt;
    private boolean menuOpen,sackMenuOpen;

    void listen(Consumer<Gain> listener){listeners.add(listener);}
    private void emit(String id,long amount,Source source,ItemStack stack){
        if(id==null||id.isEmpty()||amount<=0)return;
        var gain=new Gain(id,amount,source,stack);
        for(var l:listeners)try{l.accept(gain);}catch(RuntimeException ignored){}
    }

    // ---------- chat ----------
    void message(Component message){
        String text=SkyText.clean(message.getString()).trim();
        var move=SACK_MOVE.matcher(text);
        if(move.matches()){String id=SkyData.idForName(move.group(2));if(id!=null)withdrawn.put(id,new long[]{SkyText.parse(move.group(1)),System.nanoTime()});return;}
        if(!text.startsWith("[Sacks]"))return;
        if(sackMenuOpen||System.nanoTime()-sackMenuClosedAt<SACK_MENU_GRACE)return;
        String added=hover(message,"Added");
        if(added.isEmpty())return;
        for(var change:sackChanges(added))emit(change.getKey(),change.getValue(),Source.SACKS,null);
    }
    /** Parses the hover text of a [Sacks] message into internal IDs and positive amounts. */
    static List<Map.Entry<String,Long>> sackChanges(String hover){
        var out=new ArrayList<Map.Entry<String,Long>>();
        var m=SACK_LINE.matcher(SkyText.clean(hover));
        while(m.find()){
            long delta=SkyText.parse(m.group(1).replace("+",""));if(delta<=0||m.group(1).startsWith("-"))continue;
            String id=SkyData.idForName(m.group(2));if(id!=null)out.add(Map.entry(id,delta));
        }
        return out;
    }
    private static String hover(Component c,String prefix){
        var found=new String[]{""};
        visit(c,part->{
            if(!found[0].isEmpty())return;
            if(part.getStyle().getHoverEvent() instanceof HoverEvent.ShowText show){String t=SkyText.clean(show.value().getString());if(t.startsWith(prefix))found[0]=t;}
        });
        return found[0];
    }
    private static void visit(Component c,Consumer<Component> f){f.accept(c);for(var s:c.getSiblings())visit(s,f);}

    // ---------- inventory ----------
    void tick(Minecraft mc){
        var player=mc.player;
        if(player==null||mc.level==null){reset();world=null;return;}
        if(world!=mc.level){world=mc.level;reset();}
        long now=System.nanoTime();
        var screen=mc.gui.screen();
        boolean menu=screen instanceof AbstractContainerScreen<?>&&!(screen instanceof InventoryScreen);
        boolean sack=menu&&SkyText.clean(screen.getTitle().getString()).contains("Sack");
        if(menu){menuOpen=true;sackMenuOpen|=sack;}
        else if(menuOpen){menuOpen=false;menuClosedAt=now;if(sackMenuOpen){sackMenuOpen=false;sackMenuClosedAt=now;}counts=null;}
        var inv=player.getInventory();
        boolean changed=counts==null;
        for(int i=0;i<SLOTS;i++){
            var stack=i<inv.getContainerSize()?inv.getItem(i):ItemStack.EMPTY;
            if(stack!=slotRef[i]||stack.getCount()!=slotCount[i]){changed=true;if(stack!=slotRef[i])slotId[i]=null;slotRef[i]=stack;slotCount[i]=stack.getCount();}
        }
        if(!changed)return;
        var next=new HashMap<String,Long>();var sample=new HashMap<String,ItemStack>();
        for(int i=0;i<SLOTS;i++){
            var stack=slotRef[i];if(stack==null||stack.isEmpty())continue;
            if(slotId[i]==null)slotId[i]=SkyItems.trackerId(stack);
            if(slotId[i].isEmpty())continue;
            next.merge(slotId[i],(long)stack.getCount(),Long::sum);sample.putIfAbsent(slotId[i],stack);
        }
        var previous=counts;counts=next;
        if(previous==null||menu||now-menuClosedAt<MENU_GRACE)return;
        dropped.values().removeIf(v->now-v[1]>DROP_MEMORY);withdrawn.values().removeIf(v->now-v[1]>MOVE_MEMORY);
        var ids=new HashSet<String>(previous.keySet());ids.addAll(next.keySet());
        for(String id:ids){
            long delta=next.getOrDefault(id,0L)-previous.getOrDefault(id,0L);
            if(delta<0){dropped.merge(id,new long[]{-delta,now},(a,b)->new long[]{a[0]+b[0],now});continue;}
            delta=offset(withdrawn,id,delta);delta=offset(dropped,id,delta);
            if(delta>0)emit(id,delta,Source.INVENTORY,sample.get(id)==null?null:sample.get(id).copy());
        }
    }
    private static long offset(Map<String,long[]> memory,String id,long delta){
        var m=memory.get(id);if(m==null||delta<=0)return delta;
        long used=Math.min(m[0],delta);m[0]-=used;if(m[0]<=0)memory.remove(id);return delta-used;
    }
    private void reset(){Arrays.fill(slotRef,null);Arrays.fill(slotId,null);Arrays.fill(slotCount,0);counts=null;dropped.clear();withdrawn.clear();}
}
