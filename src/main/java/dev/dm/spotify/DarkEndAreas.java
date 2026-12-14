package dev.dm.spotify;
import java.util.Set;
final class DarkEndAreas {
    private static final Set<String> AREAS=Set.of("The End","Dragon's Nest","Void Sepulture","Zealot Bruiser Hideout");
    static boolean matches(String line){String s=SlayerData.clean(line).replace('’','\'');int index=s.indexOf('⏣');if(index<0)index=s.indexOf('⏢');return index>=0&&AREAS.contains(s.substring(index+1).trim());}
}
