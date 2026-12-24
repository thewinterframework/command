package com.thewinterframework.command.processor;

import com.thewinterframework.command.CommandComponent;
import com.thewinterframework.processor.WinterProcessor;
import com.thewinterframework.processor.context.ProcessorContext;
import com.thewinterframework.processor.extension.WinterProcessorExtension;
import java.util.Set;
import java.util.TreeSet;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import org.jetbrains.annotations.NotNull;

/** Generates command wires through Winter's processor extension SPI. */
public abstract class CommandWireProcessor implements WinterProcessorExtension {
    private final @NotNull Set<String> classes = new TreeSet<>();

    protected abstract @NotNull String platformModule();

    @Override
    public final @NotNull Set<String> supportedAnnotationNames() {
        return Set.of(CommandComponent.class.getCanonicalName());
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
        elements.stream()
                .filter(element -> element.getKind().isClass())
                .map(element -> ((TypeElement) element).getQualifiedName() + ".class")
                .forEach(classes::add);
    }

    @Override
    public final void onProcessingFinished(final @NotNull ProcessorContext context) {
        WinterProcessor.writeClassWire(
                context, "CommandComponentListWire", context.getWinterModulePackageString(), classes);
    }
}
