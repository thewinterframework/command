package com.thewinterframework.command.processor;

import com.thewinterframework.processor.context.ProcessorContext;
import com.thewinterframework.processor.extension.WinterProcessorExtension;
import java.util.Set;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import org.jetbrains.annotations.NotNull;

/** Adds the platform's command module to the plugin. Winter discovers the command components itself. */
public abstract class CommandModuleProcessor implements WinterProcessorExtension {
    protected abstract @NotNull String platformModule();

    @Override
    public final @NotNull Set<String> supportedAnnotationNames() {
        return Set.of();
    }

    @Override
    public final void onRoundStarted(final @NotNull ProcessorContext context) {
        context.wireModule(platformModule());
    }

    @Override
    public final void process(
            final @NotNull TypeElement annotation,
            final @NotNull Set<? extends Element> elements,
            final @NotNull ProcessorContext context) {
        // No annotation is claimed, so there is nothing to process.
    }
}
