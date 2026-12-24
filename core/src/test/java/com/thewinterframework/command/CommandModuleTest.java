package com.thewinterframework.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.google.inject.Guice;
import com.google.inject.Key;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.TypeLiteral;
import com.thewinterframework.command.config.CommandManagerConfiguration;
import com.thewinterframework.command.decorator.AnnotationParserDecorator;
import com.thewinterframework.component.admission.ComponentDecision;
import com.thewinterframework.component.annotation.InterceptedBy;
import com.thewinterframework.component.annotation.SyncLoading;
import com.thewinterframework.component.context.ComponentContext;
import com.thewinterframework.component.interceptor.ComponentInterceptor;
import com.thewinterframework.component.lifecycle.ComponentPhase;
import com.thewinterframework.module.annotation.ModuleComponent;
import com.thewinterframework.service.ReloadServiceManager;
import com.thewinterframework.service.annotation.lifecycle.OnDisable;
import com.thewinterframework.service.annotation.lifecycle.OnEnable;
import com.thewinterframework.service.annotation.lifecycle.OnReload;
import com.thewinterframework.service.annotation.scheduler.RepeatingTask;
import com.thewinterframework.utils.TimeUnit;
import com.thewinterframework.wire.condition.common.expression.RequiresExpr;
import java.util.ArrayList;
import java.util.List;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.suggestion.Suggestions;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.context.CommandInput;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.injection.ParameterInjector;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.incendo.cloud.parser.ArgumentParseResult;
import org.incendo.cloud.parser.ArgumentParser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

/** Runs a plugin whose components are compiled with Winter's processor. Public because the generated index uses it. */
public class CommandModuleTest {
    @Test
    void registersExtensionsAndExecutesAnAnnotatedCommand() {
        final var plugin = new TestPlugin();
        assertTrue(plugin.start());
        final var injector = plugin.getInjector();

        assertTrue(injector.getInstance(Configuration.class).configured);
        assertTrue(injector.getInstance(Decorator.class).decorated);
        assertSame(injector.getInstance(TestCommand.class), injector.getInstance(TestCommand.class));
        final var sender = new Sender();
        manager(plugin).commandExecutor().executeCommand(sender, "echo hello").join();
        assertEquals("hello:injected", sender.result);
        assertTrue(plugin.stop());
    }

    @Test
    void commandsUseLifecycleMethodsAndTasksLikeAnyComponent() {
        final var plugin = new TestPlugin();
        assertTrue(plugin.start());
        final var command = plugin.getInjector().getInstance(LifecycleCommand.class);

        assertEquals(List.of("enable"), command.events);
        verify(plugin.getScheduler()).runAtFixedRateSync(any(), eq(0L), eq(5L), eq(TimeUnit.SECONDS));
        assertTrue(plugin.getInjector()
                .getInstance(ReloadServiceManager.class)
                .reload()
                .result());
        assertTrue(plugin.stop());
        assertEquals(List.of("enable", "reload", "disable"), command.events);
    }

    @Test
    void aFalseConditionKeepsTheCommandUnregistered() {
        final var plugin = new TestPlugin();
        assertTrue(plugin.start());

        assertNotNull(manager(plugin).commandTree().getNamedNode("echo"));
        assertNull(manager(plugin).commandTree().getNamedNode("hidden"));
        assertTrue(plugin.stop());
    }

    @Test
    void aCommandDiscardedOnEnableStaysUnregistered() {
        final var plugin = new TestPlugin();
        assertTrue(plugin.start());

        assertNull(manager(plugin).commandTree().getNamedNode("discarded"));
        assertTrue(plugin.stop());
    }

    @Test
    void aCommandUsesSuggestionsDeclaredByAClassThatComesLater() {
        final var plugin = new TestPlugin();
        assertTrue(plugin.start());

        assertNotNull(manager(plugin).commandTree().getNamedNode("paint"));
        assertTrue(plugin.stop());
    }

    @Test
    @SuppressWarnings("unchecked")
    void selectsAComponentMapperAndFallsBackToThePlatformMapper() {
        final var plugin = new TestPlugin();
        assertTrue(plugin.start());
        final var injector = plugin.getInjector();
        final SenderMapper<Integer, Sender> fallback = mock(SenderMapper.class);

        assertSame(injector.getInstance(CustomMapper.class), new TestModule().senderMapper(injector, fallback));
        assertSame(fallback, new TestModule().senderMapper(Guice.createInjector(), fallback));
        assertTrue(plugin.stop());
    }

    private static @NotNull CommandManager<Sender> manager(final @NotNull TestPlugin plugin) {
        return plugin.getInjector().getInstance(Key.get(new TypeLiteral<CommandManager<Sender>>() {}));
    }

