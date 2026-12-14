package dev.dm.spotify;

final class DarkEndChecks {
    static int run(){
        int n=0;
        for(String line:new String[]{"⏣ The End","§5⏣ Dragon's Nest","⏣ Void Sepulture","⏢ Zealot Bruiser Hideout","⏣ Dragon’s Nest"}){n++;if(!DarkEndAreas.matches(line))throw new AssertionError("End area not recognized: "+line);}
        for(String line:new String[]{"⏣ Hub","⏣ Spider's Den","⏣ Dwarven Base Camp","Kill mobs in The End","Party > A: The End","⏣ The End Shop"}){n++;if(DarkEndAreas.matches(line))throw new AssertionError("Non-End context recognized: "+line);}
        return n;
    }
}
