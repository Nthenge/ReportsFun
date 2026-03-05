package com.heritage.reportservice.dto.event;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TransactionEventDTO {

    @JsonProperty("id")
    private Long externalId;
    private String productName;
    private LocalDateTime transactionDate;
    private String endorsementNumber;
    private BigDecimal transactionAmount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String status;
    private String typeOfTransaction;

}
