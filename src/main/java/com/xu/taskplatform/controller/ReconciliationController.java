package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.dto.ReconciliationDto;
import com.xu.taskplatform.entity.ReconciliationJob;
import com.xu.taskplatform.mapper.ReconciliationMapper;
import com.xu.taskplatform.reconciliation.ReconciliationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Reconciliation")
@RestController
@RequestMapping("/api/reconciliation")
@RequiredArgsConstructor
public class ReconciliationController {

    private final ReconciliationService reconciliationService;
    private final ReconciliationMapper reconciliationMapper;

    @Operation(summary = "查詢對帳任務列表")
    @GetMapping("/jobs")
    public ApiResponse<PageResult<ReconciliationDto>> jobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ApiResponse.ok(reconciliationService.list(pageable));
    }

    @Operation(summary = "手動執行對帳 (預設前一天)")
    @PostMapping("/run")
    public ApiResponse<ReconciliationDto> run(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate target = (date != null) ? date : LocalDate.now().minusDays(1);
        ReconciliationJob job = reconciliationService.run(target);
        return ApiResponse.ok(reconciliationMapper.toDto(job));
    }
}
