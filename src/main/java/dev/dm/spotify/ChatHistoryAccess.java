package dev.dm.spotify;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import java.util.List;

/** Snapshot for adopting an already visible private conversation when tabs are enabled. */
public interface ChatHistoryAccess {
    List<GuiMessage> dm$chatHistory();
    /** The wrapped lines vanilla lays out (read only). */
    List<GuiMessage.Line> dm$chatLines();
}
