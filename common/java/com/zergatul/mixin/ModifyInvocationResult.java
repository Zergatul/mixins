package com.zergatul.mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Targets the invocation itself with {@code @At("INVOKE")}. The static handler takes
 * the invocation result first and returns a replacement of the same non-void type.
 * Additional parameters capture operands using {@link InvokeArgument} or {@link InvokeReceiver},
 * or arguments of the method being injected into using {@link MethodArgument}.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@SuppressWarnings("unused")
public @interface ModifyInvocationResult {
    String[] method();
    At[] at();
    Slice[] slice() default {};
    boolean remap() default true;
    int require() default -1;
    int expect() default 1;
    int allow() default -1;
}