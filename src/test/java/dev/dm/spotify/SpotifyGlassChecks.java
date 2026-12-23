package dev.dm.spotify;

import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.util.List;

/** Migration, edit retention, responsive bounds and palette safety without a game/window/network. */
final class SpotifyGlassChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError("Glass music: "+message);}
    static int run(){
        checks=0;
        var old=SpotifyLook.parse("{\"preset\":\"DETAILED\",\"x\":0.8,\"y\":0.03,\"scale\":1.25,\"centerX\":true,\"showLyrics\":true,\"lyricOffsetMs\":150}","{\"mode\":\"Flow\",\"colors\":\"#112233 #445566\"}");
        check(old.preset()==SpotifyLook.Preset.DETAILED&&old.glass().equals(SpotifyGlassStyle.DEFAULT),"existing detailed HUD gains dormant glass defaults");
        var custom=SpotifyGlassStyle.DEFAULT.width(390).corners(23).blur(4).albumColors(false).tint(.81).gradient("#102030 #573159").border(.4).shadow(false).cleanFont(false).textSize(17).artist(false).timestamps(false).statusDot(false).textColors("#FAF0E6 #D2B48C").progressColor("#00FFDD");
        var look=old.preset(SpotifyLook.Preset.GLASS).glass(custom);
        check(look.x().equals(old.x())&&look.y().equals(old.y())&&look.scale()==old.scale()&&look.centerX()==old.centerX(),"style change preserves placement/scale/centre lock");
        check(look.lyrics()&&look.lyricOffsetMs()==150&&look.mode()==old.mode()&&look.colors().equals(old.colors()),"lyrics and tag palette remain unchanged");
        check(SpotifyLook.parse(SpotifyLook.layoutJson(look),SpotifyLook.styleJson(look)).equals(look),"full glass appearance round trips losslessly");
        for(var changed:List.of(look.preset(SpotifyLook.Preset.CLASSIC),look.cursive(true),look.background(false),look.opacity(.3),look.scale(2),look.position(.2,.4),look.centered(false,true),look.art(false),look.progress(false),look.style(SpotifyLook.Mode.Rainbow,"#00FFFF"),look.lyrics(false),look.lyricAnimation(false),look.lyricOffset(-200),look.karaoke(false),look.estimateWords(false)))check(changed.glass().equals(custom),"unrelated editor action keeps every glass setting");
        var partial=SpotifyLook.parse("{\"preset\":\"GLASS\",\"x\":0.5,\"y\":0.2,\"showLyrics\":true,\"glass\":{\"width\":350}}",null);
        check(partial.glass().width()==350&&partial.glass().blur()==8&&partial.glass().artist(),"partial glass objects retain defaults for missing fields");
        check(partial.lyrics()&&partial.x()==.5,"partial material does not reset unrelated preferences");
        for(String bad:new String[]{"null","[]","\"bad\"","42"}){
            var l=SpotifyLook.parse("{\"preset\":\"GLASS\",\"scale\":1.5,\"showArt\":false,\"glass\":"+bad+"}",null);
            check(l.preset()==SpotifyLook.Preset.GLASS&&l.scale()==1.5&&!l.art()&&l.glass().equals(SpotifyGlassStyle.DEFAULT),"malformed material value does not reset the saved layout");
        }
        var normalized=SpotifyGlassStyle.parse(JsonParser.parseString("{\"width\":100000,\"corners\":-2,\"blur\":900,\"border\":-1,\"textSize\":0,\"gradient\":\"broken\",\"progressColor\":\"#11 #22\"}").getAsJsonObject());
        check(normalized.width()==480&&normalized.corners()==0&&normalized.blur()==18&&normalized.border()==0&&normalized.textSize()==10,"unsafe dimensions/blur values are clamped");
        check(normalized.gradient().equals(SpotifyGlassStyle.DEFAULT.gradient())&&normalized.progressColor().equals("#FFFFFF"),"invalid colours have readable defaults");
        check(SpotifyGlassStyle.DEFAULT.width(Double.NaN).width()==300&&SpotifyGlassStyle.DEFAULT.blur(Double.POSITIVE_INFINITY).blur()==8,"nonfinite style numbers never reach the renderer");
        for(int width:new int[]{200,300,480})for(int font:new int[]{10,14,20})for(boolean art:new boolean[]{false,true})for(boolean lyric:new boolean[]{false,true})for(double scale:new double[]{.5,1,3})for(int[] screen:new int[][]{{320,180},{854,480},{1920,1080}}){
            var l=look.glass(SpotifyGlassStyle.DEFAULT.width(width).textSize(font)).art(art).lyrics(lyric).scale(scale);var p=SpotifyGlassLayout.plan(l);double k=SpotifyGlassLayout.fitScale(l,screen[0],screen[1]);
            check(p.width()==width&&p.textWidth()>0,"card width stays fixed with a usable text column");
            check(Double.isFinite(k)&&k>0&&Math.ceil(p.width()*k)<=screen[0]-11&&Math.ceil(p.height()*k)<=screen[1]-11,"whole card fits the viewport at every supported size");
            check(p.barY()>p.artistY()&&p.timeY()+10<=p.baseHeight(),"progress/timestamps stay below text and inside card");
            check(!lyric||p.lyricY()+Math.max(10,font*.85)+4<=p.height(),"lyrics are not clipped at the bottom");
        }
        check(SpotifyGlassLayout.progress(5,0)==0&&SpotifyGlassLayout.progress(-5,10)==0&&SpotifyGlassLayout.progress(50,10)==1&&SpotifyGlassLayout.progress(5,10)==.5,"progress always stays inside its track");
        var image=new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB);
        check(java.util.Arrays.equals(SpotifyArtworkPalette.sample(image),SpotifyArtworkPalette.FALLBACK),"transparent cover gets the fallback palette");
        for(int y=0;y<48;y++)for(int x=0;x<48;x++)image.setRGB(x,y,x<24?0xFFFF0000:0xFF0000FF);
        int[] colors=SpotifyArtworkPalette.sample(image);
        check(colors.length==2&&colors[0]!=colors[1],"distinct cover hues produce two gradient colours");
        for(int c:colors)check((c&0xFF000000)==0,"cover colours never carry unexpected alpha");
        for(int y=0;y<48;y++)for(int x=0;x<48;x++)image.setRGB(x,y,0xFF000000);
        check(SpotifyArtworkPalette.sample(image)[0]==0&&SpotifyArtworkPalette.darkTint(0,.9)!=0,"black covers stay neutral with a visible dark card");
        for(int y=0;y<48;y++)for(int x=0;x<48;x++)image.setRGB(x,y,0xFF20C040);
        int[] green=SpotifyArtworkPalette.sample(image);
        for(int c:green)check((c>>8&255)>(c>>16&255)&&(c>>8&255)>(c&255),"single green cover keeps both gradient ends green");
        for(int y=0;y<48;y++)for(int x=0;x<48;x++)image.setRGB(x,y,x<40?0xFFFFFFFF:0xFFCC2030);
        int[] red=SpotifyArtworkPalette.sample(image);
        for(int c:red)check((c>>16&255)>(c>>8&255)*2,"white cover keeps its real red accent rather than washing it out");
        for(int y=0;y<48;y++)for(int x=0;x<48;x++)image.setRGB(x,y,0xFF909090);
        for(int c:SpotifyArtworkPalette.sample(image))check((c>>16&255)==(c>>8&255)&&(c>>8&255)==(c&255),"grey artwork never gains an unrelated blue tint");
        check(SpotifyArtworkPalette.blend(0x000000,0xFFFFFF,0)==0&&SpotifyArtworkPalette.blend(0x000000,0xFFFFFF,1)==0xFFFFFF,"tint interpolation preserves endpoints");
        return checks;
    }
}
