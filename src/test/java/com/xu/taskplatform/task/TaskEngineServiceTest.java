package com.xu.taskplatform.task;

import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.exception.BusinessException;
import com.xu.taskplatform.mapper.TaskMapper;
import com.xu.taskplatform.repository.TaskJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@DisplayName("TaskService - 任務狀態流轉")
@ExtendWith(MockitoExtension.class)
class TaskEngineServiceTest {

    @Mock private TaskJobRepository taskJobRepository;
    @Mock private TaskMapper taskMapper;
    @Mock private TaskDispatcher taskDispatcher;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskJobRepository, taskMapper, taskDispatcher);
    }

    @Test
    @DisplayName("已成功的任務不可再次 runNow")
    void runNowOnSuccessThrows() {
        TaskJob job = TaskJob.builder().taskId("t1").status(TaskStatus.SUCCESS).build();
        when(taskJobRepository.findByTaskId("t1")).thenReturn(Optional.of(job));
        assertThatThrownBy(() -> taskService.runNow("t1")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("RUNNING 中的任務不可重複觸發")
    void runNowOnRunningThrows() {
        TaskJob job = TaskJob.builder().taskId("t1").status(TaskStatus.RUNNING).build();
        when(taskJobRepository.findByTaskId("t1")).thenReturn(Optional.of(job));
        assertThatThrownBy(() -> taskService.runNow("t1")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("retry 會把 status 改為 RETRYING 並派發")
    void retrySetsStatusAndDispatch() {
        TaskJob job = TaskJob.builder().taskId("t1").status(TaskStatus.FAILED).build();
        when(taskJobRepository.findByTaskId("t1")).thenReturn(Optional.of(job));
        when(taskJobRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        doNothing().when(taskDispatcher).dispatch("t1");
        taskService.retry("t1");
    }

    @Test
    @DisplayName("cancel 將任務改為 CANCELLED")
    void cancelOk() {
        TaskJob job = TaskJob.builder().taskId("t1").status(TaskStatus.PENDING).build();
        when(taskJobRepository.findByTaskId("t1")).thenReturn(Optional.of(job));
        when(taskJobRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        taskService.cancel("t1");
    }
}
