package dev.dm.spotify;

/** Pure context/ownership guards, shared by native discovery and regression checks. */
final class SvenRules {
    static boolean ownBossLabel(String name,String user){return name.equals(user+"'s SLAYER BOSS");}
    static boolean ownerName(String name,String user){
        int start=name.indexOf(user);if(start<0)return false;int end=start+user.length();
        return (start==0||!usernameChar(name.charAt(start-1)))&&(end==name.length()||!usernameChar(name.charAt(end)));
    }
    private static boolean usernameChar(char c){return c>='A'&&c<='Z'||c>='a'&&c<='z'||c>='0'&&c<='9'||c=='_';}
    static boolean quest(SlayerQuestInfo q){return q.skyblock()&&q.quest()&&q.kind()==SlayerData.Kind.WOLF&&q.tier()==5;}
}
