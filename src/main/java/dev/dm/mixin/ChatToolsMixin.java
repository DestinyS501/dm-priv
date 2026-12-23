package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.dm.spotify.ChatTools;
import dev.dm.spotify.ChatHistoryAccess;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.*;
import java.util.function.Predicate;

@Mixin(ChatComponent.class)
abstract class ChatToolsMixin implements ChatHistoryAccess {
    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;
    @Unique public List<GuiMessage> dm$chatHistory(){return List.copyOf(allMessages);}
    @Unique public List<GuiMessage.Line> dm$chatLines(){return java.util.Collections.unmodifiableList(trimmedMessages);}

    // Run only after vanilla/other mods accept the message. The same prepared object is then
    // logged, wrapped and retained, preserving its signature, source, tag and clickable styles.
    @WrapOperation(method="addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
        at=@At(value="INVOKE",target="Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
    private boolean dm$receive(Predicate<GuiMessage> filter,Object value,Operation<Boolean> original,@Local LocalRef<GuiMessage> message){
        if(!original.call(filter,value))return false;
        message.set(ChatTools.receive((GuiMessage)value,allMessages,trimmedMessages));
        chatScrollbarPos=Math.min(chatScrollbarPos,Math.max(0,trimmedMessages.size()-1));
        return true;
    }
    // Filter only the display queue. Hidden channels remain in vanilla's bounded history.
    @WrapWithCondition(method={"addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V","refreshTrimmedMessages"},
        at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"))
    private boolean dm$visible(ChatComponent self,GuiMessage message){return ChatTools.visible(message);}
    @Inject(method="addMessageToQueue",at=@At("TAIL"))
    private void dm$prune(GuiMessage message,CallbackInfo ci){ChatTools.prune(allMessages);}
    @Inject(method="clearMessages",at=@At("TAIL"))
    private void dm$clear(boolean sent,CallbackInfo ci){ChatTools.clearHistory();}
    @ModifyArg(method="lambda$extractRenderState$1",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"),index=4)
    private static int dm$highlight(int original,@Local(argsOnly=true) GuiMessage.Line line,@Local(argsOnly=true,ordinal=1) float fade){
        return ChatTools.highlight(line.parent(),original,fade);
    }
}
