package com.junit.toggleaware.annotation;

import com.junit.toggleaware.jupiter.ToggleStateCondition;
import com.junit.toggleaware.jupiter.ToggleAwareReportExtension;
import com.junit.toggleaware.jupiter.ToggleStateContextExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@ExtendWith(ToggleStateCondition.class)
@ExtendWith(ToggleStateContextExtension.class)
@ExtendWith(ToggleAwareReportExtension.class)
public @interface ToggleAwareTest {
}
