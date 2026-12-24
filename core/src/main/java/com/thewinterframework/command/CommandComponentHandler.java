package com.thewinterframework.command;

import com.google.inject.Inject;
import com.thewinterframework.component.context.ComponentContext;
import com.thewinterframework.component.handler.ComponentHandler;
import org.jetbrains.annotations.NotNull;

/** Tells {@link CommandModule} which command components Winter enabled. */
public final class CommandComponentHandler implements ComponentHandler {
    // Winter creates handlers before the injector exists, so they cannot use constructor injection.
    @Inject
    private @NotNull EnabledCommands enabled;

    @Override
    public void onEnable(final @NotNull ComponentContext context) {
        enabled.add(context.instance());
    }

    @Override
    public void onDisable(final @NotNull ComponentContext context) {
        enabled.remove(context.instance());
    }
}
