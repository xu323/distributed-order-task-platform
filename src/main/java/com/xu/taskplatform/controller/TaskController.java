package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.TaskStatus;
import com.xu.taskplatform.dto.TaskDto;
import com.xu.taskplatform.task.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tasks")
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @Operation(summary = "查詢任務列表 (分頁，可篩選 status)")
    @GetMapping
    public ApiResponse<PageResult<TaskDto>> list(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ApiResponse.ok(taskService.list(status, pageable));
    }

    @Operation(summary = "查詢單一任務")
    @GetMapping("/{taskId}")
    public ApiResponse<TaskDto> get(@PathVariable String taskId) {
        return ApiResponse.ok(taskService.get(taskId));
    }

    @Operation(summary = "立即執行任務")
    @PostMapping("/{taskId}/run")
    public ApiResponse<TaskDto> run(@PathVariable String taskId) {
        return ApiResponse.ok(taskService.runNow(taskId));
    }

    @Operation(summary = "重試任務")
    @PostMapping("/{taskId}/retry")
    public ApiResponse<TaskDto> retry(@PathVariable String taskId) {
        return ApiResponse.ok(taskService.retry(taskId));
    }

    @Operation(summary = "取消任務")
    @PostMapping("/{taskId}/cancel")
    public ApiResponse<TaskDto> cancel(@PathVariable String taskId) {
        return ApiResponse.ok(taskService.cancel(taskId));
    }
}
