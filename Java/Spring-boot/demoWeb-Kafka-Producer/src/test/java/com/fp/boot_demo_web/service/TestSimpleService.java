package com.fp.boot_demo_web.service;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.fp.boot_demo_web.exceptions.EntityNotFoundException;
import com.fp.boot_demo_web.exceptions.GeneralServiceException;
import com.fp.boot_demo_web.model.dto.SimpleDto;
import com.fp.boot_demo_web.model.entities.SimpleEntity;
import com.fp.boot_demo_web.messaging.SimpleEvent;
import com.fp.boot_demo_web.repository.SimpleRepository;

/**
 * Unit tests for service operations using a mocked repository.
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
public class TestSimpleService {

    @InjectMocks
    private SimpleService testService;

    @Mock
    private SimpleRepository testRepository;

    @Mock
    private KafkaTemplate<String, SimpleEvent> kafkaTemplate;

    private List<SimpleEntity> setupData;

    @BeforeEach
    void setUp() {
        setupData = List.of(
                new SimpleEntity(0, "apple"),
                new SimpleEntity(0, "pear"),
                new SimpleEntity(0, "peach"),
                new SimpleEntity(0, "grape"),
                new SimpleEntity(0, "orange"));
    }

    @Test
    public void testGetAll() {
        when(testRepository.findAll()).thenReturn(setupData);

        List<SimpleDto> results = testService.getAll();
        assertThat(results.size(), equalTo(setupData.size()));
        for (SimpleDto entry : results) {
            assertThat(entry.name(), not(blankOrNullString()));
        }
    }

    @Test
    public void testGetOne() {
        when(testRepository.findById(1)).thenReturn(Optional.of(setupData.get(1)));

        SimpleDto result = testService.getOne(1);
        assertThat(result, notNullValue());
        assertThat(result.name(), not(blankOrNullString()));
    }

    @Test
    public void testCreate() {
        when(testRepository.save(isA(SimpleEntity.class))).thenReturn(new SimpleEntity(1, "newValue"));
        when(kafkaTemplate.send(anyString(), anyString(), isA(SimpleEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        SimpleDto value = new SimpleDto(0, "newValue");
        SimpleDto newValue = testService.createOne(value);
        assertThat(newValue.name(), not(blankOrNullString()));
        assertThat(newValue.name(), equalTo(value.name()));
        verify(kafkaTemplate).send(eq(SimpleEvent.TOPIC), eq("1"), argThat(event ->
                event.operation() == SimpleEvent.Operation.UPSERT && event.record().equals(newValue)));
    }

    @Test
    public void testUpdate() {
        when(testRepository.findById(1)).thenReturn(Optional.of(setupData.get(1)));
        when(testRepository.save(isA(SimpleEntity.class))).thenReturn(new SimpleEntity(1, "changedValue"));
        when(kafkaTemplate.send(anyString(), anyString(), isA(SimpleEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        SimpleDto oldValue = testService.getOne(1);
        SimpleDto newValue = new SimpleDto(oldValue.id(), "changedValue");
        SimpleDto updateResult = testService.updateOne(1, newValue);
        assertThat(updateResult.name(), not(blankOrNullString()));
        assertThat(updateResult.name(), equalTo(newValue.name()));
        verify(kafkaTemplate).send(eq(SimpleEvent.TOPIC), eq("1"), argThat(event ->
                event.operation() == SimpleEvent.Operation.UPSERT && event.record().equals(updateResult)));
    }

    @Test
    public void testUpdateWithNullValue() {
        assertThrows(NullPointerException.class, () -> testService.updateOne(1, null));
        verifyNoInteractions(testRepository, kafkaTemplate);
    }

    @Test
    public void testCreateStillSucceedsWhenPublishingFailsAsynchronously() {
        when(testRepository.save(isA(SimpleEntity.class))).thenReturn(new SimpleEntity(1, "newValue"));
        when(kafkaTemplate.send(anyString(), anyString(), isA(SimpleEvent.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")));

        SimpleDto saved = testService.createOne(new SimpleDto(0, "newValue"));

        assertThat(saved.name(), equalTo("newValue"));
        verify(kafkaTemplate).send(eq(SimpleEvent.TOPIC), eq("1"), isA(SimpleEvent.class));
    }

    @Test
    public void testDelete() {
        when(testRepository.findById(1)).thenReturn(Optional.of(setupData.get(1)));
        Mockito.doNothing().when(testRepository).delete(isA(SimpleEntity.class));
        when(kafkaTemplate.send(anyString(), anyString(), isA(SimpleEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        testService.deleteOne(1);
        verify(kafkaTemplate).send(eq(SimpleEvent.TOPIC), eq("0"), argThat(event ->
                event.operation() == SimpleEvent.Operation.DELETE));
    }

    @Test
    public void testCreateWithNullFail() {
        SimpleDto value = null;
        Exception exception = assertThrows(NullPointerException.class, () -> {
            testService.createOne(value);
        });
        assertThat(exception.getMessage(), blankOrNullString());
    }

    @Test
    public void testGetOneFail() {
        when(testRepository.findById(isA(Integer.class))).thenReturn(Optional.empty());
        Exception exception = assertThrows(EntityNotFoundException.class, () -> {
            testService.getOne(10);
        });
        assertThat(exception.getMessage(), not(blankOrNullString()));
    }

    @Test
    public void testCreateFail() {
        when(testRepository.save(isA(SimpleEntity.class))).thenThrow(IllegalArgumentException.class);
        Exception exception = assertThrows(GeneralServiceException.class, () -> {
            testService.createOne(new SimpleDto(10, "Coconut"));
        });
        assertThat(exception.getMessage(), not(blankOrNullString()));
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    public void testUpdateFail() {
        when(testRepository.findById(isA(Integer.class))).thenReturn(Optional.empty());
        Exception exception = assertThrows(EntityNotFoundException.class, () -> {
            testService.updateOne(10, new SimpleDto(10, "Coconut"));
        });
        assertThat(exception.getMessage(), not(blankOrNullString()));
    }

    @Test
    public void testUpdateSaveFail() {
        when(testRepository.findById(isA(Integer.class))).thenReturn(Optional.of(setupData.get(1)));
        when(testRepository.save(isA(SimpleEntity.class))).thenThrow(IllegalArgumentException.class);
        Exception exception = assertThrows(GeneralServiceException.class, () -> {
            testService.updateOne(10, new SimpleDto(10, "Coconut"));
        });
        assertThat(exception.getMessage(), not(blankOrNullString()));
    }

    @Test
    public void testDeleteFail() {
        when(testRepository.findById(isA(Integer.class))).thenReturn(Optional.empty());
        Exception exception = assertThrows(EntityNotFoundException.class, () -> {
            testService.deleteOne(10);
        });
        assertThat(exception.getMessage(), not(blankOrNullString()));
    }

}
