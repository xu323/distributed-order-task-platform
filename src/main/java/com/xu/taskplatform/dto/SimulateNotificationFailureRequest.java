package com.xu.taskplatform.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimulateNotificationFailureRequest {

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double failureRate;
}
