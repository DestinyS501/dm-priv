package dev.dm.spotify;

import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.network.chat.*;
import java.util.*;

final class ChatChecks {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Chat check "+checks);}
    private static GuiMessage message(String text,int tick){return new GuiMessage(tick,Component.literal(text),null,GuiMessageSource.SYSTEM_SERVER,null);}
    static int run(){
        var defaults=new ChatTools.Settings();check(!defaults.tabs&&!defaults.compact&&!defaults.highlights&&!defaults.routeMessages);
        for(var pair:Map.of(
            "§9Party §8> §b[MVP+] Foo ●: hello",ChatChannel.PARTY,
            "Guild > [MVP++] Foo [F7]: hi",ChatChannel.GUILD,
            "Co-op > Foo: hi",ChatChannel.COOP,
            "From [MVP+] Someone: hello",ChatChannel.PRIVATE,
            "To Someone: hello",ChatChannel.PRIVATE,
            "[400] [MVP+] Someone: hello",ChatChannel.GLOBAL,
            "[SkyHanni] New rabbits are available!",ChatChannel.SYSTEM,
            "[MVP+] Someone joined the party!",ChatChannel.PARTY).entrySet())check(ChatRules.channel(pair.getKey(),false,false)==pair.getValue());
        check(ChatRules.channel("[DM] Tools: hello",true,false)==ChatChannel.SYSTEM);
        check(ChatRules.channel("[NPC] Trevor: Hello",false,false)==ChatChannel.SYSTEM);
        check(ChatRules.channel("<Someone> hello",false,true)==ChatChannel.GLOBAL);
        check(ChatRules.partner("From [MVP+] Someone: hi").equals("Someone"));
        for(String bad:List.of("Party > From Someone: hi","From Bad Name: hi","From /pc: hi","From Someone hi"))check(ChatRules.partner(bad).isEmpty());
        var matcher=ChatRules.matcher("Me",List.of("rare drop","[literal]"),false,true);
        check(ChatRules.mentioned("Party > Foo: hey ME",ChatChannel.PARTY,matcher));
        check(!ChatRules.mentioned("Party > Me: hey Foo",ChatChannel.PARTY,matcher));
        check(!ChatRules.mentioned("To Me: rare drop",ChatChannel.PRIVATE,matcher));
        check(!ChatRules.mentioned("From Foo: Something",ChatChannel.PRIVATE,matcher));
        check(ChatRules.mentioned("RARE DROP!",ChatChannel.SYSTEM,matcher));
        check(ChatRules.mentioned("[literal]",ChatChannel.SYSTEM,matcher));
        check(!ChatRules.mentioned("meadow",ChatChannel.SYSTEM,matcher));
        var cased=ChatRules.matcher("Steve",List.of("vang"),true,true);
        check(ChatRules.mentioned("Party > [MVP+] Foo: yo steve come here",ChatChannel.PARTY,cased));
        check(ChatRules.mentioned("Party > [MVP+] Foo: STEVE!!",ChatChannel.PARTY,cased));
        check(!ChatRules.mentioned("Party > [MVP+] Steve: hi all",ChatChannel.PARTY,cased));
        check(!ChatRules.mentioned("Party > Foo: steveX",ChatChannel.PARTY,cased));
        check(ChatRules.mentioned("Party > Foo: vang time",ChatChannel.PARTY,cased)&&!ChatRules.mentioned("Party > Foo: Vang time",ChatChannel.PARTY,cased));
        check(ChatRules.matcher("",List.of(),false,true)==null);
        check(!ChatRules.matcher("",List.of("Foo"),true,true).matcher("foo").find());
        check(ChatRules.matcher("Foo",List.of(),true,true).matcher("foo").find());
        for(var c:ChatChannel.values())check(ChatRules.route("/dm",c,"Someone").equals("/dm"));
        check(ChatRules.route("!cl",ChatChannel.PARTY,"").equals("/pc !cl"));
        check(ChatRules.route("hi",ChatChannel.GUILD,"").equals("/gc hi"));
        check(ChatRules.route("hi",ChatChannel.COOP,"").equals("/cc hi"));
        check(ChatRules.route("hi",ChatChannel.PRIVATE,"")==null);
        check(ChatRules.route("hi",ChatChannel.PRIVATE,"Foo").equals("/msg Foo hi"));
        for(String ignored:List.of("-----","▬▬▬▬▬","Already counted (2)","Already counted (19)","Already counted [x4]","Already counted ×4",""))check(!ChatRules.compactable(ignored));
        check(ChatRules.compactable("normal message"));
        var old=ChatTools.settings;var settings=new ChatTools.Settings();settings.compact=true;ChatTools.settings=settings;
        var history=new ArrayList<GuiMessage>();var lines=new ArrayList<GuiMessage.Line>();
        GuiMessage first=ChatTools.receive(message("hello",10),history,lines);history.addFirst(first);
        GuiMessage second=ChatTools.receive(message("hello",20),history,lines);history.addFirst(second);
        check(history.size()==1&&second.content().getString().equals("hello (2)"));
        GuiMessage third=ChatTools.receive(message("other",30),history,lines);history.addFirst(third);
        GuiMessage fourth=ChatTools.receive(message("hello",40),history,lines);history.addFirst(fourth);
        check(history.size()==3&&fourth.content().getString().equals("hello"));
        settings.consecutiveOnly=false;
        GuiMessage fifth=ChatTools.receive(message("other",50),history,lines);history.addFirst(fifth);
        check(history.size()==3&&fifth.content().getString().equals("other (2)"));
        GuiMessage late=ChatTools.receive(message("other",5000),history,lines);history.addFirst(late);
        check(history.size()==4&&late.content().getString().equals("other"));
        // Different hover/click data must not be lost even when the visible text matches.
        var link=new GuiMessage(5010,Component.literal("other").withStyle(s->s.withClickEvent(new ClickEvent.SuggestCommand("/dm"))),null,GuiMessageSource.SYSTEM_SERVER,null);
        var prepared=ChatTools.receive(link,history,lines);check(prepared==link&&history.size()==4);
        settings.tabs=true;ChatTools.select(ChatChannel.PARTY);
        check(ChatTools.visible(message("Party > Foo: hi",0)));
        check(!ChatTools.visible(message("Guild > Foo: hi",0)));
        ChatTools.select(ChatChannel.ALL);check(ChatTools.visible(message("Guild > Foo: hi",0)));
        settings.tabs=false;settings.compact=false;
        check(ChatTools.receive(link,history,lines)==link);
        var dirty=new ChatTools.Settings();dirty.keywords=new ArrayList<>(Arrays.asList(null,"a","a","\n","b"));dirty.hiddenTabs=new HashSet<>(Arrays.asList(null,ChatChannel.ALL));dirty.highlightOpacity=Double.NaN;dirty.compactSeconds=-3;dirty.sanitize();
        check(dirty.keywords.equals(List.of("a","b"))&&dirty.hiddenTabs.isEmpty()&&dirty.highlightOpacity==.28&&dirty.compactSeconds==5);
        ChatTools.settings=old;ChatTools.clearHistory();return checks;
    }
}
