package com.thewinterframework.command;

import com.thewinterframework.component.annotation.Component;
import com.thewinterframework.component.annotation.HandledBy;
import com.thewinterframework.component.annotation.SyncLoading;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A {@link Component} that holds commands, or extends them as a parser, parameter injector, configuration, decorator or
 * sender mapper. It supports everything a component does: conditions, ordering, lifecycle methods and scheduled tasks.
 *
 * <p>Winter creates it with the other components and registers its commands once all of them are enabled.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
@HandledBy(CommandComponentHandler.class)
@SyncLoading
public @interface CommandComponent {}
