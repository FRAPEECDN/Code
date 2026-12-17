package com.fp.boot_demo_web.observability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import io.micrometer.observation.ObservationRegistry;

class ObservabilityControllerTest {
    @Test
    void bootManagedModeRecordsSuccessAndRejectsBlankItems() {
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        beanFactory.addBean("observationRegistry", ObservationRegistry.create());
        ObservabilityController controller = new ObservabilityController(
                Optional.empty(),
                beanFactory.getBeanProvider(ObservationRegistry.class));

        assertEquals("Processed sample-order", controller.runDemo("sample-order"));
        assertThrows(IllegalArgumentException.class, () -> controller.runDemo(" "));
    }
}
