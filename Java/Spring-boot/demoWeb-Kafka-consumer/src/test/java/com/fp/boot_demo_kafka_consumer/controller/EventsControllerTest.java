package com.fp.boot_demo_kafka_consumer.controller;

import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fp.boot_demo_kafka_consumer.messaging.ReceivedEventStore;
import com.fp.boot_demo_kafka_consumer.messaging.SimpleEvent;
import com.fp.boot_demo_kafka_consumer.model.SimpleDto;

@WebMvcTest(EventsController.class)
class EventsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReceivedEventStore eventStore;

    @Test
    void listsReceivedEvents() throws Exception {
        SimpleEvent event = new SimpleEvent(
                UUID.randomUUID(),
                SimpleEvent.Operation.UPSERT,
                new SimpleDto(12, "apple"),
                Instant.parse("2026-01-01T10:00:00Z"));
        when(eventStore.getAll()).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value(event.eventId().toString()))
                .andExpect(jsonPath("$[0].operation").value("UPSERT"))
                .andExpect(jsonPath("$[0].record.id").value(12))
                .andExpect(jsonPath("$[0].record.name").value("apple"))
                .andExpect(jsonPath("$[0].occurredAt").value("2026-01-01T10:00:00Z"));
    }

    @Test
    void returnsAnEmptyArrayWhenThereAreNoReceivedEvents() throws Exception {
        when(eventStore.getAll()).thenReturn(List.of());

        var response = mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0))
                .andReturn();

        assertEquals("[]", response.getResponse().getContentAsString());
    }
}
