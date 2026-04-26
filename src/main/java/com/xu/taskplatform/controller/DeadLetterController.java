package com.xu.taskplatform.controller;

import com.xu.taskplatform.common.ApiResponse;
import com.xu.taskplatform.common.ErrorCode;
import com.xu.taskplatform.common.PageResult;
import com.xu.taskplatform.common.enums.DeadLetterStatus;
import com.xu.taskplatform.deadletter.DeadLetterService;
import com.xu.taskplatform.dto.DeadLetterDto;
import com.xu.taskplatform.entity.DeadLetterMessage;
import com.xu.taskplatform.exception.ResourceNotFoundException;
import com.xu.taskplatform.mapper.DeadLetterMapper;
import com.xu.taskplatform.repository.DeadLetterMessageRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "DeadLetters")
@RestController
@RequestMapping("/api/dead-letters")
@RequiredArgsConstructor
public class DeadLetterController {

    private final DeadLetterMessageRepository deadLetterMessageRepository;
    private final DeadLetterMapper deadLetterMapper;
    private final DeadLetterService deadLetterService;

    @Operation(summary = "查詢死信列表")
    @GetMapping
    public ApiResponse<PageResult<DeadLetterDto>> list(
            @RequestParam(required = false) DeadLetterStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "receivedAt"));
        Page<DeadLetterMessage> result = (status != null)
                ? deadLetterMessageRepository.findByStatus(status, pageable)
                : deadLetterMessageRepository.findAll(pageable);
        return ApiResponse.ok(PageResult.of(result, deadLetterMapper::toDto));
    }

    @Operation(summary = "查詢單一死信")
    @GetMapping("/{dlId}")
    public ApiResponse<DeadLetterDto> get(@PathVariable String dlId) {
        DeadLetterMessage dl = deadLetterMessageRepository.findByDlId(dlId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.DEAD_LETTER_NOT_FOUND, "找不到死信 " + dlId));
        return ApiResponse.ok(deadLetterMapper.toDto(dl));
    }

    @Operation(summary = "重新處理死信訊息")
    @PostMapping("/{dlId}/reprocess")
    public ApiResponse<DeadLetterDto> reprocess(@PathVariable String dlId) {
        DeadLetterMessage dl = deadLetterService.reprocess(dlId);
        return ApiResponse.ok(deadLetterMapper.toDto(dl));
    }
}
