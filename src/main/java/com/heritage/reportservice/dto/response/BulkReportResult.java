package com.heritage.reportservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BulkReportResult {
    private String referenceId;
    private boolean success;
    private String failureReason; // null if success
}
