package com.heritage.reportservice.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class PolicyReportResponse {

    private Long id;
    private String productName;
    private String policyNumber;
    private String registrationNumber;
    private BigDecimal sumInsured;
    private BigDecimal grossPremium;
    private String vehicleMake;
    private String yom; // yom for Year Of Manufacture
    private boolean valuation;
    private String coverType;
    private BigDecimal policyPeriod;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate cancellationDate;

}
