package com.heritage.reportservice.dto.request;


import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReportRequestEvent {
    private String jobId;
    private String reportType;
    private String referenceId;
    private int totalInJob;
    private String requestedBy;
    private LocalDateTime requestedAt;
}
