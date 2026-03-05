package com.heritage.reportservice.dto.externalDTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class QuotationDTO {

    private Long id;
    private Long customerId; // The "Joining Key"
    private BigDecimal totalAmount;
    private String productType;
    private LocalDateTime createdAt;

}
