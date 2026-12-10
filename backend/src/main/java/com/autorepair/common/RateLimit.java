package com.autorepair.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Enforces per-client request rate limiting on controller methods via AOP.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    int windowSeconds() default 60;

    int maxRequests() default 30;

    String keyPrefix() default "";
}
