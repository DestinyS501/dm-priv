package dev.dm.spotify;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

final class SpotifyKeys {
    private boolean held;

    SpotifyKeys() {}

    static void initialize() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("spotify_dm", "spotify"));
        var key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.spotify_dm.next_song",
            InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        var presses = new SpotifyKeys();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean clicked = key.consumeClick();
            while (key.consumeClick()) {
                // Discard additional repeats queued between client ticks.
            }
            if (presses.trigger(clicked, key.isDown(), client.player != null && client.gui.screen() == null)) {
                SpotifyMod.menuNextSong();
            }
        });
    }

    boolean trigger(boolean clicked, boolean down, boolean inGame) {
        boolean freshPress = clicked && !held;
        held = down;
        return freshPress && inGame;
    }

}
