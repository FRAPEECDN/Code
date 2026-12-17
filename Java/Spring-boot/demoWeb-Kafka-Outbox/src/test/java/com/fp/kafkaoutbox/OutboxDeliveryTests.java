package com.fp.kafkaoutbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.fp.kafkaoutbox.messaging.RecordChangeEvent;
import com.fp.kafkaoutbox.model.RecordDto;
import com.fp.kafkaoutbox.repository.OutboxRepository;
import com.fp.kafkaoutbox.service.InboxService;
import com.fp.kafkaoutbox.service.RecordService;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@TestPropertySource(properties = "spring.kafka.listener.auto-startup=false")
class OutboxDeliveryTests {
    @Autowired
    private RecordService records;

    @Autowired
    private OutboxRepository outbox;

    @Autowired
    private InboxService inbox;

    @Test
    @Transactional
    void createWritesRecordAndOutboxInSameTransaction() {
        RecordDto created = records.create(new RecordDto(null, "apple"));

        assertThat(created.id()).isNotNull();
        assertThat(outbox.findAll()).hasSize(1);
        assertThat(outbox.findAll().getFirst().getStatus().name()).isEqualTo("PENDING");
    }

    @Test
    @Transactional
    void inboxAcceptsEventOnce() {
        RecordChangeEvent event = new RecordChangeEvent(
                UUID.randomUUID(), "CREATE", new RecordDto(1L, "apple"), java.time.Instant.now());

        assertThat(inbox.receiveOnce(event)).isTrue();
        assertThat(inbox.receiveOnce(event)).isFalse();
    }
}
