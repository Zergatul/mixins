package com.zergatul.mixin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Captures an argument of the method being injected into, by its exact declared type. The slot is read
 * at the injection point, so this also works before the superclass constructor call.
 * Constructors of inner classes have the outer instance as a synthetic first argument.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface MethodArgument {
    /** Zero-based among the method's arguments of this type. Omit for a unique match. */
    int ordinal() default -1;
}