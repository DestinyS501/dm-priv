package dev.dm.spotify;

import net.minecraft.client.gui.Font;
/** Read-only access to the current game font provider; no renderer or font is replaced globally. */
public interface FontProviderAccess { Font.Provider dm$titleProvider(); }
