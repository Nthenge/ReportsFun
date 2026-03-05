package com.heritage.reportservice.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentReportResponse {
    private Long id;
    private String policyNumber;
    private String grossPremiumPayable; // e.g., "KES 50,000"
    private String paymentAmount;
    private String modeOfPayment;
    private Boolean paymentStatus;
    private String balance;
}
