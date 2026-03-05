package com.heritage.reportservice.dto.event;

import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReportCompletedEvent {
    private String jobId;
    private String reportType;
    private String referenceId;
    private boolean success;
    private String failureReason;
    private LocalDateTime completedAt;
}
