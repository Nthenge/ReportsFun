package com.heritage.reportservice.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ClaimReportResponse {
    private Long id;
    private Long policyId;
    private String insuredName;
    private String claimNumber;
    private String productName;
    private String policyName;
    private LocalDateTime notificationDate;
    private LocalDateTime dateOfLoss;
}
