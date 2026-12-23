package dev.dm.spotify;

import com.google.gson.*;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

final class ChatLogic {
    private static final Pattern LABEL_FORMAT=Pattern.compile("§.");
    private static final Pattern LABEL_SPACE=Pattern.compile("\\s+");
    private static final Pattern USERNAME=Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern PARTY_TRIGGER=Pattern.compile(
        "^Party\\h*>\\h*(?:\\[[^\\]\\r\\n]+\\]\\h+)*([A-Za-z0-9_]{1,16})(?:\\h+[^\\p{L}\\p{N}_\\s:>]+)*\\h*:\\h*!cl\\h*$",Pattern.CASE_INSENSITIVE);
    static String toolLabel(String value,int length){
        return limit(clean(LABEL_SPACE.matcher(LABEL_FORMAT.matcher(value==null?"":value).replaceAll("")).replaceAll(" ")),length);
    }
    static boolean hypixel(String address) {
        String host = address.toLowerCase(Locale.ROOT).split(":", 2)[0];
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }

    /** Any party member can request songs; anchored to genuine server party-chat formatting. */
    static boolean partyTrigger(String message){
        return message!=null&&PARTY_TRIGGER.matcher(LABEL_FORMAT.matcher(message).replaceAll("")).matches();
    }

    static boolean ownPartyTrigger(String message, String username) {
        if(message==null||username==null)return false;
        var match=PARTY_TRIGGER.matcher(LABEL_FORMAT.matcher(message).replaceAll(""));
        return match.matches()&&match.group(1).equalsIgnoreCase(username);
    }

    static String partyIdentity(String serverProfile,String playerProfile,String session){
        for(String name:new String[]{serverProfile,playerProfile,session})
            if(name!=null&&USERNAME.matcher(name).matches())return name;
        return "";
    }

    static String clean(String value) {
        StringBuilder out = new StringBuilder();
        value.codePoints().filter(c -> c != 167 && c != 127 && !Character.isISOControl(c)
            && Character.getType(c) != Character.FORMAT).forEach(out::appendCodePoint);
        return out.toString().strip();
    }

    static String limit(String value, int length) {
        if (value.length() <= length) return value;
        int end = length - 3;
        if (Character.isHighSurrogate(value.charAt(end - 1))) end--;
        return value.substring(0, end) + "...";
    }

    static String songTitle(JsonObject data) {
        if(!data.has("is_playing")||!data.get("is_playing").getAsBoolean())return "";
        if(data.has("currently_playing_type")&&!data.get("currently_playing_type").getAsString().equals("track"))return "";
        if(!data.has("item")||!data.get("item").isJsonObject())return "";
        var item=data.getAsJsonObject("item");
        if(!item.has("name")||item.get("name").isJsonNull())return "";
        return clean(item.get("name").getAsString());
    }

    static String song(JsonObject data) {
        if (!data.has("is_playing") || !data.get("is_playing").getAsBoolean())
            return "Nothing is playing on Spotify.";
        if (!data.has("item") || data.get("item").isJsonNull())
            return "No song information is available.";
        if (data.has("currently_playing_type") && !data.get("currently_playing_type").getAsString().equals("track"))
            return "Spotify is playing something other than a song.";
        JsonObject item = data.getAsJsonObject("item");
        String artists = item.has("artists") ? StreamSupport.stream(item.getAsJsonArray("artists").spliterator(), false)
            .map(a -> a.getAsJsonObject().get("name").getAsString()).collect(Collectors.joining(", ")) : "Unknown artist";
        return "Currently Listening to: " + clean(item.get("name").getAsString()) + " — " + clean(artists);
    }

    /** Artwork is only fetched from Spotify's own image CDN. */
    static boolean artworkUrl(String url){return url!=null&&url.startsWith("https://i.scdn.co/image/")&&url.length()<200&&url.substring(24).matches("[A-Za-z0-9]+");}

    /** HUD metadata from a currently-playing response; anything missing becomes empty/zero. */
    static SpotifyService.Track track(JsonObject data,long now,long lifetime) {
        String title=songTitle(data);
        if(title.isBlank())return SpotifyService.Track.NONE;
        try{
            var item=data.getAsJsonObject("item");
            String artist="";
            if(item.has("artists")&&item.get("artists").isJsonArray())
                artist=clean(StreamSupport.stream(item.getAsJsonArray("artists").spliterator(),false)
                    .filter(a->a.isJsonObject()&&a.getAsJsonObject().has("name")&&!a.getAsJsonObject().get("name").isJsonNull())
                    .map(a->a.getAsJsonObject().get("name").getAsString()).collect(Collectors.joining(", ")));
            String art="";
            if(item.has("album")&&item.get("album").isJsonObject()&&item.getAsJsonObject("album").has("images")&&item.getAsJsonObject("album").get("images").isJsonArray()){
                int best=Integer.MAX_VALUE;
                for(var e:item.getAsJsonObject("album").getAsJsonArray("images")){
                    if(!e.isJsonObject()||!e.getAsJsonObject().has("url"))continue;
                    var img=e.getAsJsonObject();String url=img.get("url").getAsString();
                    int w=img.has("width")&&!img.get("width").isJsonNull()?img.get("width").getAsInt():640;
                    // Smallest image that is still at least 64 px, else the smallest one.
                    int score=w>=256?w-256:10_000+256-w;
                    if(artworkUrl(url)&&score<best){best=score;art=url;}
                }
            }
            long duration=item.has("duration_ms")&&!item.get("duration_ms").isJsonNull()?Math.max(0,item.get("duration_ms").getAsLong()):0;
            long progress=data.has("progress_ms")&&!data.get("progress_ms").isJsonNull()?Math.max(0,data.get("progress_ms").getAsLong()):0;
            String id=item.has("id")&&!item.get("id").isJsonNull()?clean(item.get("id").getAsString()):"";
            String album=item.has("album")&&item.get("album").isJsonObject()&&item.getAsJsonObject("album").has("name")&&!item.getAsJsonObject("album").get("name").isJsonNull()?clean(item.getAsJsonObject("album").get("name").getAsString()):"";
            String primary=artist;
            if(item.has("artists")&&item.get("artists").isJsonArray()&&!item.getAsJsonArray("artists").isEmpty()){var first=item.getAsJsonArray("artists").get(0);if(first.isJsonObject()&&first.getAsJsonObject().has("name")&&!first.getAsJsonObject().get("name").isJsonNull())primary=clean(first.getAsJsonObject().get("name").getAsString());}
            return new SpotifyService.Track(title,artist,art,progress,duration,true,now,now+lifetime,id,album,primary);
        }catch(RuntimeException e){
            return new SpotifyService.Track(title,"","",0,0,true,now,now+lifetime);
        }
    }
}
