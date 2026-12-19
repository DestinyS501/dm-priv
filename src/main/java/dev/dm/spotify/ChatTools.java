package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Local chat presentation. Uses vanilla's bounded history, wrapping, scrolling and click handling. */
public final class ChatTools {
    static final class Settings {
        boolean tabs=false,compact=false,highlights=false,routeMessages=false,followChannel=true;
        boolean rightClickCopy=true,consecutiveOnly=true,yourName=true,matchCase=false,wholeWords=true,mentionSound=false;
        int compactSeconds=120,highlightColor=0xB88CFF;
        double highlightOpacity=.28;
        List<String> keywords=new ArrayList<>();
        Set<ChatChannel> hiddenTabs=new HashSet<>();
        void sanitize(){
            compactSeconds=Math.clamp(compactSeconds,5,600);highlightColor&=0xFFFFFF;
            highlightOpacity=Double.isFinite(highlightOpacity)?Math.clamp(highlightOpacity,.05,.8):.28;
            if(keywords==null)keywords=new ArrayList<>();
            keywords=new ArrayList<>(keywords.stream().filter(Objects::nonNull).map(String::trim).filter(s->!s.isEmpty()&&s.length()<=80&&!s.contains("\n")&&!s.contains("\r")).distinct().limit(32).toList());
            if(hiddenTabs==null)hiddenTabs=new HashSet<>();hiddenTabs.remove(null);hiddenTabs.remove(ChatChannel.ALL);
        }
    }
    static Settings settings=new Settings();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-chat.json");}
    static final class Entry {
        final Component original;
        final String plain;
        final ChatChannel channel;
        final int count;
        int revision=-1;boolean mention;
        Entry(Component original,GuiMessageSource source,int count){
            this.original=original;this.plain=ChatRules.plain(original.getString());
            this.channel=ChatRules.channel(plain,source==GuiMessageSource.SYSTEM_CLIENT,source==GuiMessageSource.PLAYER);this.count=count;
        }
    }
    private static final Map<GuiMessage,Entry> entries=new IdentityHashMap<>();
    private static final EnumMap<ChatChannel,Integer> unread=new EnumMap<>(ChatChannel.class);
    private static ChatChannel selected=ChatChannel.ALL;
    private static String partner="",matcherName="";
    private static Pattern matcher;
    private static int revision;
    private static long lastSound;
    private static String keywordDraft="";
    private static List<Tab> tabLayout=List.of();
    private static int layoutWidth=-1,layoutHeight=-1;
    private static Component hint=Component.literal("Chat message");
    record Tab(ChatChannel channel,int x,int y,int width,int height,String label){}

