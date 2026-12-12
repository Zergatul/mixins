package com.zergatul.mixin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Captures an argument at the invocation site by its exact declared type. */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface InvokeArgument {
    /** Zero-based among arguments of this type, excluding the receiver. Omit for a unique match. */
    int ordinal() default -1;
}