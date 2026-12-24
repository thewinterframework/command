# Winter Command

Integrates [Incendo Cloud](https://cloud.incendo.org/) with Winter components and dependency injection for **Paper** and **Velocity**. Core and Velocity require **Java 21**; Paper requires **Java 25**.

Part of [The Winter Framework](https://github.com/thewinterframework/winter/tree/4.0.0). Command `5.0.0` is in development and not on Maven Central yet; for Winter 3, use `4.0.0` from the [`master` branch](https://github.com/thewinterframework/command/tree/master).

## Modules

| Artifact | Contents | Command sender |
| --- | --- | --- |
| `com.thewinterframework:command-core:5.0.0` | `@CommandComponent`, generic extensions, and shared registration | Generic (`C`) |
| `com.thewinterframework:command-paper:5.0.0` | Command manager, annotation parser, and Winter processor for Paper | `org.incendo.cloud.paper.util.sender.Source` |
| `com.thewinterframework:command-velocity:5.0.0` | Command manager, annotation parser, and Winter processor for Velocity | `com.velocitypowered.api.command.CommandSource` |

Each adapter includes `command-core` transitively. Use one adapter per plugin and annotation processor path. The core module and Velocity adapter have no dependencies on Bukkit or Paper.

## Versions

| Dependency | Version |
| --- | --- |
| Winter Core / Paper / Velocity | `4.0.0` |
| Cloud Core / Annotations | `2.1.0` |
| Cloud Paper / Velocity | `2.0.1` |
| Velocity API used for compilation | `3.4.0-SNAPSHOT` |
| Paper API used for compilation | `26.2.build.134-stable` |
| Adventure | `5.2.0` |

Cloud versions its [core and annotations](https://github.com/Incendo/cloud/releases) independently from its [Minecraft integrations](https://github.com/Incendo/cloud-minecraft/releases). Dependency versions are centralized in `gradle/libs.versions.toml`.

## Installation

The following examples use Gradle Kotlin DSL and the coordinates of Winter `4.0.0` and Winter Command `5.0.0`.

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-parameters")
}
```

### Paper

```kotlin
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

dependencies {
    implementation("com.thewinterframework:paper:4.0.0")
    annotationProcessor("com.thewinterframework:paper:4.0.0")

    implementation("com.thewinterframework:command-paper:5.0.0")
    annotationProcessor("com.thewinterframework:command-paper:5.0.0")
}
```

The plugin must extend `PaperWinterPlugin` and declare `@WinterBootPlugin`. `PaperCommandModule` creates the command manager during plugin enable, after components are enabled, using `PaperCommandManager.buildOnEnable`. This adapter targets Paper **26.2** with Winter **4.0.0** and Java **25**.

```java
import com.thewinterframework.command.CommandComponent;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.paper.util.sender.Source;

@CommandComponent
public final class HelloCommand {
    @Command("hello")
    public void hello(final Source source) {
        source.source().sendMessage("Hello from Paper!");
    }
}
```

You can inject `PaperCommandManager<Source>`, `CommandManager<Source>`, and `AnnotationParser<Source>`. Both command manager types resolve to the same instance.

### Velocity

```kotlin
dependencies {
    implementation("com.thewinterframework:velocity:4.0.0")
    annotationProcessor("com.thewinterframework:velocity:4.0.0")
    compileOnly("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")

    implementation("com.thewinterframework:command-velocity:5.0.0")
    annotationProcessor("com.thewinterframework:command-velocity:5.0.0")
}
```

The plugin must extend `VelocityWinterPlugin` and declare both `@WinterBootPlugin` and Velocity's `@Plugin`. Its injected constructor receives `ProxyServer`, `Logger`, and `@DataDirectory Path` and passes them to `super(server, logger, directory)`. The adapter resolves the plugin container from Velocity's plugin manager instead of inheriting a parent injector. The adapter creates `VelocityCommandManager` during Winter injection before module ENABLE and uses `CommandSource` directly.

```java
import com.thewinterframework.command.CommandComponent;
import com.velocitypowered.api.command.CommandSource;
import net.kyori.adventure.text.Component;
import org.incendo.cloud.annotations.Command;

@CommandComponent
public final class HelloCommand {
    @Command("hello")
    public void hello(final CommandSource source) {
        source.sendMessage(Component.text("Hello from Velocity!"));
    }
}
```

You can inject `VelocityCommandManager<CommandSource>`, `CommandManager<CommandSource>`, and `AnnotationParser<CommandSource>`. Both command manager types resolve to the same instance.

## Command extensions

`@CommandComponent` is a Winter `@Component` stereotype. Command classes are singletons with constructor injection, and everything that works in a component works in them: `@OnEnable`, `@OnReload`, `@OnDisable`, `@RepeatingTask`, `@ScheduledAt`, `@LoadAfter`, conditions, and interceptors. The class must be public and concrete, and it always loads synchronously. A command class that a condition or interceptor discards is not registered.

In addition to commands declared with Cloud annotations, it supports:

- `ArgumentParser<C, T>`: registers a parser for `T`, including inherited implementations.
- `ParameterInjector<C, T>`: registers parameter injection for `T`.
- `CommandManagerConfiguration<C>`: configures the command manager before annotated commands are parsed.
- `AnnotationParserDecorator<C>`: customizes the annotation parser before commands are registered.
- `SenderMapper<N, C>`: replaces the default sender mapper. `N` is `CommandSourceStack` on Paper and `CommandSource` on Velocity. `C` remains the adapter's command sender type.

For example, a Velocity configuration implements:

```java
@CommandComponent
public final class Commands implements CommandManagerConfiguration<CommandSource> {
    @Override
    public void configure(final CommandManager<CommandSource> manager) {
        // Register Cloud options, parsers, or processors.
    }
}
```

Registration starts once all components are enabled. Parsers, parameter injectors, and decorators are registered first. Configurations are then applied, followed by annotation parsing for commands. Use constructor injection for component dependencies. Command managers use `ExecutionCoordinator.simpleCoordinator()`; handlers must respect the platform's threading requirements.

## Migration from Command 4.x

Command 5.0.0 requires Winter 4.0.0 on both the dependency and annotation processor paths. Both are in development; the latest releases are Command 4.0.0 and Winter 3.0.0.

- `@CommandComponent` is now a `@Component` stereotype, so adding `@Component` or `@Service` to the class is redundant.
- Command classes are created together with the other components, before any `@OnEnable` runs. Do not read state that another component prepares in `@OnEnable` from the constructor; use `@OnEnable` with `@LoadAfter`, or read it when the command runs.
- Commands are registered after all components are enabled. A component that needs its commands registered in `@OnEnable` must use `onPluginEnable` instead.
- If a component fails to enable, the plugin fails and its commands are not registered.
- `@RequiresPlugin` now works on command components on Paper.
- An `@External` command component is now loaded in every plugin that has its artifact on the `annotationProcessor` path. Remove any module that registered it by hand; that plugin also needs the command addon.
- Command classes are listed in the generated `ComponentListWire`; `CommandComponentListWire` is gone. `CommandWireProcessor` is now `CommandModuleProcessor` and only selects the platform module.
- `CommandModule` no longer has `enableComponent` or `activeComponents`. A test that registers commands by hand can call `CommandComponentHandler.onEnable` for each component before `CommandModule.onEnable`.

## Migration from Command 3.x / Winter 2.x

Command 4.0.0 requires Winter 3.0.0 on both the dependency and annotation processor paths. The platform processors implement `WinterProcessorExtension` and keep generating the adapter module and command wire. Custom processor extensions should use that SPI instead of the deprecated legacy adapter. `@CommandComponent` and the Cloud extension interfaces keep their existing contracts.

The platform modules declare `@SyncLoading` so command registration remains on the platform lifecycle thread while independent Winter modules load in parallel. On Velocity, update the boot constructor to accept `ProxyServer`, `Logger`, and `@DataDirectory Path`; Winter 3 no longer inherits a Velocity parent injector.

Winter processor options belong in each module's `src/main/resources/winter.properties`. Exclude the file from packaged resources with `tasks.processResources { exclude("winter.properties") }`.

## Migration from 2.0.0

The 3.x line changes artifact coordinates and extension contracts:

1. Replace `com.thewinterframework:command:2.0.0` with `command-paper:4.0.0` or `command-velocity:4.0.0` in both your dependencies and `annotationProcessor` configuration.
2. Keep the `com.thewinterframework.command.CommandComponent` import.
3. Add the command sender type to `CommandManagerConfiguration<C>`, `CommandConfigurationRegistrar<C>`, and `AnnotationParserDecorator<C>`.
4. Change the parameter of `CommandManagerConfiguration.configure` from `PaperCommandManager<Source>` to `CommandManager<Source>` on Paper, or to `CommandManager<CommandSource>` on Velocity. Inject the concrete command manager when you need platform-specific features.
5. If you registered the module manually, replace `CommandModule` with `com.thewinterframework.command.paper.PaperCommandModule` or `com.thewinterframework.command.velocity.VelocityCommandModule`. The adapter's annotation processor generates this registration automatically.

## Building and publishing locally

```powershell
.\gradlew.bat spotlessApply build --include-build ..\winter
.\gradlew.bat publishToMavenLocal --include-build ..\winter
```

Build with the included Gradle 9.1.0 wrapper and JDK 21 and JDK 25 available for the module toolchains.

`--include-build ..\winter` uses a sibling checkout of the Winter `4.0.0` branch and is needed until that version is published. The build fails if code is not formatted; `spotlessApply` formats it with Palantir Java Format. Shared build settings live in `build-logic`.

On Linux and macOS, use `./gradlew`. The build generates binary, source, and Javadoc JARs in `core/build/libs`, `paper/build/libs`, and `velocity/build/libs`. Published artifacts are named `command-core`, `command-paper`, and `command-velocity`.

Tests cover command execution and extensions, module generation for each platform, the separate annotation processor path, and injection of the real Velocity command manager. Verify execution on a running Paper server or Velocity proxy in the consuming plugin's integration environment.
