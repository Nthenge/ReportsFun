package com.heritage.reportservice.dto.event;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentReportEventDTO {

    @JsonProperty("id")
    private Long externalId;
    private String policyNumber;
    private BigDecimal grossPremiumPayable;
    private BigDecimal paymentAmount;
    private BigDecimal balance;
    private String modeOfPayment;
    private String paymentStatus;

}