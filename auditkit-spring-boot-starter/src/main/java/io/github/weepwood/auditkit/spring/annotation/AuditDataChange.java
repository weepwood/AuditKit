package io.github.weepwood.auditkit.spring.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditDataChange {
    String value();
    String resourceType();
    String resourceId() default "";
    String before() default "";
    String after() default "#result";
}
