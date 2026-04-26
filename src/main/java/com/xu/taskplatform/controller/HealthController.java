package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Health")
@RestController
@RequestMapping
public class HealthController {

    @Operation(summary = "服務存活性檢查")
    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of(
                "service", "distributed-order-task-platform",
                "status", "UP",
                "version", "0.1.0"
        ));
    }
}
