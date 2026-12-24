package com.thewinterframework.command;

import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.Stage;
import com.thewinterframework.component.ComponentInjector;
import com.thewinterframework.expression.ExpressionResolver;
import com.thewinterframework.expression.JexlExpressionResolver;
import com.thewinterframework.plugin.WinterBootPlugin;
import com.thewinterframework.plugin.WinterPlugin;
import com.thewinterframework.plugin.module.PluginModuleManager;
import com.thewinterframework.plugin.platform.PlatformPluginManager;
import com.thewinterframework.scheduler.PluginScheduler;
import java.util.ArrayList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Runs the same phases as the platform plugins, without a server. */
@WinterBootPlugin
public final class TestPlugin implements WinterPlugin {
    private final @NotNull PluginModuleManager modules = new PluginModuleManager(this);
    private final @NotNull PluginScheduler scheduler = Mockito.mock(PluginScheduler.class);
    private @NotNull ExpressionResolver expressions = new JexlExpressionResolver();
    private @Nullable Injector injector;

    boolean start() {
        if (!modules.scanModules() || !modules.loadModules()) {
            return false;
        }
        final var guiceModules = new ArrayList<Module>();
        guiceModules.add(binder -> binder.bind(WinterPlugin.class).toInstance(this));
        guiceModules.addAll(modules.asGuiceModules());
        injector = ComponentInjector.create(this, Stage.PRODUCTION, guiceModules);
        return modules.injectModules() && modules.enableModules();
    }

    boolean stop() {
        return modules.disableModules();
    }

    @Override
    public @Nullable Injector getInjector() {
        return injector;
    }

    @Override
    public @NotNull Logger getSLF4JLogger() {
        return LoggerFactory.getLogger(TestPlugin.class);
    }

    @Override
    public @NotNull PluginModuleManager getModuleManager() {
        return modules;
    }

    @Override
    public @NotNull ExpressionResolver getExpressionResolver() {
        return expressions;
    }

    @Override
    public void setExpressionResolver(final @NotNull ExpressionResolver resolver) {
        expressions = resolver;
    }

    @Override
    public @NotNull PluginScheduler getScheduler() {
        return scheduler;
    }

    @Override
    public @NotNull PlatformPluginManager getPlatformManager() {
        return Mockito.mock(PlatformPluginManager.class);
    }

    @Override
    public @NotNull String namespace() {
        return "command-test";
    }
}
