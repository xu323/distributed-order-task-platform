package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.dto.MonitoringSummaryDto;
import com.xu.taskplatform.monitoring.MonitoringService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Monitoring")
@RestController
@RequestMapping("/api/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringService monitoringService;

    @Operation(summary = "Dashboard 統計摘要")
    @GetMapping("/summary")
    public ApiResponse<MonitoringSummaryDto> summary() {
        return ApiResponse.ok(monitoringService.summary());
    }

    @Operation(summary = "簡易吞吐量資訊")
    @GetMapping("/throughput")
    public ApiResponse<Map<String, Long>> throughput() {
        return ApiResponse.ok(monitoringService.throughput());
    }
}
