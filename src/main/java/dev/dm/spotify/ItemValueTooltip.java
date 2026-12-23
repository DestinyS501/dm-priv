package dev.dm.spotify;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.*;

/**
 * DM's value strip on SkyBlock tooltips: "◆ DM value │ craft │ npc" (bazaar items show buy, sell
 * and spread). Shift expands it into a tree of upgrades and craft materials. Each item's lines are
 * built once per price/recipe refresh and cached by uuid (or custom data) and stack size.
 */
final class ItemValueTooltip {
    private record Key(String key,int count,long prices,long items,long sales,long recipes,long saleRetry,long recipeRetry,int enchantCap,int starCap,SkyData.Source source) {}
    private static net.minecraft.world.item.component.CustomData lastData;
    private static net.minecraft.nbt.CompoundTag lastTag;
    private static String lastIdentity;
    private static boolean skyItem;
    private record Node(String text,List<String> children) {}
    private static final Map<Key,List<Component>[]> CACHE=new LinkedHashMap<>(256,0.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Key,List<Component>[]> e){return size()>256;}
    };
    static final String SEP=" §8│ ";
    private ItemValueTooltip(){}

    /** The cached lines for a stack: [compact, shift tree, side panel], or null for non-SkyBlock items. */
    static List<Component>[] lines(net.minecraft.world.item.ItemStack stack){
        if(stack==null||stack.isEmpty())return null;
        return lines(stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),stack.getCount());
    }
    static synchronized List<Component>[] lines(net.minecraft.world.item.component.CustomData data,int count){
        if(data==null)return null;
        // CustomData is immutable: both tooltip and side panel can reuse one copied tag.
        if(data!=lastData){
            var root=data.copyTag();var tag=root.contains("id")?root:root.getCompoundOrEmpty("ExtraAttributes");lastData=data;lastTag=tag;
            skyItem=!SkyItems.baseId(tag).isEmpty();
            String uuid=tag.getStringOr("uuid","");lastIdentity=uuid.isEmpty()?tag.toString():uuid+"#"+tag.toString();
        }
        if(!skyItem)return null;
        var s=EconomyTools.settings();
        long now=System.currentTimeMillis();
        var key=new Key(lastIdentity,count,SkyData.prices().version(),SkyData.itemVersion(),LastSold.version(),CraftCost.version(),LastSold.retryVersion(now),CraftCost.retryVersion(now),s.enchantCap,s.starCap,s.valueSource);
        var cached=CACHE.get(key);
        if(cached==null){cached=build(lastTag,count);CACHE.put(key,cached);}
        return cached;
    }
    /** One item's value as the tooltip shows it: bazaar price for plain bazaar items, else the estimate. */
    static double unitValue(net.minecraft.nbt.CompoundTag tag){
        var r=ItemValue.of(tag);if(r==null)return 0;
        var src=EconomyTools.settings().valueSource;
        var bz=SkyData.prices().bazaar().get(SkyData.bazaarKey(r.id()));
        if(bz!=null&&(bz.buy()>0||bz.sell()>0)&&r.parts().isEmpty())return src==SkyData.Source.INSTANT_BUY?(bz.buy()>0?bz.buy():bz.sell()):(bz.sell()>0?bz.sell():bz.buy());
        return Math.max(r.total(),SkyData.npc(r.id()));
    }
    static void initialize(){
        ItemTooltipCallback.EVENT.register((stack,context,flag,lines)->{
            if(!EconomyTools.tooltipValuesVisible())return;
            try{
                var cached=lines(stack);if(cached==null)return;
                lines.addAll(Minecraft.getInstance().hasShiftDown()?cached[1]:cached[0]);
            }catch(RuntimeException ignored){}
        });
    }

    static String spread(double from,double to){
        if(from<=0||to<=0)return "";
        long pct=Math.round((to-from)/from*100);
        return pct==0?"§7±0%":(pct>0?"§a+":"§c")+pct+"%";
    }

    @SuppressWarnings("unchecked")
    static List<Component>[] build(net.minecraft.nbt.CompoundTag tag,int count){
        var r=ItemValue.of(tag);
        if(r==null)return new List[]{List.of(),List.of(),List.of()};
        var src=EconomyTools.settings().valueSource;
        String id=r.id(),raw=SkyItems.baseId(tag);
        var bz=SkyData.prices().bazaar().get(SkyData.bazaarKey(id));
        boolean bazaar=bz!=null&&(bz.buy()>0||bz.sell()>0)&&r.parts().isEmpty();
        double npc=SkyData.npc(id.contains(";")?raw:id);
        double upgrades=r.total()-r.base();
        boolean craftable=!id.contains(";")&&!Set.of("ENCHANTED_BOOK","PET","RUNE","UNIQUE_RUNE").contains(raw);
        var craft=craftable&&!bazaar?CraftCost.of(raw):null;
        double craftTotal=craft==null?0:craft.total()+upgrades;
        double value=bazaar?(src==SkyData.Source.INSTANT_BUY?bz.buy():bz.sell()):r.total();
        if(value<=0&&craftTotal<=0&&npc<=0)return new List[]{List.of(),List.of(),List.of()};
        long soldAt=bazaar?0:SkyData.lastSoldAt(id);
        String soldAge=soldAt>0?LastSold.age(System.currentTimeMillis()-soldAt)+" ago":"";

        // ---- compact strip ----
        var strip=new StringBuilder("§b◆ DM ");
        if(bazaar){
            strip.append("§7buy §6").append(SkyText.coins(bz.buy())).append(SEP).append("§7sell §6").append(SkyText.coins(bz.sell()));
            String sp=spread(bz.buy(),bz.sell());if(!sp.isEmpty())strip.append(SEP).append("§7spread ").append(sp);
        }else strip.append("§6").append(value>0?SkyText.coins(value):"?");
        if(!soldAge.isEmpty())strip.append(" §8(sold ").append(soldAge).append(")");
        if(craftTotal>0){
            strip.append(SEP).append("§7craft §e").append(SkyText.coins(craftTotal));
            if(!bazaar){String sp=spread(craftTotal,value);if(!sp.isEmpty())strip.append(" §8(").append(sp).append("§8)");}
        }
        if(npc>0)strip.append(SEP).append("§7npc §f").append(SkyText.coins(npc));
        boolean more=!r.parts().isEmpty()||craft!=null||r.base()>0&&upgrades>0;
        if(more)strip.append(" §8⇧");
        var compact=new ArrayList<Component>();compact.add(Component.literal(strip.toString()));
        if(count>1&&value>0)compact.add(Component.literal("§8  ×"+count+" → §6"+SkyText.coins(value*count)));
        // A plain bazaar item (raw materials, books): the price line says it all, no breakdown or panel.
        if(bazaar)return new List[]{List.copyOf(compact),List.copyOf(compact),List.of()};

        // ---- shift tree ----
        var full=new ArrayList<Component>();
        full.add(Component.literal("§b◆ DM §6"+(value>0?SkyText.coins(value):"?")+(value>0?" §8("+SkyText.grouped(Math.round(value))+")":"")));
        if(!soldAge.isEmpty())full.add(Component.literal("§8  none listed · last sold "+soldAge));
        if(bazaar){
            String sp=spread(bz.buy(),bz.sell());
            full.add(Component.literal("§7  buy §6"+SkyText.coins(bz.buy())+SEP+"§7sell §6"+SkyText.coins(bz.sell())+(sp.isEmpty()?"":SEP+"§7spread "+sp)));
        }
        var nodes=new ArrayList<Node>();
        if(r.base()>0&&!bazaar&&!r.parts().isEmpty())nodes.add(new Node("§7base §6"+SkyText.coins(r.base()),new ArrayList<>()));
        for(var p:r.parts()){
            if(p.order()<0){if(!nodes.isEmpty())nodes.getLast().children().add("§8"+SkyText.clean(p.label()).trim()+(p.value()>0?" §6"+SkyText.coins(p.value()):""));continue;}
            nodes.add(new Node("§7"+lower(p.label())+" §6"+SkyText.coins(p.value()),new ArrayList<>()));
        }
        if(npc>0)nodes.add(new Node("§7npc §f"+SkyText.coins(npc),new ArrayList<>()));
        if(craft!=null){
            var kids=new ArrayList<String>();
            for(var l:craft.lines().subList(0,Math.min(8,craft.lines().size())))
                kids.add("§7"+SkyText.clean(SkyData.displayName(l.id()))+(l.amount()>1?" ×"+SkyText.grouped(l.amount()):"")+" §6"+SkyText.coins(l.cost()));
            if(craft.lines().size()>8)kids.add("§8+"+(craft.lines().size()-8)+" more");
            String sp=bazaar?"":spread(craftTotal,value);
            nodes.add(new Node("§7craft materials §e"+SkyText.coins(craft.total())+(upgrades>0?" §8+ upgrades":"")+(sp.isEmpty()?"":" §8("+sp+"§8)"),kids));
        }else if(craftable&&CraftCost.recipes(raw)==null)nodes.add(new Node("§8craft cost loading…",new ArrayList<>()));
        for(int i=0;i<nodes.size();i++){
            boolean last=i==nodes.size()-1;var n=nodes.get(i);
            full.add(Component.literal("§8 "+(last?"└ ":"├ ")+n.text()));
            for(int k=0;k<n.children().size();k++)full.add(Component.literal("§8 "+(last?"   ":"│  ")+n.children().get(k)));
        }
        if(count>1&&value>0)full.add(Component.literal("§8  ×"+count+" → §6"+SkyText.coins(value*count)));

        // ---- side panel: two columns ("label\tvalue"), every material, and the sums ----
        var panel=new ArrayList<Component>();
        panel.add(Component.literal("§b◆ DM value\t§6"+(value>0?SkyText.coins(value):"?")));
        if(!soldAge.isEmpty())panel.add(Component.literal("§7 none listed · last sold\t§8"+soldAge));
        if(bazaar){
            panel.add(Component.literal("§7 bazaar buy\t§6"+SkyText.coins(bz.buy())));
            panel.add(Component.literal("§7 bazaar sell\t§6"+SkyText.coins(bz.sell())));
            String sp=spread(bz.buy(),bz.sell());if(!sp.isEmpty())panel.add(Component.literal("§7 spread\t"+sp));
        }
        if(npc>0)panel.add(Component.literal("§7 npc sell\t§f"+SkyText.coins(npc)));
        if(count>1&&value>0)panel.add(Component.literal("§7 ×"+count+" stack\t§6"+SkyText.coins(value*count)));
        if(!r.parts().isEmpty()){
            panel.add(Component.literal(""));
            panel.add(Component.literal("§e§lValue breakdown"));
            if(r.base()>0)panel.add(Component.literal("§7 base item\t§6"+SkyText.coins(r.base())));
            for(var p:r.parts()){
                if(p.order()<0){panel.add(Component.literal("§8   "+SkyText.clean(p.label()).trim()+(p.value()>0?"\t§8"+SkyText.coins(p.value()):"")));continue;}
                panel.add(Component.literal("§7 "+lower(p.label())+"\t§6"+SkyText.coins(p.value())));
            }
            panel.add(Component.literal("§8 ─────────────"));
            panel.add(Component.literal("§f = total\t§6"+SkyText.coins(r.total())));
        }
        if(craft!=null){
            panel.add(Component.literal(""));
            panel.add(Component.literal("§e§lCraft-up cost"));
            for(var l:craft.lines())
                panel.add(Component.literal("§7 "+SkyText.clean(SkyData.displayName(l.id()))+(l.amount()>1?" §8×"+SkyText.grouped(l.amount()):"")+"\t§6"+SkyText.coins(l.cost())));
            panel.add(Component.literal("§8 ─────────────"));
            panel.add(Component.literal("§7 materials\t§e"+SkyText.coins(craft.total())));
            if(upgrades>0)panel.add(Component.literal("§7 + upgrades\t§e"+SkyText.coins(upgrades)));
            String sp=bazaar?spread(craftTotal,value):spread(craftTotal,value);
            panel.add(Component.literal("§f = craft total\t§e"+SkyText.coins(craftTotal)+(sp.isEmpty()?"":" §8("+sp+"§8)")));
        }else if(craftable&&CraftCost.recipes(raw)==null){panel.add(Component.literal(""));panel.add(Component.literal("§8Craft-up cost loading…"));}
        return new List[]{List.copyOf(compact),List.copyOf(full),List.copyOf(panel)};
    }
    private static String lower(String label){
        String plain=SkyText.clean(label);
        return plain.isEmpty()?plain:Character.toLowerCase(plain.charAt(0))+plain.substring(1);
    }
}
