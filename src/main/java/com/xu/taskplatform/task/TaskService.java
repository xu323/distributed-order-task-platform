package com.xu.taskplatform.task;

import com.xu.taskplatform.common.ErrorCode;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.dto.TaskDto;
import com.xu.taskplatform.entity.TaskJob;
import com.xu.taskplatform.exception.BusinessException;
import com.xu.taskplatform.exception.ResourceNotFoundException;
import com.xu.taskplatform.mapper.TaskMapper;
import com.xu.taskplatform.repository.TaskJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskJobRepository taskJobRepository;
    private final TaskMapper taskMapper;
    private final TaskDispatcher taskDispatcher;

    public PageResult<TaskDto> list(TaskStatus status, Pageable pageable) {
        Page<TaskJob> page = (status != null)
                ? taskJobRepository.findByStatus(status, pageable)
                : taskJobRepository.findAll(pageable);
        return PageResult.of(page, taskMapper::toDto);
    }

    public TaskDto get(String taskId) {
        TaskJob job = taskJobRepository.findByTaskId(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.TASK_NOT_FOUND, "找不到任務 " + taskId));
        return taskMapper.toDto(job);
    }

    @Transactional
    public TaskDto runNow(String taskId) {
        TaskJob job = taskJobRepository.findByTaskId(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.TASK_NOT_FOUND, "找不到任務 " + taskId));
        if (job.getStatus() == TaskStatus.RUNNING) {
            throw new BusinessException(ErrorCode.TASK_INVALID_STATE, "任務正在執行中");
        }
        if (job.getStatus() == TaskStatus.SUCCESS) {
            throw new BusinessException(ErrorCode.TASK_INVALID_STATE, "任務已成功，不可重新執行");
        }
        taskDispatcher.dispatch(taskId);
        return taskMapper.toDto(job);
    }

    @Transactional
    public TaskDto retry(String taskId) {
        TaskJob job = taskJobRepository.findByTaskId(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.TASK_NOT_FOUND, "找不到任務 " + taskId));
        if (job.getStatus() == TaskStatus.SUCCESS) {
            throw new BusinessException(ErrorCode.TASK_INVALID_STATE, "任務已成功，不需要重試");
        }
        job.setStatus(TaskStatus.RETRYING);
        job.setNextRunAt(java.time.Instant.now());
        taskJobRepository.save(job);
        taskDispatcher.dispatch(taskId);
        return taskMapper.toDto(job);
    }

    @Transactional
    public TaskDto cancel(String taskId) {
        TaskJob job = taskJobRepository.findByTaskId(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.TASK_NOT_FOUND, "找不到任務 " + taskId));
        if (job.getStatus() == TaskStatus.SUCCESS || job.getStatus() == TaskStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.TASK_INVALID_STATE, "目前狀態不可取消: " + job.getStatus());
        }
        job.setStatus(TaskStatus.CANCELLED);
        job.setCompletedAt(java.time.Instant.now());
        taskJobRepository.save(job);
        return taskMapper.toDto(job);
    }
}
