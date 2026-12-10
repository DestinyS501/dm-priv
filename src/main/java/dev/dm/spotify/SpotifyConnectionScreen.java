package dev.dm.spotify;

/** Spotify account connection page (Client ID entry) inside the DM studio. */
final class SpotifyConnectionScreen {
    private SpotifyConnectionScreen(){}
    static boolean validClientId(String value){return value!=null&&value.matches("[a-fA-F0-9]{32}");}
    static FormPage page(){
        String[] id={SpotifyMod.savedClientId()};
        return new FormPage("Connect Spotify","Use your own Spotify developer app; DM only reads the current song.",DmHome.Category.SPOTIFY,(p,w,i)->{
            w.header("Developer app");
            w.field("Client ID",()->id[0],32,SpotifyConnectionScreen::validClientId,s->id[0]=s.strip());
            w.custom(14,(g,x,y,width,mx,my)->DmUi.text(g,DmUi.fit("Redirect URI: "+SpotifyService.REDIRECT,width),x,y+3,DmUi.MUTED));
            w.button("Get sign-in link",DmUi.Kind.PRIMARY,()->{
                if(!validClientId(id[0])){DmChat.send("Enter the 32-character Client ID from your Spotify app.");return;}
                SpotifyMod.menuLink(id[0]);net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);
            });
            i.header("Steps");
            i.note("1. Create an app at developer.spotify.com. 2. Add the redirect URI shown here. 3. Paste its Client ID and get the sign-in link. The link opens in chat.");
            i.gap(4);
            i.note("Only the user-read-currently-playing permission is requested. Your saved connection is kept until you unlink it.");
        });
    }
}
