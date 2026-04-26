package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.NotificationStatus;
import com.xu.taskplatform.dto.NotificationDto;
import com.xu.taskplatform.dto.SimulateNotificationFailureRequest;
import com.xu.taskplatform.notification.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Notifications")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "查詢通知列表")
    @GetMapping
    public ApiResponse<PageResult<NotificationDto>> list(
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ApiResponse.ok(notificationService.list(status, pageable));
    }

    @Operation(summary = "設定通知模擬失敗率 (0~1)")
    @PostMapping("/simulate-failure")
    public ApiResponse<Map<String, Object>> simulateFailure(@Valid @RequestBody SimulateNotificationFailureRequest req) {
        notificationService.setSimulatedFailureRate(req.getFailureRate());
        return ApiResponse.ok(Map.of("failureRate", req.getFailureRate()));
    }
}
