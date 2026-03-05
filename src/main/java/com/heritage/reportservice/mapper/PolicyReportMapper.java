package com.heritage.reportservice.mapper;

import com.heritage.reportservice.dto.event.PolicyReportEventDTO;
import com.heritage.reportservice.dto.response.PolicyReportResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
public class PolicyReportMapper {

    public PolicyReportResponse toResponse(PolicyReportEventDTO event) {
        if (event == null) return null;

        BigDecimal calculatedPeriod = calculatePeriod(event);

        return PolicyReportResponse.builder()
                .id(event.getExternalId())
                .productName(event.getProductName())
                .policyNumber(event.getPolicyNumber())
                .registrationNumber(event.getRegistrationNumber())
                .sumInsured(event.getSumInsured())
                .endDate(event.getEndDate())
                .startDate(event.getStartDate())
                .grossPremium(event.getGrossPremium())
                .vehicleMake(event.getVehicleMake())
                .yom(event.getYom())
                .cancellationDate(event.getCancellationDate())
                .valuation(event.isValuation())
                .coverType(event.getCoverType())
                .policyPeriod(calculatedPeriod)
                .build();
    }

    private BigDecimal calculatePeriod(PolicyReportEventDTO event) {
        LocalDate start = event.getStartDate();

        LocalDate end = (event.getCancellationDate() != null)
                ? event.getCancellationDate()
                : event.getEndDate();

        if (start == null || end == null) return BigDecimal.ZERO;

        long months = ChronoUnit.MONTHS.between(start, end);
        return BigDecimal.valueOf(Math.max(months, 1));
    }
}
