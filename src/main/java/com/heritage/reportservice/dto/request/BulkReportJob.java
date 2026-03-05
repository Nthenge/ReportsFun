package com.heritage.reportservice.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BulkReportJob {
    private String jobId;
    private String reportType;
    private int totalRequested;
    private int totalCompleted;
    private int totalFailed;
    private String status;            // PROCESSING, COMPLETED, PARTIAL, FAILED
    private String requestedBy;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
}
