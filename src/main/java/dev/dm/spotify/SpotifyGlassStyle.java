package dev.dm.spotify;

import com.google.gson.JsonObject;

/** Immutable, validated material settings for the optional glass music card. */
record SpotifyGlassStyle(double width,double corners,double blur,boolean albumColors,double tint,String gradient,double border,boolean shadow,boolean cleanFont,double textSize,boolean artist,boolean timestamps,boolean statusDot,String textColors,String progressColor) {
    static final SpotifyGlassStyle DEFAULT=new SpotifyGlassStyle(300,16,8,true,.65,"#637D8B #982647",.28,true,true,14,true,true,true,"#FFFFFF #E6DBDF","#FFFFFF");
    SpotifyGlassStyle {
        width=finite(width,200,480,300);
        corners=finite(corners,0,32,16);
        blur=finite(blur,0,18,8);
        tint=finite(tint,0,1,.65);
        gradient=pair(gradient,"#637D8B #982647",2);
        border=finite(border,0,1,.28);
        textSize=finite(textSize,10,20,14);
        textColors=pair(textColors,"#FFFFFF #E6DBDF",2);
        progressColor=pair(progressColor,"#FFFFFF",1);
    }
    private static double finite(double n,double min,double max,double fallback){return Double.isFinite(n)?Math.clamp(n,min,max):fallback;}
    private static String pair(String s,String fallback,int count){try{return SpotifyLook.colors(s).length==count?s:fallback;}catch(IllegalArgumentException e){return fallback;}}
    SpotifyGlassStyle width(double value){return new SpotifyGlassStyle(value,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle corners(double value){return new SpotifyGlassStyle(width,value,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle blur(double value){return new SpotifyGlassStyle(width,corners,value,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle albumColors(boolean value){return new SpotifyGlassStyle(width,corners,blur,value,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle tint(double value){return new SpotifyGlassStyle(width,corners,blur,albumColors,value,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle gradient(String value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,value,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle border(double value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,value,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle shadow(boolean value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,value,cleanFont,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle cleanFont(boolean value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,value,textSize,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle textSize(double value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,value,artist,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle artist(boolean value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,value,timestamps,statusDot,textColors,progressColor);}
    SpotifyGlassStyle timestamps(boolean value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,value,statusDot,textColors,progressColor);}
    SpotifyGlassStyle statusDot(boolean value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,value,textColors,progressColor);}
    SpotifyGlassStyle textColors(String value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,value,progressColor);}
    SpotifyGlassStyle progressColor(String value){return new SpotifyGlassStyle(width,corners,blur,albumColors,tint,gradient,border,shadow,cleanFont,textSize,artist,timestamps,statusDot,textColors,value);}
    static SpotifyGlassStyle parse(JsonObject json){
        var style=DEFAULT;if(json==null)return style;
        try{if(json.has("width"))style=style.width(json.get("width").getAsDouble());}catch(RuntimeException ignored){}
        try{if(json.has("corners"))style=style.corners(json.get("corners").getAsDouble());}catch(RuntimeException ignored){}
        try{if(json.has("blur"))style=style.blur(json.get("blur").getAsDouble());}catch(RuntimeException ignored){}
        try{if(json.has("albumColors"))style=style.albumColors(json.get("albumColors").getAsBoolean());}catch(RuntimeException ignored){}
        try{if(json.has("tint"))style=style.tint(json.get("tint").getAsDouble());}catch(RuntimeException ignored){}
        try{if(json.has("gradient"))style=style.gradient(json.get("gradient").getAsString());}catch(RuntimeException ignored){}
        try{if(json.has("border"))style=style.border(json.get("border").getAsDouble());}catch(RuntimeException ignored){}
        try{if(json.has("shadow"))style=style.shadow(json.get("shadow").getAsBoolean());}catch(RuntimeException ignored){}
        try{if(json.has("cleanFont"))style=style.cleanFont(json.get("cleanFont").getAsBoolean());}catch(RuntimeException ignored){}
        try{if(json.has("textSize"))style=style.textSize(json.get("textSize").getAsDouble());}catch(RuntimeException ignored){}
        try{if(json.has("artist"))style=style.artist(json.get("artist").getAsBoolean());}catch(RuntimeException ignored){}
        try{if(json.has("timestamps"))style=style.timestamps(json.get("timestamps").getAsBoolean());}catch(RuntimeException ignored){}
        try{if(json.has("statusDot"))style=style.statusDot(json.get("statusDot").getAsBoolean());}catch(RuntimeException ignored){}
        try{if(json.has("textColors"))style=style.textColors(json.get("textColors").getAsString());}catch(RuntimeException ignored){}
        try{if(json.has("progressColor"))style=style.progressColor(json.get("progressColor").getAsString());}catch(RuntimeException ignored){}
        return style;
    }
}
