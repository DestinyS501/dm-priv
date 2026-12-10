package dev.dm.spotify;

enum ChatChannel {
    ALL("All","All"),GLOBAL("Global","Chat"),PARTY("Party","P"),GUILD("Guild","G"),PRIVATE("Private","PM"),COOP("Co-op","Co"),SYSTEM("System","Sys");
    final String title,shortTitle;
    ChatChannel(String title,String shortTitle){this.title=title;this.shortTitle=shortTitle;}
}
