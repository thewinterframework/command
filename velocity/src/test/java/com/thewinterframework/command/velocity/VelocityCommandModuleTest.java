package com.thewinterframework.command.velocity;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.inject.Guice;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;
import com.thewinterframework.velocity.VelocityWinterPlugin;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.event.EventManager;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.PluginManager;
import com.velocitypowered.api.proxy.ProxyServer;
import java.util.Optional;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.junit.jupiter.api.Test;

class VelocityCommandModuleTest {
    @Test
    void resolvesWinter3PlatformBindingsAndSharesTheCommandManager() {
        final var server = mock(ProxyServer.class);
        final var eventManager = mock(EventManager.class);
        when(server.getEventManager()).thenReturn(eventManager);
        final var plugin = mock(PluginContainer.class);
        final var winterPlugin = mock(VelocityWinterPlugin.class);
        final var pluginManager = mock(PluginManager.class);
        when(server.getPluginManager()).thenReturn(pluginManager);
        when(pluginManager.fromInstance(winterPlugin)).thenReturn(Optional.of(plugin));
        final var parent = Guice.createInjector(binder -> {
            binder.bind(ProxyServer.class).toInstance(server);
            binder.bind(VelocityWinterPlugin.class).toInstance(winterPlugin);
        });
        final var module = new VelocityCommandModule();
        final var injector = parent.createChildInjector(module);
        injector.injectMembers(module);
        final var manager = injector.getInstance(Key.get(new TypeLiteral<VelocityCommandManager<CommandSource>>() {}));
        assertSame(manager, injector.getInstance(Key.get(new TypeLiteral<CommandManager<CommandSource>>() {})));
        assertSame(manager, injector.getInstance(Key.get(new TypeLiteral<VelocityCommandManager<CommandSource>>() {})));
        assertNotNull(injector.getInstance(Key.get(new TypeLiteral<AnnotationParser<CommandSource>>() {})));
        final var sender = mock(CommandSource.class);
        assertSame(sender, manager.senderMapper().map(sender));
        assertSame(sender, manager.senderMapper().reverse(sender));
        when(sender.hasPermission("command.test")).thenReturn(true);
        assertTrue(manager.hasPermission(sender, "command.test"));
        verify(eventManager).register(eq(plugin), eq(ServerPreConnectEvent.class), any());
    }
}
