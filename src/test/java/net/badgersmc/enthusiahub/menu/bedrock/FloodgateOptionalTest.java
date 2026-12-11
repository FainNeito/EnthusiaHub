package net.badgersmc.enthusiahub.menu.bedrock;

import net.badgersmc.enthusiahub.EnthusiaHubPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FloodgateOptionalTest {
    @Test void javaFallbackSurvivesMissingCompileOnlyApis() {
        var hub = mock(EnthusiaHubPlugin.class);
        when(hub.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(hub.getConfig()).thenReturn(new YamlConfiguration());
        var player = mock(Player.class);
        var detector = assertDoesNotThrow(() -> new FloodgatePlatformDetection(hub));
        assertFalse(detector.isFloodgateAvailable());
        assertFalse(detector.isBedrockServicesAvailable());
        assertFalse(detector.shouldUseBedrockMenus(player));
        assertTrue(detector.shouldFallbackToJavaMenus());
        verifyNoInteractions(player);
    }
}
