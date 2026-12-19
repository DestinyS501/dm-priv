package dev.dm.spotify;

import java.util.*;

/**
 * /dm slayer luck: per slayer and tier, every rare drop's odds (wiki base chance × magic find),
 * how many you got, how many were expected for your kills, and your luck, plus a coin-weighted total.
 */
final class SlayerLuckPage {
    private SlayerLuckPage(){}
    private static SlayerData.Kind selected;
    private static int tier;

    static void open(){open((SlayerData.Kind)null);}
    static void open(SlayerData.Kind kind){
        if(kind!=null&&kind!=selected){selected=kind;tier=0;}
        if(selected==null)selected=SlayerProfitPage.defaultKind();
        DmStudio.show(()->new FormPage("Drop luck","Your rare slayer drops against the odds.",DmHome.Category.SLAYER,SlayerLuckPage::build).standalone());
    }

    private static void build(FormPage p,DmStudio.Form w,DmStudio.Form i){
        var kinds=SlayerData.Kind.values();
        for(int r=0;r<3;r++){
            var a=kinds[r*2];var b=kinds[r*2+1];
            w.buttons(SlayerProfitPage.shortName(a),a==selected?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{selected=a;tier=0;p.refresh();},
                      SlayerProfitPage.shortName(b),b==selected?DmUi.Kind.PRIMARY:DmUi.Kind.SECONDARY,()->{selected=b;tier=0;p.refresh();});
        }
        var k=selected;var tracker=ProfitTrackers.SLAYER;
        var tiers=new TreeMap<Integer,ProfitTracker.Data>(Comparator.reverseOrder());
        for(var e:tracker.total.entrySet()){
            if(!e.getKey().startsWith(k.boss))continue;
            int t=(int)SlayerDrops.split(e.getKey())[1];if(t>0&&e.getValue().counter("kills")>0)tiers.put(t,e.getValue());
        }
        if(tiers.isEmpty()){w.header(k.boss);w.note("No "+k.boss+" kills recorded yet.");sidebar(i,p);return;}
        if(!tiers.containsKey(tier))tier=tiers.firstKey();
        var order=new ArrayList<>(tiers.keySet());
        if(order.size()>1)w.choice("Tier",order,()->tier,v->{tier=v;p.refresh();},v->"Tier "+SkyText.toRoman(v)+" · "+SkyText.grouped(tiers.get(v).counter("kills"))+" kills");

        var d=tiers.get(tier);long kills=d.counter("kills");
        double mf=Math.max(0,ProfitTrackers.settings().magicFind);
        w.header(k.boss+" "+SkyText.toRoman(tier)+" · "+SkyText.grouped(kills)+" kills");
        var drops=SlayerDrops.drops(k.boss,tier);
        if(drops==null){w.note("Loading drop odds from the wiki…");sidebar(i,p);return;}

        record Row(SlayerDrops.Drop drop,String id,long got,SlayerDrops.Luck luck,double price) {
            /** Expected several, never recorded: almost certainly not reaching the tracker (e.g. straight to a sack). */
            boolean untracked(){return got==0&&luck.expected()>=5;}
        }
        var rows=new ArrayList<Row>();
        var tracked=SkyData.items().slayer().get(k.boss);
        for(var drop:drops){
            String id=drop.itemId();if(drop.chance()>=5||id==null)continue;
            if(tracked!=null&&!tracked.isEmpty()&&!tracked.contains(id))continue;
            var e=d.items.get(id);long got=e==null?0:e.timesGained;
            var l=SlayerDrops.luck(k.boss,tier,id,kills,got);if(l==null)continue;
            rows.add(new Row(drop,id,got,l,ProfitTracker.price(id)));
        }
        if(rows.isEmpty()){w.note("No rare drops listed for this tier.");sidebar(i,p);return;}

        // Overall: rare drops you could reasonably have seen, and coins from them against expected coins.
        long gotAll=0;double expAll=0,coins=0,expCoins=0;
        for(var r:rows){if(r.untracked())continue;gotAll+=r.got();expAll+=r.luck().expected();coins+=r.got()*r.price();expCoins+=r.luck().expected()*r.price();}
        w.note("§fOverall: "+pct(gotAll,expAll)+" §7("+gotAll+" rare drops vs "+fmt(expAll)+" expected)");
        if(expCoins>0)w.note("§fBy value: "+pct(coins,expCoins)+" §7("+SkyText.coins(coins)+" vs "+SkyText.coins(expCoins)+" expected)");
        w.note("§8Odds: wiki base chance × (1 + "+Math.round(mf)+" MF / 100). Current magic find is used for all past kills.");

        rows.sort(Comparator.comparingDouble((Row r)->r.drop().chance()));
        w.header("Drops, rarest first");
        for(var r:rows){
            double perKill=r.drop().chance()/100*(1+mf/100);
            String odds="1 in "+SkyText.grouped(Math.max(1,Math.round(1/perKill)));
            String line="§f"+r.drop().name()+" §8"+trim(r.drop().chance())+"% · "+odds+(r.price()>0?" · "+SkyText.coins(r.price()):"");
            w.note(line);
            String result=r.untracked()?"§8not recorded · "+fmt(r.luck().expected())+" expected, so it likely skips the tracker; left out of overall"
                :r.got()==0&&r.luck().expected()<0.5?"§8none yet · "+fmt(r.luck().expected())+" expected"
                :"  "+SlayerDrops.luckLine(r.luck());
            w.note("   "+result);
        }
        sidebar(i,p);
    }
    private static void sidebar(DmStudio.Form i,FormPage p){
        var st=ProfitTrackers.settings();
        i.header("Magic find");
        i.toggle("Read from tab list","Uses the Stats widget's Magic Find line when it is shown.",()->st.magicFindAuto,()->{st.magicFindAuto=!st.magicFindAuto;ProfitTrackers.save();});
        i.slider("Magic find",0,600,1,()->st.magicFind,v->{st.magicFind=Math.round(v);st.magicFindAuto=false;ProfitTrackers.save();},v->String.valueOf(Math.round(v)));
        i.note("Setting it by hand turns off reading from the tab list.");
        i.header("Tracker");
        i.toggle("Luck in tracker hovers","Adds these luck lines when you hover a drop in the slayer tracker.",()->st.luckTooltip,()->{st.luckTooltip=!st.luckTooltip;ProfitTrackers.save();});
    }
    static String pct(double got,double expected){
        if(expected<=0)return "§7—";
        int v=(int)Math.round(got/expected*100);
        return (v>=120?"§a":v>=80?"§e":"§c")+v+"% luck";
    }
    private static String fmt(double v){return String.format(Locale.ROOT,v<10?"%.2f":"%.0f",v);}
    private static String trim(double v){return String.format(Locale.ROOT,"%.4f",v).replaceAll("0+$","").replaceAll("\\.$","");}
}
