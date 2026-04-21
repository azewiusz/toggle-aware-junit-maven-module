package com.junit.toggleaware.example;

import com.junit.toggleaware.annotation.ToggleAwareTest;
import com.junit.toggleaware.jupiter.TestRunContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@ToggleAwareTest
@CheckoutV2On
class MetaAnnotationDirectExecutionTest {

    @Test
    void directExecutionResolvesMetaAnnotationToggle() {
        assertTrue(TestRunContext.currentToggleState().get("checkout.v2"));
    }
}
