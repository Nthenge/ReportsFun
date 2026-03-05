package com.heritage.reportservice.mapper;

import com.heritage.reportservice.dto.event.TransactionEventDTO;
import com.heritage.reportservice.dto.response.TransactionReportResponse;
import com.heritage.reportservice.enums.TypeOfTransaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Slf4j
public class TransactionReportMapper {

    public TransactionReportResponse toResponse(TransactionEventDTO event) {
        if (event == null) return null;

        TypeOfTransaction type = mapType(event.getTypeOfTransaction());

        BigDecimal finalAmount = event.getTransactionAmount();
        if (type == TypeOfTransaction.CANCELLATION &&
                finalAmount != null && finalAmount.compareTo(BigDecimal.ZERO) > 0) {
            finalAmount = finalAmount.negate();
        }

        return TransactionReportResponse.builder()
                .id(event.getExternalId())
                .productName(event.getProductName())
                .transactionDate(event.getTransactionDate())
                .endorsementNumber(event.getEndorsementNumber())
                .transactionAmount(finalAmount) // Already processed
                .startDate(event.getStartDate())
                .endDate(event.getEndDate())
                .status(event.getStatus())
                .typeOfTransaction(type)
                .build();
    }

    private TypeOfTransaction mapType(String typeStr) {
        if (typeStr == null) return null;
        try {
            return TypeOfTransaction.valueOf(typeStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown transaction type received from core: {}", typeStr);
            return null;
        }
    }
}
