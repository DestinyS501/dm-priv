package dev.dm.spotify;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Right-click a chat message (with chat open) to copy it as plain text. Finds the line under the
 * cursor by replaying vanilla's own chat layout, so it matches scrolling, scale and wrapping exactly.
 */
public final class ChatCopy {
    private ChatCopy(){}

    /** Collects nothing for clicks; only remembers which chat line lies under the cursor. */
    private static final class LineFinder extends ActiveTextCollector.ClickableStyleFinder {
        private final Font font;private final double mx,my;
        FormattedCharSequence hit;
        LineFinder(Font font,double mx,double my){super(font,(int)mx,(int)my);this.font=font;this.mx=mx;this.my=my;}
        @Override public void accept(TextAlignment alignment,int x,int y,ActiveTextCollector.Parameters params,FormattedCharSequence text){
            var local=new Matrix3x2f(params.pose()).invert().transformPosition(new Vector2f((float)mx,(float)my));
            int left=alignment.calculateLeft(x,font,text),width=font.width(text);
            if(width>0&&local.y>=y-1&&local.y<y+font.lineHeight+1&&local.x>=left-4&&local.x<=left+width+4)hit=text;
        }
    }

    /** Handles a right-click in the chat screen; true when a message was copied. */
    public static boolean rightClick(double mouseX,double mouseY,ChatComponent.DisplayMode mode){
        if(!ChatTools.copyEnabled())return false;
        var mc=Minecraft.getInstance();
        var chat=mc.gui.hud.getChat();
        var finder=new LineFinder(mc.font,mouseX,mouseY);
        chat.captureClickableText(finder,mc.getWindow().getGuiScaledHeight(),mc.gui.hud.getGuiTicks(),mode);
        if(finder.hit==null||!(chat instanceof ChatHistoryAccess access))return false;
        GuiMessage message=null;
        for(var line:access.dm$chatLines())if(line.content()==finder.hit){message=line.parent();break;}
        if(message==null)return false;
        String text=ChatTools.copyText(message);
        if(text.isEmpty())return false;
        mc.keyboardHandler.setClipboard(text);
        String preview=text.length()>48?text.substring(0,47)+"…":text;
        mc.gui.hud.setOverlayMessage(Component.literal("Copied: ").withStyle(ChatFormatting.GREEN).append(Component.literal(preview).withStyle(ChatFormatting.GRAY)),false);
        return true;
    }
}
