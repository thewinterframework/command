package com.thewinterframework.command;

import com.google.inject.Binder;
import com.google.inject.Inject;
import com.google.inject.Injector;
import com.thewinterframework.command.config.CommandConfigurationRegistrar;
import com.thewinterframework.command.config.CommandManagerConfiguration;
import com.thewinterframework.command.decorator.AnnotationParserDecorator;
import com.thewinterframework.component.ComponentManager;
import com.thewinterframework.component.ComponentModule;
import com.thewinterframework.component.meta.ComponentDescriptor;
import com.thewinterframework.plugin.WinterPlugin;
import com.thewinterframework.plugin.module.PluginModule;
import com.thewinterframework.processor.module.ProcessorModule;
import io.leangen.geantyref.GenericTypeReflector;
import io.leangen.geantyref.TypeToken;
import java.util.Comparator;
import java.util.List;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.injection.ParameterInjector;
import org.incendo.cloud.parser.ArgumentParser;
import org.incendo.cloud.parser.ParserDescriptor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Registers the enabled {@link CommandComponent}s with Cloud, specialized by each platform's sender type.
 *
 * @param <C> the command sender type
 */
public abstract class CommandModule<C> implements ProcessorModule {
    // Winter creates modules before the injector exists, so they cannot use constructor injection.
    @Inject
    private @NotNull CommandManager<C> commandManager;

    @Inject
    private @Nullable CommandConfigurationRegistrar<C> configurationRegistrar;

    @Inject
    private @NotNull AnnotationParser<C> annotationParser;

    @Inject
    private @NotNull EnabledCommands enabledCommands;

    /** Commands may use any component, so they are registered once components are enabled. */
    @Override
    public @NotNull List<Class<? extends PluginModule>> depends(final @NotNull WinterPlugin plugin) {
        return List.of(ComponentModule.class);
    }

    @Override
    public void configure(final @NotNull Binder binder) {
        binder.bind(EnabledCommands.class);
    }

    /**
     * Selects a component sender mapper, falling back to the platform default.
     *
     * @param injector the plugin injector
     * @param fallback the platform mapper
     * @param <N> the native platform sender type
     * @return the selected mapper
     */
    @SuppressWarnings("unchecked")
    protected final <N> @NotNull SenderMapper<N, C> senderMapper(
            final @NotNull Injector injector, final @NotNull SenderMapper<N, C> fallback) {
        // The command manager is created with the injector, before components are enabled.
        return injector.getInstance(ComponentManager.class).components().stream()
                .<Class<?>>map(ComponentDescriptor::type)
                .filter(type -> type.isAnnotationPresent(CommandComponent.class))
                .filter(SenderMapper.class::isAssignableFrom)
                .min(Comparator.comparing(Class::getName))
                .map(type -> (SenderMapper<N, C>) injector.getInstance(type))
                .orElse(fallback);
    }

    @Override
    public boolean onEnable(final @NotNull WinterPlugin plugin) throws Exception {
        final var components = enabledCommands.all();
        components.forEach(this::registerExtensions);
        configurationRegistrar.configure(commandManager);
        for (final var component : components) {
            annotationParser.parse(component);
        }
        return true;
    }

    @Override
    public boolean onDisable(final @NotNull WinterPlugin plugin) throws Exception {
        // The registrar is missing when the plugin failed before the injector was created.
        if (configurationRegistrar != null) {
            configurationRegistrar.clear();
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private void registerExtensions(final @NotNull Object component) {
        if (component instanceof ArgumentParser<?, ?> parser) {
            final var type = componentType(component.getClass(), ArgumentParser.class);
            commandManager
                    .parserRegistry()
                    .registerParser(ParserDescriptor.of((ArgumentParser<C, Object>) parser, type));
        }
        if (component instanceof ParameterInjector<?, ?> parameterInjector) {
            final var type = componentType(component.getClass(), ParameterInjector.class);
            commandManager.parameterInjectorRegistry().registerInjector(type, (ParameterInjector<C, Object>)
                    parameterInjector);
        }
        if (component instanceof CommandManagerConfiguration<?> configuration) {
            configurationRegistrar.register((CommandManagerConfiguration<C>) configuration);
        }
        if (component instanceof AnnotationParserDecorator<?> decorator) {
            ((AnnotationParserDecorator<C>) decorator).decorate(annotationParser);
        }
    }

    @SuppressWarnings("unchecked")
    private static @NotNull TypeToken<Object> componentType(
            final @NotNull Class<?> componentClass, final @NotNull Class<?> role) {
        final var type = GenericTypeReflector.getTypeParameter(componentClass, role.getTypeParameters()[1]);
        if (type == null) {
            throw new IllegalArgumentException(
                    "Missing generic type for " + role.getSimpleName() + " on " + componentClass.getName());
        }
        return (TypeToken<Object>) TypeToken.get(type);
    }
}
