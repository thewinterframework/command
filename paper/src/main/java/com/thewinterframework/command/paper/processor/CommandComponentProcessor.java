package com.thewinterframework.command.paper.processor;

import com.google.auto.service.AutoService;
import com.thewinterframework.command.processor.CommandModuleProcessor;
import com.thewinterframework.processor.extension.WinterProcessorExtension;
import org.jetbrains.annotations.NotNull;

/** Adds the paper command module. */
@AutoService(WinterProcessorExtension.class)
public final class CommandComponentProcessor extends CommandModuleProcessor {
    @Override
    protected @NotNull String platformModule() {
        return "com.thewinterframework.command.paper.PaperCommandModule";
    }
}
