package com.heritage.reportservice.dto.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PolicyReportEventDTO {

    @JsonProperty("id")
    private Long externalId;

    @JsonProperty("productName")
    private String productName;

    @JsonProperty("policyNumber")
    private String policyNumber;

    @JsonProperty("registrationNumber")
    private String registrationNumber;

    @JsonProperty("sumInsured")
    private BigDecimal sumInsured;

    @JsonProperty("totalPremium")
    private BigDecimal grossPremium;

    @JsonProperty("vehicleMake")
    private String vehicleMake;

    @JsonProperty("yearOfManufacture") // 'yom' mapping
    private String yom;

    @JsonProperty("isValuationDone")
    private boolean valuation;

    @JsonProperty("coverType")
    private String coverType;

    @JsonProperty("startDate")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonProperty("endDate")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    @JsonProperty("cancellationDate")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate cancellationDate;

    private BigDecimal policyPeriod;
}
