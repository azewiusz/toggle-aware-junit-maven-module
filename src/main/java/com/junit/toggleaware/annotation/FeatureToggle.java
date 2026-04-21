package com.junit.toggleaware.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.ANNOTATION_TYPE})
@Repeatable(FeatureToggles.class)
public @interface FeatureToggle {
    String name() default "";
    Class<? extends Enum<?>> catalog() default NoFeatureToggleDefinition.class;
    String entry() default "";
    ToggleValue value();
    String introducedDate() default "";
    String endOfLifeDate() default "";
}
