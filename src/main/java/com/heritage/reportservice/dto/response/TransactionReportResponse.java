package com.heritage.reportservice.dto.response;

import com.heritage.reportservice.enums.TypeOfTransaction;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class TransactionReportResponse {
    private Long id;
    private String productName;
    private LocalDateTime transactionDate;
    private String endorsementNumber;
    private BigDecimal transactionAmount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
    private TypeOfTransaction typeOfTransaction;
}
