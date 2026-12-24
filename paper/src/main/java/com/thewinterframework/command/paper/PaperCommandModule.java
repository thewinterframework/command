package com.thewinterframework.command.paper;

import com.google.inject.Injector;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.thewinterframework.command.CommandModule;
import com.thewinterframework.component.annotation.SyncLoading;
import org.bukkit.plugin.java.JavaPlugin;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.paper.util.sender.PaperSimpleSenderMapper;
import org.incendo.cloud.paper.util.sender.Source;
import org.jetbrains.annotations.NotNull;

/** Winter command integration using Cloud's Paper sender wrappers. */
@SyncLoading
public final class PaperCommandModule extends CommandModule<Source> {
    @Provides
    @Singleton
    @NotNull
    PaperCommandManager<Source> paperCommandManager(
            final @NotNull JavaPlugin plugin, final @NotNull Injector injector) {
        return PaperCommandManager.builder(senderMapper(injector, PaperSimpleSenderMapper.simpleSenderMapper()))
                .executionCoordinator(ExecutionCoordinator.simpleCoordinator())
                .buildOnEnable(plugin);
    }

    @Provides
    @NotNull
    CommandManager<Source> commandManager(final @NotNull PaperCommandManager<Source> commandManager) {
        return commandManager;
    }

    @Provides
    @Singleton
    @NotNull
    AnnotationParser<Source> annotationParser(final @NotNull PaperCommandManager<Source> commandManager) {
        return new AnnotationParser<>(commandManager, Source.class);
    }
}
