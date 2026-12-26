package com.zergatul.mixin;

import org.spongepowered.asm.mixin.injection.At;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Wraps selected invocations in nested synchronized blocks without replacing the
 * invocation instruction. The annotated provider must be {@code static Object
 * provider(int index)}. It is called once for each index, starting at zero, just
 * before acquiring that monitor. Later providers run with earlier monitors held.
 * Invocation receivers and arguments are evaluated before any monitor is acquired.
 *
 * <pre>{@code
 * @WrapInvocationInsideSynchronized(
 *     method = "tick",
 *     at = @At(value = "INVOKE", target = "Lexample/Worker;run()V"),
 *     monitorCount = 2)
 * private static Object monitor(int index) {
 *     return switch (index) {
 *         case 0 -> Locks.first();
 *         case 1 -> Locks.second();
 *         default -> throw new IllegalArgumentException();
 *     };
 * }
 * }</pre>
 *
 * <p>Monitors are released in reverse order, including when a provider or the
 * invocation throws. A null monitor throws {@link NullPointerException}.
 * Constructor invocations and injection before this()/super() are not supported.
 *
 * <p>In newer Mixin versions the default order runs after standard callbacks and
 * redirects. Mixin 0.8.5 has no injector order: injectors are applied by mixin
 * priority, and then in the order of declaration. Injectors
 * which subsequently insert returns or jumps out of the synchronized region can
 * bypass monitor cleanup.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@SuppressWarnings("unused")
public @interface WrapInvocationInsideSynchronized {
    String[] method();
    At[] at();
    int monitorCount() default 1;
    boolean remap() default true;
    int require() default -1;
    int expect() default 1;
    int allow() default -1;
    int order() default 20000;
}