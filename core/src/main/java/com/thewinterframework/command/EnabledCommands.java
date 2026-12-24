package com.thewinterframework.command;

import com.google.inject.Singleton;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

/** The enabled command components, in component order. Only the lifecycle thread uses it. */
@Singleton
final class EnabledCommands {
    private final @NotNull List<Object> components = new ArrayList<>();

    void add(final @NotNull Object component) {
        components.add(component);
    }

    void remove(final @NotNull Object component) {
        components.remove(component);
    }

    @Unmodifiable
    @NotNull
    List<@NotNull Object> all() {
        return List.copyOf(components);
    }
}
