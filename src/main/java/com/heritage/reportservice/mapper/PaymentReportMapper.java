package com.heritage.reportservice.mapper;

import com.heritage.reportservice.dto.event.PaymentReportEventDTO;
import com.heritage.reportservice.dto.response.PaymentReportResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;


@Component
@Slf4j
public class PaymentReportMapper {

    public PaymentReportResponse toResponse(PaymentReportEventDTO event) {
        if (event == null) return null;

        // Check if remote math matches (Gross - Paid)
        BigDecimal calculatedBalance = event.getGrossPremiumPayable().subtract(event.getPaymentAmount());
        if (event.getBalance() != null && event.getBalance().compareTo(calculatedBalance) != 0) {
            log.warn("Balance mismatch for Policy {}: Remote says {}, Math says {}",
                    event.getPolicyNumber(), event.getBalance(), calculatedBalance);
        }

        // Use the remote balance, but fall back to our calculation if remote is null
        BigDecimal finalBalance = (event.getBalance() != null) ? event.getBalance() : calculatedBalance;

        return PaymentReportResponse.builder()
                .id(event.getExternalId())
                .policyNumber(event.getPolicyNumber())
                .grossPremiumPayable(formatCurrency(event.getGrossPremiumPayable()))
                .paymentAmount(formatCurrency(event.getPaymentAmount()))
                .balance(formatCurrency(finalBalance))
                .modeOfPayment(event.getModeOfPayment())
                // Use a more robust boolean check
                .paymentStatus("SUCCESS".equalsIgnoreCase(event.getPaymentStatus()) ||
                        "true".equalsIgnoreCase(event.getPaymentStatus()))
                .build();
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "KES 0.00";
        return String.format("KES %,.2f", amount);
    }

}
