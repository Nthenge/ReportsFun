package com.heritage.reportservice.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DocumentReportResponse {
    private Long id;
    private Long quoteId;
    private String documentType;
    private String purpose;
    private LocalDateTime createdOn;
    private LocalDateTime updatedOn;
    private String status;
}
