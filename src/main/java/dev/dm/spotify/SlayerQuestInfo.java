package dev.dm.spotify;

import java.util.List;

record SlayerQuestInfo(boolean skyblock,boolean quest,SlayerData.Kind kind,int tier,List<String> lines) {
    static SlayerQuestInfo read(boolean skyblock,List<String> raw){
        var lines=raw.stream().map(SlayerData::clean).toList();
        SlayerData.Kind kind=null;int tier=0;
        boolean quest=skyblock&&lines.contains("Slayer Quest");
        if(quest)for(String line:lines)for(var candidate:SlayerData.Kind.values()){
            String boss=candidate.boss;
            if(candidate==SlayerData.Kind.ZOMBIE&&line.startsWith("Atoned Horror"))boss="Atoned Horror";
            if(candidate==SlayerData.Kind.WOLF&&line.startsWith("Packmaster Soul"))boss="Packmaster Soul";
            if(line.equals(boss)||line.startsWith(boss+" ")){
                kind=candidate;String suffix=line.substring(boss.length()).trim();
                tier=switch(suffix){case "I","1"->1;case "II","2"->2;case "III","3"->3;case "IV","4"->4;case "V","5"->5;default->0;};
            }
        }
        return new SlayerQuestInfo(skyblock,quest,kind,tier,lines);
    }
}
