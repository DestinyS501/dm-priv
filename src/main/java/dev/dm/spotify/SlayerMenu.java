package dev.dm.spotify;

import java.util.*;

/** Parse only the two real Slayer menus, never arbitrary inventory lore. */
final class SlayerMenu {
    record Item(String name,String id,List<String> lore) {}
    record Selection(SlayerData.Kind kind,String id,String name) {}
    static Selection read(String title,List<Item> items){
        title=SlayerData.clean(title);
        if(title.endsWith(" RNG Meter")){
            var kind=SlayerData.Kind.find(title.substring(0,title.length()-10));
            if(kind==null)return null;
            for(var item:items)if(item.lore.stream().map(SlayerData::clean).anyMatch(s->s.equals("SELECTED")||s.equals("SELECTED!")))
                return new Selection(kind,item.id,item.name);
            // Absence of a selection on one page is not evidence that no item is selected.
            return null;
        }
        if(!title.equals("Slayer")||items.size()<=35)return null;
        var lore=items.get(35).lore.stream().map(SlayerData::clean).toList();
        if(lore.isEmpty())return null;
        var kind=SlayerData.Kind.find(lore.getFirst());
        if(kind==null)return null;
        int at=lore.indexOf("Selected Drop");
        if(at<0||at+1>=lore.size())return null;
        String name=lore.get(at+1);
        if(name.equals("None")||name.equals("No item selected!")||name.equals("No Selected Drop"))name="";
        return new Selection(kind,"",name);
    }
}
