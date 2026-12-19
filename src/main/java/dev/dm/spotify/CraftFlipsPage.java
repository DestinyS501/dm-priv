package dev.dm.spotify;

/** Craft flips list and settings; the same list sits beside the bazaar menu. */
final class CraftFlipsPage {
    private CraftFlipsPage(){}
    static void open(DmHome.Category section){
        CraftFlips.want();
        DmStudio.show(()->new FormPage("Craft flips","Bazaar items worth more than their ingredients cost.",section,(p,w,i)->{
            var s=ProfitTrackers.settings();
            var list=CraftFlips.flips();
            w.header("Best flips now");
            if(CraftFlips.loading())w.note("Reading recipes "+CraftFlips.loaded()+"/"+Math.max(CraftFlips.total(),CraftFlips.loaded())+"… First time only: they're saved and load at once next time. Reopen to refresh.");
            if(list.isEmpty()&&!CraftFlips.loading())w.note("No flips above your limits right now.");
            for(var f:list.subList(0,Math.min(30,list.size()))){
                var lines=CraftFlips.detail(f);
                w.note("§f"+CraftFlips.name(f.id())+" §a+"+SkyText.coins(f.profit())+" §8("+Math.round(f.margin()*100)+"%) · cost "+SkyText.coins(f.cost())+" · sells "+SkyText.coins(f.week())+"/wk"+(f.recipe().forge()?" · forge":""));
                for(var l:lines.subList(2,2+f.recipe().inputs().size()))w.note("  "+l);
                for(var l:CraftFlips.competitionLines(f.market()))w.note("  "+l);
            }
            w.note("Ingredients at instant-buy price; the item sold with a sell offer at the current lowest offer, minus bazaar tax. Prices move: check before buying in bulk.");
            i.header("Limits");
            i.slider("Min weekly sales",0,1_000_000,10_000,()->s.flipMinWeek,v->{s.flipMinWeek=v;ProfitTrackers.save();},v->SkyText.coins(v));
            i.slider("Bazaar tax",0,1.25,0.125,()->s.flipTax,v->{s.flipTax=Math.round(v*1000)/1000.0;ProfitTrackers.save();},v->String.format(java.util.Locale.ROOT,"%.3f%%",v));
            i.toggle("Hide crowded flips","Skips items with High competition: 450+ sell offers, 15+ offers at the best price, or over 10 days of stock already listed.",()->s.flipHideCrowded,()->{s.flipHideCrowded=!s.flipHideCrowded;ProfitTrackers.save();});
            i.note("Competition: §aLow§7, §eMedium§7 or §cHigh§7, from the sell offers you'd list against.");
            i.toggle("Include forge recipes","Forge items take hours to make.",()->s.flipForge,()->{s.flipForge=!s.flipForge;ProfitTrackers.save();});
            i.header("Beside the bazaar");
            i.toggle("Show flips in the bazaar","A list next to the bazaar menu; click one to search it.",()->s.flipsHud,()->{s.flipsHud=!s.flipsHud;ProfitTrackers.save();});
            i.slider("Rows",3,20,1,()->s.flipRows,v->{s.flipRows=(int)Math.round(v);ProfitTrackers.save();},v->String.valueOf(Math.round(v)));
        }));
    }
}
