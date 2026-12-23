package dev.dm.spotify;

import com.google.gson.JsonParser;

/** Spotify HUD presets, saved-file migration and track metadata (no network, no Minecraft). */
final class SpotifyChecks {
    private static int checks;
    private static void check(boolean value,String what){checks++;if(!value)throw new AssertionError("Spotify check "+checks+": "+what);}
    static int run(){
        checks=0;
        var shortcut = new SpotifyKeys();
        check(shortcut.trigger(true,true,true),"next-song key triggers on press");
        check(!shortcut.trigger(true,true,true),"held key repeat does not skip");
        check(!shortcut.trigger(false,false,true),"key release does not skip");
        check(!shortcut.trigger(true,true,false),"key while a screen is open does not skip");
        check(!shortcut.trigger(true,true,true),"holding past screen close does not skip");
        shortcut.trigger(false,false,true);
        check(shortcut.trigger(true,false,true),"short tap between ticks can skip");
        check(SpotifyService.skipProblem(204)==null&&SpotifyService.skipProblem(429)==null,"skip success and rate limit use shared handling");
        check(SpotifyService.skipProblem(403).contains("Reconnect"),"skip permission feedback");
        check(SpotifyService.skipProblem(404).contains("playback device"),"skip missing-device feedback");
        // Exact live 0.21.3 files: a centred Classic HUD at 200%, Minecraft font, Rainbow tag.
        String layout="{\"x\":0.3388888888888889,\"y\":0.07358506944444444,\"scale\":2.0,\"centerX\":true,\"centerY\":false,\"cursive\":false,\"background\":true,\"backgroundOpacity\":0.35930731745049505}";
        String style="{\"mode\":\"Rainbow\",\"colors\":\"#5d8aa8 #367588 #2f4f4f #264348 #004242\"}";
        var look=SpotifyLook.parse(layout,style);
        check(look.preset()==SpotifyLook.Preset.CLASSIC,"existing users stay on Classic");
        check(look.x()==0.3388888888888889&&look.y()==0.07358506944444444&&look.scale()==2.0&&look.centerX()&&!look.centerY(),"position, size and centring kept");
        check(!look.cursive()&&look.background()&&look.opacity()==0.35930731745049505,"font and background kept");
        check(look.mode()==SpotifyLook.Mode.Rainbow&&look.colors().equals("#5d8aa8 #367588 #2f4f4f #264348 #004242"),"tag gradient kept");
        check(look.art()&&look.progress(),"card options default on but only affect Compact/Detailed");
        // Re-saving keeps every original field and only adds the new optional ones.
        var json=JsonParser.parseString(SpotifyLook.layoutJson(look)).getAsJsonObject();
        check(json.get("x").getAsDouble()==0.3388888888888889&&json.get("scale").getAsDouble()==2.0&&json.get("centerX").getAsBoolean()&&!json.get("cursive").getAsBoolean(),"original fields written back");
        check(json.get("preset").getAsString().equals("CLASSIC")&&json.has("showArt")&&json.has("showProgress"),"new fields are additive");
        check(SpotifyLook.parse(SpotifyLook.layoutJson(look),SpotifyLook.styleJson(look)).equals(look),"round trip is lossless");
        // Presets round trip; an unknown preset name falls back to Classic.
        for(var p:SpotifyLook.Preset.values()){var l=look.preset(p).art(false);check(SpotifyLook.parse(SpotifyLook.layoutJson(l),style).equals(l),"preset "+p+" round trip");}
        check(SpotifyLook.parse("{\"preset\":\"HOLOGRAM\"}",null).preset()==SpotifyLook.Preset.CLASSIC,"unknown preset is Classic");
        // Missing or broken files give the original defaults.
        check(SpotifyLook.parse(null,null).equals(SpotifyLook.Look.DEFAULT),"no files: defaults");
        check(SpotifyLook.parse("{broken",null).equals(SpotifyLook.Look.DEFAULT),"invalid layout: defaults");
        check(SpotifyLook.Look.DEFAULT.preset()==SpotifyLook.Preset.CLASSIC&&SpotifyLook.Look.DEFAULT.cursive()&&SpotifyLook.Look.DEFAULT.opacity()==.75,"defaults match the original HUD");
        check(SpotifyLook.parse(null,"{\"mode\":\"Flow\",\"colors\":\"#ffffff\"}").mode()==SpotifyLook.Mode.Palette,"invalid Flow style is ignored as before");
        // A draft differs from the saved look until it is reverted.
        check(!look.scale(1.5).equals(look)&&look.scale(1.5).scale(2.0).equals(look),"dirty detection by value");
        check(look.scale(9).scale()==3&&look.opacity(-1).opacity()==0,"clamping");

        // Track metadata from a currently-playing response.
        String body="{\"is_playing\":true,\"progress_ms\":61000,\"currently_playing_type\":\"track\",\"item\":{\"id\":\"test-track\",\"name\":\"Blinding Lights\",\"duration_ms\":200040,"
            +"\"artists\":[{\"name\":\"The Weeknd\"},{\"name\":\"Guest\"}],\"album\":{\"name\":\"Test album\",\"images\":["
            +"{\"url\":\"https://i.scdn.co/image/ab67616d0000b273aaaa\",\"width\":640},{\"url\":\"https://i.scdn.co/image/ab67616d00001e02bbbb\",\"width\":300},{\"url\":\"https://i.scdn.co/image/ab67616d00004851cccc\",\"width\":64}]}}}";
        long now=1_000_000_000_000L;
        var t=ChatLogic.track(JsonParser.parseString(body).getAsJsonObject(),now,20_000_000_000L);
        check(t.title().equals("Blinding Lights")&&t.artist().equals("The Weeknd, Guest"),"song and artist lines");
        check(t.id().equals("test-track")&&t.album().equals("Test album")&&t.lyricArtist().equals("The Weeknd"),"lyric metadata preserves primary artist separately");
        check(t.artUrl().equals("https://i.scdn.co/image/ab67616d00001e02bbbb"),"crisp card artwork (smallest at least 256 px)");
        check(t.durationMs()==200040&&t.progressMs()==61000&&t.playing(),"progress and length");
        check(t.positionMs(now)==61000&&t.positionMs(now+2_500_000_000L)==63500,"progress advances while playing");
        check(t.positionMs(now+900_000_000_000L)==200040,"progress never passes the end");
        check(t.fresh(now+19_000_000_000L)&&!t.fresh(now+21_000_000_000L),"metadata expires like the HUD title");
        String paused=body.replace("\"is_playing\":true","\"is_playing\":false");
        check(ChatLogic.track(JsonParser.parseString(paused).getAsJsonObject(),now,1).title().isEmpty(),"paused: nothing shown, as before");
        String podcast=body.replace("\"currently_playing_type\":\"track\"","\"currently_playing_type\":\"episode\"");
        check(ChatLogic.track(JsonParser.parseString(podcast).getAsJsonObject(),now,1).title().isEmpty(),"non-song: nothing shown, as before");
        String bare="{\"is_playing\":true,\"item\":{\"name\":\"Untitled\"}}";
        var b=ChatLogic.track(JsonParser.parseString(bare).getAsJsonObject(),now,1);
        check(b.title().equals("Untitled")&&b.artist().isEmpty()&&b.artUrl().isEmpty()&&b.durationMs()==0,"missing metadata falls back to blanks (tile, no bar)");
        String foreign=body.replace("https://i.scdn.co/image/ab67616d00004851cccc","https://example.com/a.png").replace("https://i.scdn.co/image/ab67616d00001e02bbbb","http://i.scdn.co/image/x").replace("https://i.scdn.co/image/ab67616d0000b273aaaa","https://i.scdn.co/image/../x");
        check(ChatLogic.track(JsonParser.parseString(foreign).getAsJsonObject(),now,1).artUrl().isEmpty(),"artwork only from Spotify's image CDN over HTTPS");
        check(ChatLogic.artworkUrl("https://i.scdn.co/image/ab67616d00004851cccc")&&!ChatLogic.artworkUrl("https://i.scdn.co/image/a?b")&&!ChatLogic.artworkUrl(null),"artwork URL guard");
        check(SpotifyService.Track.NONE.positionMs(now)==0&&!SpotifyService.Track.NONE.fresh(now),"empty track");
        return checks;
    }
}
