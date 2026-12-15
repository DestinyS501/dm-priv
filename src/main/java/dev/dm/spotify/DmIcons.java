package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Original, small static textures; no font-glyph dependency or per-frame icon generation. */
enum DmIcons {
    SWORDS,TARGET,SOUND,BLADE,SPARK,CUBE,PICK,COMPASS,FISH,MUSIC,CHAT,TOOLS,GRID,ARROW,EYE,FONT,CLOCK,LINK;
    private final Identifier texture=Identifier.fromNamespaceAndPath("spotify_dm","textures/gui/library/"+name().toLowerCase(java.util.Locale.ROOT)+".png");
    void draw(GuiGraphicsExtractor g,int x,int y,int size){g.blit(RenderPipelines.GUI_TEXTURED,texture,x,y,0,0,size,size,24,24,24,24);}
}
