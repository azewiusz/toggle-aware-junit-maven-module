package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.FeatureToggle;
import com.junit.toggleaware.annotation.ToggleValue;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@FeatureToggle(catalog = ExampleFeatureToggles.class, entry = "LOYALTY_POINTS", value = ToggleValue.OFF)
public @interface LoyaltyPointsOff {
}
