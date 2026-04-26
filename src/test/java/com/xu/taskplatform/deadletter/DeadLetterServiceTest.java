package com.xu.taskplatform.deadletter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.config.AppProperties;
import com.xu.taskplatform.entity.DeadLetterMessage;
import com.xu.taskplatform.exception.BusinessException;
import com.xu.taskplatform.exception.ResourceNotFoundException;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import com.xu.taskplatform.repository.mongo.ErrorLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@DisplayName("DeadLetterService")
@ExtendWith(MockitoExtension.class)
class DeadLetterServiceTest {

    @Mock private DeadLetterMessageRepository deadLetterMessageRepository;
    @Mock private ErrorLogRepository errorLogRepository;
    @Mock private RabbitTemplate rabbitTemplate;

    private DeadLetterService service;

    @BeforeEach
    void setUp() {
        service = new DeadLetterService(deadLetterMessageRepository, errorLogRepository,
                rabbitTemplate, new ObjectMapper(), new AppProperties());
    }

    @Test
    @DisplayName("找不到死信會丟 ResourceNotFoundException")
    void notFoundShouldThrow() {
        when(deadLetterMessageRepository.findByDlId("x")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.reprocess("x"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("已經處理過的死信不可再 reprocess")
    void reprocessedShouldThrow() {
        DeadLetterMessage dl = DeadLetterMessage.builder().dlId("x").status(DeadLetterStatus.REPROCESSED).build();
        when(deadLetterMessageRepository.findByDlId("x")).thenReturn(Optional.of(dl));
        assertThatThrownBy(() -> service.reprocess("x"))
                .isInstanceOf(BusinessException.class);
    }
}
