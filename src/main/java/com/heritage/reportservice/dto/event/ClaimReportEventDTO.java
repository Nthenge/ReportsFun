package com.heritage.reportservice.dto.event;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ClaimReportEventDTO {

    @JsonProperty("id")
    private Long externalId;

    @JsonProperty("policyId")
    private Long policyId;

    @JsonProperty("claimNumber")
    private String claimNumber;

    @JsonProperty("insuredName") // Matching the 'insuredName' from remote
    private String insuredName;

    @JsonProperty("productName") // Matching the 'productName' from remote
    private String productName;

    @JsonProperty("policyName") // Matching the 'policyName' from remote
    private String policyName;

    @JsonProperty("notificationDate")
    private LocalDateTime notificationDate;

    @JsonProperty("lossDate") // Usually 'lossDate' or 'dateOfLoss' in insurance APIs
    private LocalDateTime dateOfLoss;

}
