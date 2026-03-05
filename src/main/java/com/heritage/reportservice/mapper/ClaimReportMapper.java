package com.heritage.reportservice.mapper;

import com.heritage.reportservice.dto.event.ClaimReportEventDTO;
import com.heritage.reportservice.dto.response.ClaimReportResponse;
import org.springframework.stereotype.Component;

@Component
public class ClaimReportMapper {
    public ClaimReportResponse toResponse(ClaimReportEventDTO event) {
        if (event == null) return null;
        return ClaimReportResponse.builder()
                .id(event.getExternalId())
                .policyId(event.getPolicyId())
                .claimNumber(event.getClaimNumber())
                .insuredName(event.getInsuredName())
                .productName(event.getProductName())
                .policyName(event.getPolicyName())
                .notificationDate(event.getNotificationDate())
                .dateOfLoss(event.getDateOfLoss())
                .build();
    }
}