    public static final class Sender {
        @NotNull
        String result;
    }

    public record Value(@NotNull String text) {}

    public record InjectedValue(@NotNull String text) {}

    @ModuleComponent
    @SyncLoading
    public static final class TestModule extends CommandModule<Sender> {
        @Provides
        @Singleton
        @NotNull
        CommandManager<Sender> commandManager() {
            return new TestManager();
        }

        @Provides
        @Singleton
        @NotNull
        AnnotationParser<Sender> annotationParser(final @NotNull CommandManager<Sender> manager) {
            return new AnnotationParser<>(manager, Sender.class);
        }
    }

    @CommandComponent
    public static final class LifecycleCommand {
        private final @NotNull List<String> events = new ArrayList<>();

        @OnEnable
        public void enable() {
            events.add("enable");
        }

        @OnReload
        public void reload() {
            events.add("reload");
        }

        @OnDisable
        public void disable() {
            events.add("disable");
        }

        @RepeatingTask(every = "5", unit = "SECONDS")
        public void refresh() {}
    }

    public static final class DiscardOnEnable implements ComponentInterceptor {
        @Override
        public @NotNull ComponentDecision decide(
                final @NotNull ComponentPhase phase, final @NotNull ComponentContext context) {
            return phase == ComponentPhase.ENABLE ? ComponentDecision.DISCARD : ComponentDecision.CONTINUE;
        }
    }

    @CommandComponent
    @InterceptedBy(DiscardOnEnable.class)
    public static final class DiscardedCommand {
        @Command("discarded")
        public void discarded(final @NotNull Sender sender) {}
    }

    @CommandComponent
    @RequiresExpr("false")
    public static final class HiddenCommand {
        @Command("hidden")
        public void hidden(final @NotNull Sender sender) {}
    }

    static final class TestManager extends CommandManager<Sender> {
        TestManager() {
            super(
                    ExecutionCoordinator.simpleCoordinator(),
                    CommandRegistrationHandler.nullCommandRegistrationHandler());
        }

        @Override
        public boolean hasPermission(final @NotNull Sender sender, final @NotNull String permission) {
            return true;
        }
    }

    @CommandComponent
    public static final class CustomMapper implements SenderMapper<Integer, Sender> {
        @Override
        public @NotNull Sender map(final @NotNull Integer nativeSender) {
            return new Sender();
        }

        @Override
        public @NotNull Integer reverse(final @NotNull Sender sender) {
            return 0;
        }
    }

    // Inheritance verifies that generic extension types survive extraction into the shared module.
    abstract static class BaseParser<T> implements ArgumentParser<Sender, T> {}

    @CommandComponent
    public static final class ValueParser extends BaseParser<Value> {
        @Override
        public @NotNull ArgumentParseResult<Value> parse(
                final @NotNull CommandContext<Sender> context, final @NotNull CommandInput input) {
            return ArgumentParseResult.success(new Value(input.readString()));
        }
    }

    @CommandComponent
    public static final class ValueInjector implements ParameterInjector<Sender, InjectedValue> {
        @Override
        public @NotNull InjectedValue create(
                final @NotNull CommandContext<Sender> context,
                final org.incendo.cloud.util.annotation.@NotNull AnnotationAccessor annotations) {
            return new InjectedValue("injected");
        }
    }

    @CommandComponent
    public static final class Configuration implements CommandManagerConfiguration<Sender> {
        boolean configured;

        @Override
        public void configure(final @NotNull CommandManager<Sender> manager) {
            configured = true;
        }
    }

    @CommandComponent
    public static final class Decorator implements AnnotationParserDecorator<Sender> {
        boolean decorated;

        @Override
        public void decorate(final @NotNull AnnotationParser<Sender> parser) {
            decorated = true;
        }
    }

    @CommandComponent
    public static final class PaintCommand {
        @Command("paint <color>")
        public void paint(
                final @NotNull Sender sender,
                @Argument(value = "color", suggestions = "colors") final @NotNull String color) {}
    }

    /** Named so that it is found after the command that uses it. */
    @CommandComponent
    public static final class ZColorSuggestions {
        @Suggestions("colors")
        public @NotNull List<String> colors(
                final @NotNull CommandContext<Sender> context, final @NotNull String input) {
            return List.of("red", "blue");
        }
    }

    @CommandComponent
    public static final class TestCommand {
        @Command("echo <value>")
        public void echo(
                final @NotNull Sender sender,
                @Argument("value") final @NotNull Value value,
                final @NotNull InjectedValue injected) {
            sender.result = value.text() + ":" + injected.text();
        }
    }
}