    static void initialize(){
        try{if(Files.exists(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();rebuildMatcher();
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{clearHistory();selected=ChatChannel.ALL;partner="";layoutWidth=-1;});
        ClientSendMessageEvents.COMMAND.register(ChatTools::sentCommand);
    }
    public static boolean tabs(){return settings.tabs;}
    static boolean compact(){return settings.compact;}
    static boolean highlights(){return settings.highlights;}
    static void toggleTabs(){
        settings.tabs=!settings.tabs;selected=ChatChannel.ALL;
        var mc=Minecraft.getInstance();
        if(settings.tabs&&partner.isEmpty()&&mc!=null&&mc.gui.hud.getChat() instanceof ChatHistoryAccess history){
            for(var message:history.dm$chatHistory()){
                String who=ChatRules.partner(ChatRules.plain(message.content().getString()));
                if(!who.isEmpty()){partner=who;break;}
            }
        }
        changed();
    }
    static void toggleCompact(){settings.compact=!settings.compact;changed();}
    static void toggleHighlights(){settings.highlights=!settings.highlights;changed();}
    static boolean copyEnabled(){return settings.rightClickCopy;}
    static void toggleCopy(){settings.rightClickCopy=!settings.rightClickCopy;save();}
    /** Plain text of a chat message for copying, without DM's repeat counter. */
    static String copyText(GuiMessage message){
        var e=entries.get(message);
        return ChatRules.plain((e!=null?e.original:message.content()).getString());
    }
    static void openCopy(){
        FormPage.open("Right-click copy","Copy any chat message to the clipboard.",DmHome.Category.CHAT,ChatTools::copyEnabled,ChatTools::toggleCopy,(p,w,i)->{
            w.toggle("Enabled",null,ChatTools::copyEnabled,ChatTools::toggleCopy);
            w.note("Open chat and right-click a message: the whole message is copied as plain text, even when it wraps over several lines. Left-clicking links works as before.");
        });
    }
    private static void save(){
        settings.sanitize();try{
            Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-chat.json.tmp");
            Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){DmChat.send("Could not save chat settings.");}
    }
    private static void changed(){save();rebuildMatcher();layoutWidth=-1;refresh();}
    private static void refresh(){var mc=Minecraft.getInstance();if(mc!=null&&mc.gui!=null)mc.gui.hud.getChat().rescaleChat();}
    private static void rebuildMatcher(){matcherName=username();matcher=ChatRules.matcher(settings.yourName?matcherName:"",settings.keywords,settings.matchCase,settings.wholeWords);revision++;}
    private static String username(){var mc=Minecraft.getInstance();return mc==null?"":mc.player!=null?mc.player.getGameProfile().name():mc.getUser().getName();}
    private static Entry entry(GuiMessage message){return entries.computeIfAbsent(message,m->new Entry(m.content(),m.source(),1));}
    private static boolean mentioned(Entry e){
        if(e.revision!=revision){e.mention=ChatRules.mentioned(e.plain,e.channel,matcher);e.revision=revision;}
        return e.mention;
    }
    public static GuiMessage receive(GuiMessage message,List<GuiMessage> history,List<GuiMessage.Line> lines){
        if(!settings.tabs&&!settings.compact&&!settings.highlights)return message;
        String name=username();if(!name.equals(matcherName))rebuildMatcher();
        var base=new Entry(message.content(),message.source(),1);
        GuiMessage result=message;
        if(settings.compact&&message.signature()==null&&ChatRules.compactable(base.plain)){
            GuiMessage previous=null;Entry old=null;
            for(var candidate:history){
                var e=entry(candidate);
                int elapsed=message.addedTime()-candidate.addedTime();
                if(elapsed>=0&&elapsed<=settings.compactSeconds*20&&candidate.signature()==null&&candidate.source()==message.source()
                    &&Objects.equals(candidate.tag(),message.tag())&&e.original.equals(base.original)) {previous=candidate;old=e;break;}
                if(settings.consecutiveOnly)break;
            }
            if(previous!=null){
                int count=old.count==Integer.MAX_VALUE?Integer.MAX_VALUE:old.count+1;
                var content=Component.empty().append(base.original.copy()).append(Component.literal(" ("+count+")").withColor(0xAAAAAA));
                result=new GuiMessage(message.addedTime(),content,message.signature(),message.source(),message.tag());
                base=new Entry(base.original,message.source(),count);
                var removed=previous;history.removeIf(m->m==removed);lines.removeIf(l->l.parent()==removed);entries.remove(removed);
            }
        }
        entries.put(result,base);
        String who=ChatRules.partner(base.plain);if(!who.isEmpty()){partner=who;layoutWidth=-1;}
        if(settings.tabs&&selected!=ChatChannel.ALL&&selected!=base.channel&&!localNotice(message,base)){unread.merge(base.channel,1,(a,b)->Math.min(100,a+b));unread.merge(ChatChannel.ALL,1,(a,b)->Math.min(100,a+b));layoutWidth=-1;}
        long now=System.nanoTime();
        if(settings.highlights&&settings.mentionSound&&mentioned(base)&&(lastSound==0||now-lastSound>750_000_000L)){
            var mc=Minecraft.getInstance();if(mc!=null&&mc.level!=null){mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING,1.3f));lastSound=now;}
        }
        return result;
    }
    public static void prune(List<GuiMessage> history){
        if(entries.isEmpty())return;
        var live=Collections.newSetFromMap(new IdentityHashMap<GuiMessage,Boolean>());live.addAll(history);entries.keySet().retainAll(live);
    }
    public static void clearHistory(){entries.clear();unread.clear();lastSound=0;layoutWidth=-1;}
    private static boolean localNotice(GuiMessage message,Entry e){return message.source()==GuiMessageSource.SYSTEM_CLIENT&&e.plain.startsWith("[DM] ");}
    public static boolean visible(GuiMessage message){
        if(!settings.tabs||selected==ChatChannel.ALL)return true;
        var e=entry(message);return e.channel==selected||localNotice(message,e);
    }
    public static int highlight(GuiMessage message,int normal,float fade){
        if(!settings.highlights||!mentioned(entry(message)))return normal;
        double tint=settings.highlightOpacity*Math.clamp(fade,0,1),back=(normal>>>24)/255d*(1-tint),alpha=tint+back;
        if(alpha<=0)return normal;
        int rgb=0;for(int shift=16;shift>=0;shift-=8){
            int channel=(int)Math.round((((settings.highlightColor>>>shift)&255)*tint+((normal>>>shift)&255)*back)/alpha);
            rgb|=channel<<shift;
        }
        return (int)Math.round(alpha*255)<<24|rgb;
    }
    static void select(ChatChannel channel){
        selected=settings.hiddenTabs.contains(channel)?ChatChannel.ALL:channel;
        if(selected==ChatChannel.ALL)unread.clear();else unread.remove(selected);
        layoutWidth=-1;refresh();
    }
    static ChatChannel selected(){return selected;}
    private static boolean routing(){var mc=Minecraft.getInstance();var s=mc==null?null:mc.getCurrentServer();return settings.tabs&&settings.routeMessages&&s!=null&&ChatLogic.hypixel(s.ip);}
    static String routeError(String input){
        if(!routing()||input.isBlank()||input.stripLeading().startsWith("/"))return "";
        String routed=ChatRules.route(input,selected,partner);
        if(routed==null)return "No private recipient yet. Use /msg <player> first, or choose All.";
        return routed.length()>256?"This message is too long for the selected channel. Shorten it or choose All.":"";
    }
    public static boolean rejectRoute(String input){String error=routeError(input);if(error.isEmpty())return false;DmChat.send(error);return true;}
    public static String routeInput(String input){
        if(!routing()||!routeError(input).isEmpty())return input;
        String routed=ChatRules.route(input,selected,partner);return routed==null?input:routed;
    }
    private static void sentCommand(String command){
        if(!settings.tabs)return;
        var mc=Minecraft.getInstance();var server=mc.getCurrentServer();if(server==null||!ChatLogic.hypixel(server.ip))return;
        String[] parts=command.strip().split("\\s+",3);if(parts.length<2)return;
        if(Set.of("msg","message","tell","w").contains(parts[0].toLowerCase(Locale.ROOT))&&parts[1].matches("[A-Za-z0-9_]{1,16}")){partner=parts[1];layoutWidth=-1;}
        if(!settings.followChannel||!parts[0].equalsIgnoreCase("chat"))return;
        switch(parts[1].toLowerCase(Locale.ROOT)){
            case "p","party"->select(ChatChannel.PARTY);
            case "g","guild"->select(ChatChannel.GUILD);
            case "coop","co-op"->select(ChatChannel.COOP);
            case "a","all"->select(ChatChannel.ALL);
        }
    }
    static List<Tab> layout(int width,int height){
        if(width==layoutWidth&&height==layoutHeight)return tabLayout;
        var mc=Minecraft.getInstance();var visible=Arrays.stream(ChatChannel.values()).filter(c->!settings.hiddenTabs.contains(c)).toList();
        boolean shortNames=width<440;int x=3;var list=new ArrayList<Tab>();
        for(var channel:visible){
            int count=unread.getOrDefault(channel,0);String label=shortNames?channel.shortTitle:channel.title;
            if(count>0)label+=" "+(count>=100?"99+":count);
            label=routingLabel(channel,label);
            int w=mc.font.width(label)+12;list.add(new Tab(channel,x,height-35,w,17,label));x+=w+3;
        }
        // At the smallest supported GUI scales all channels still fit; collapse badges first.
        if(x>width-2){list.clear();x=3;for(var c:visible){String label=routingLabel(c,c.shortTitle);int w=mc.font.width(label)+8;list.add(new Tab(c,x,height-35,w,17,label));x+=w+2;}}
        tabLayout=List.copyOf(list);layoutWidth=width;layoutHeight=height;
        String target=routing()?switch(selected){case PARTY->"Party";case GUILD->"Guild";case COOP->"Co-op";case PRIVATE->partner.isEmpty()?"Private (choose a recipient)":"Private to "+partner;default->"current server channel";}:"current server channel";
        hint=Component.literal("Send: "+target);return tabLayout;
    }
    private static String routingLabel(ChatChannel channel,String label){
        if(!routing()||channel!=selected)return label;
        return switch(channel){case PRIVATE->label+" → "+(partner.isEmpty()?"?":partner);case PARTY,GUILD,COOP->label+" →";default->label;};
    }
    public static Component inputHint(){return hint;}
    public static void drawTabs(GuiGraphicsExtractor g,int mouseX,int mouseY){
        if(!settings.tabs)return;
        for(var tab:layout(g.guiWidth(),g.guiHeight())){
            boolean active=tab.channel==selected,hover=inside(tab,mouseX,mouseY);
            DmUi.round(g,tab.x,tab.y,tab.width,tab.height,active?0xEA67294F:hover?0xE5393945:0xDA16191F);
            g.text(Minecraft.getInstance().font,tab.label,tab.x+(tab.width-Minecraft.getInstance().font.width(tab.label))/2,tab.y+4,active?0xFFFFFFFF:0xFFC8CCD5,false);
            if(active)g.fill(tab.x+4,tab.y+tab.height-2,tab.x+tab.width-4,tab.y+tab.height-1,DmUi.PINK);
        }
    }
    private static boolean inside(Tab t,double x,double y){return x>=t.x&&x<t.x+t.width&&y>=t.y&&y<t.y+t.height;}
    public static boolean clickTab(double x,double y){
        if(!settings.tabs)return false;var w=Minecraft.getInstance().getWindow();
        for(var tab:layout(w.getGuiScaledWidth(),w.getGuiScaledHeight()))if(inside(tab,x,y)){select(tab.channel);return true;}
        return false;
    }
    static void openTabs(){
        FormPage.open("Chat groups","View separate channels without losing the others.",DmHome.Category.CHAT,ChatTools::tabs,ChatTools::toggleTabs,(p,w,i)->{
            w.header("Channel tabs");
            for(var c:ChatChannel.values())if(c!=ChatChannel.ALL)w.toggle(c.title,null,()->!settings.hiddenTabs.contains(c),()->{if(!settings.hiddenTabs.add(c))settings.hiddenTabs.remove(c);if(selected==c)selected=ChatChannel.ALL;changed();});
            w.header("Sending");
            w.toggle("Send to selected group","Explicitly route plain text; slash commands keep their destination. Hypixel only.",()->settings.routeMessages,()->{settings.routeMessages=!settings.routeMessages;changed();});
            w.toggle("Follow /chat commands","/chat p, g, coop and a also select the matching tab.",()->settings.followChannel,()->{settings.followChannel=!settings.followChannel;changed();});
            i.note("All always remains available. Switching tabs never sends anything. Slash commands hide the tabs while suggestions are open.");
            i.note("Private uses the last player you messaged or received a message from, for this connection only.");
            compatibilityNote(i);
        });
    }
    static void openCompact(){
        FormPage.open("Chat compacting","Combine identical messages; preserve links, hovers and formatting.",DmHome.Category.CHAT,ChatTools::compact,ChatTools::toggleCompact,(p,w,i)->{
            w.toggle("Consecutive only","Combine only messages repeated immediately after each other.",()->settings.consecutiveOnly,()->{settings.consecutiveOnly=!settings.consecutiveOnly;changed();});
            w.slider("Repeat window",5,600,5,()->settings.compactSeconds,v->{settings.compactSeconds=(int)v;changed();},v->(int)v+" s");
            i.note("Adds a grey (2), (3), … counter and moves the updated message to the bottom. Searches only the retained chat history.");
            i.note("Already-counted messages, decorative separators and signed player messages are left alone. NoPo settings are never changed.");compatibilityNote(i);
        });
    }
    static void openHighlights(){
        FormPage.open("Chat highlights","A coloured backing for mentions of your name or chosen words.",DmHome.Category.CHAT,ChatTools::highlights,ChatTools::toggleHighlights,(p,w,i)->{
            w.toggle("Your name","Match your username in the message body, not the sender header.",()->settings.yourName,()->{settings.yourName=!settings.yourName;changed();});
            w.toggle("Whole words",null,()->settings.wholeWords,()->{settings.wholeWords=!settings.wholeWords;changed();});
            w.toggle("Match case","Keywords only; your name always matches in any case.",()->settings.matchCase,()->{settings.matchCase=!settings.matchCase;changed();});
            w.toggle("Mention sound","An optional local ping, limited to one per 0.75 seconds.",()->settings.mentionSound,()->{settings.mentionSound=!settings.mentionSound;changed();});
            w.link("Highlight colour",null,()->DmUi.hex(settings.highlightColor),()->ColorPage.open(p,"Chat highlight colour",settings.highlightColor,"Mention",rgb->{settings.highlightColor=rgb;changed();}));
            w.slider("Highlight opacity",.05,.8,.01,()->settings.highlightOpacity,v->{settings.highlightOpacity=v;changed();},v->Math.round(v*100)+"%");
            w.header("Keywords ("+settings.keywords.size()+"/32)");
            w.field("Word or phrase",()->keywordDraft,80,s->!s.contains("\n")&&!s.contains("\r"),s->keywordDraft=s);
            w.button("Add keyword",DmUi.Kind.PRIMARY,()->{String word=keywordDraft.trim();if(!word.isEmpty()&&settings.keywords.size()<32&&!settings.keywords.contains(word)){settings.keywords.add(word);keywordDraft="";changed();p.refresh();}});
            for(String word:List.copyOf(settings.keywords))w.link(word,"Click to remove",null,()->{settings.keywords.remove(word);changed();p.refresh();});
            i.note("Literal words and phrases; no regular expressions. Outgoing private messages do not ping you. Links and hover cards keep working.");
        });
    }
    private static void compatibilityNote(DmStudio.Form f){
        if(FabricLoader.getInstance().isModLoaded("blackaddons"))f.note("BlackAddons is installed. Use one mod's tabs and one compactor at a time to avoid competing chat filters.");
    }
}
