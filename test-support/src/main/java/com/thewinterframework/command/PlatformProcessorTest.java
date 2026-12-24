package com.thewinterframework.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thewinterframework.processor.extension.WinterProcessorExtension;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ServiceLoader;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlatformProcessorTest {
    @TempDir
    @NotNull
    Path directory;

    @Test
    void discoversOnlyTheSelectedCommandProcessor() throws Exception {
        final var platform = System.getProperty("command.test.platform");
        final var handlers = ServiceLoader.load(WinterProcessorExtension.class).stream()
                .map(ServiceLoader.Provider::type)
                .filter(type -> type.getName().startsWith("com.thewinterframework.command."))
                .toList();
        assertEquals(1, handlers.size());
        assertTrue(handlers.getFirst().getName().contains("." + platform + "."));
        if (platform.equals("velocity")) {
            assertThrows(ClassNotFoundException.class, () -> Class.forName("org.bukkit.plugin.java.JavaPlugin"));
        }
    }

    @Test
    void compilesAConsumerAndGeneratesItsPlatformModule() throws Exception {
        final var platform = System.getProperty("command.test.platform");
        final var moduleName = platform.equals("paper") ? "PaperCommandModule" : "VelocityCommandModule";
        final var senderType = platform.equals("paper")
                ? "org.incendo.cloud.paper.util.sender.Source"
                : "com.velocitypowered.api.command.CommandSource";
        final var body = platform.equals("paper")
                ? "sender.source().sendMessage(\"Hello from Paper!\");"
                : "sender.sendMessage(net.kyori.adventure.text.Component.text(\"Hello from Velocity!\"));";
        final var sources = Files.createDirectories(directory.resolve("sources/example"));
        final var plugin = sources.resolve("TestPlugin.java");
        final var pluginBody = platform.equals("paper")
                ? "public final class TestPlugin extends com.thewinterframework.paper.PaperWinterPlugin {}"
                : """
                    @com.velocitypowered.api.plugin.Plugin(id = "command-test", name = "Command Test", version = "1.0")
                    public final class TestPlugin extends com.thewinterframework.velocity.VelocityWinterPlugin {
                        @com.google.inject.Inject
                        public TestPlugin(com.velocitypowered.api.proxy.ProxyServer server, org.slf4j.Logger logger, @com.velocitypowered.api.plugin.annotation.DataDirectory java.nio.file.Path directory) { super(server, logger, directory); }
                    }
                    """;
        Files.writeString(plugin, """
                package example;
                @com.thewinterframework.plugin.WinterBootPlugin
                %s
                """.formatted(pluginBody));
        final var command = sources.resolve("TestCommand.java");
        Files.writeString(command, """
                package example;
                @com.thewinterframework.command.CommandComponent
                public final class TestCommand {
                    @org.incendo.cloud.annotations.Command("hello")
                    public void hello(%s sender) { %s }
                }
                """.formatted(senderType, body));
        final var output = Files.createDirectories(directory.resolve("classes"));
        final var generated = Files.createDirectories(directory.resolve("generated"));
        final var diagnostics = new DiagnosticCollector<JavaFileObject>();
        final var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        try (final var manager = compiler.getStandardFileManager(diagnostics, null, null)) {
            final var options = List.of(
                    "-classpath",
                    System.getProperty("command.test.classpath"),
                    "-processorpath",
                    System.getProperty("command.test.processorpath"),
                    "-d",
                    output.toString(),
                    "-s",
                    generated.toString(),
                    "-parameters");
            assertTrue(
                    compiler.getTask(
                                    null,
                                    manager,
                                    diagnostics,
                                    options,
                                    null,
                                    manager.getJavaFileObjectsFromPaths(List.of(plugin, command)))
                            .call(),
                    () -> diagnostics.getDiagnostics().toString());
        }
        final var provider = Files.readString(
                generated.resolve("example/autogenerated_winter_modules/ProcessorModuleProvider.java"));
        assertTrue(provider.contains("com.thewinterframework.command." + platform + "." + moduleName));
        assertFalse(provider.contains(platform.equals("paper") ? "VelocityCommandModule" : "PaperCommandModule"));
        try (final var loader = new URLClassLoader(
                new URL[] {output.toUri().toURL()}, getClass().getClassLoader())) {
            final var wire = (com.thewinterframework.processor.wire.ClassListWire)
                    loader.loadClass("example.autogenerated_winter_modules.CommandComponentListWire")
                            .getConstructor()
                            .newInstance();
            assertEquals(List.of(loader.loadClass("example.TestCommand")), List.copyOf(wire.getWiredClasses()));
        }
    }
}
