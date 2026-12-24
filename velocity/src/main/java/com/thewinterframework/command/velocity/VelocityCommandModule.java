package com.thewinterframework.command.velocity;

import com.google.inject.Injector;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.thewinterframework.command.CommandModule;
import com.thewinterframework.component.annotation.SyncLoading;
import com.thewinterframework.velocity.VelocityWinterPlugin;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ProxyServer;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.velocity.VelocityCommandManager;
import org.jetbrains.annotations.NotNull;

/** Winter command integration using Velocity's native command sources. */
@SyncLoading
public final class VelocityCommandModule extends CommandModule<CommandSource> {
    @Provides
    @Singleton
    @NotNull
    VelocityCommandManager<CommandSource> velocityCommandManager(
            final @NotNull VelocityWinterPlugin plugin,
            final @NotNull ProxyServer server,
            final @NotNull Injector injector) {
        final var container = server.getPluginManager()
                .fromInstance(plugin)
                .orElseThrow(() -> new IllegalStateException("Winter plugin has not been registered with Velocity"));
        return new VelocityCommandManager<>(
                container,
                server,
                ExecutionCoordinator.simpleCoordinator(),
                senderMapper(injector, SenderMapper.identity()));
    }

    @Provides
    @NotNull
    CommandManager<CommandSource> commandManager(final @NotNull VelocityCommandManager<CommandSource> commandManager) {
        return commandManager;
    }

    @Provides
    @Singleton
    @NotNull
    AnnotationParser<CommandSource> annotationParser(
            final @NotNull VelocityCommandManager<CommandSource> commandManager) {
        return new AnnotationParser<>(commandManager, CommandSource.class);
    }
}
