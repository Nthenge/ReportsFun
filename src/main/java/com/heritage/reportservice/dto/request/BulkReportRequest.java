package com.heritage.reportservice.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BulkReportRequest {

    private List<String> policyNumbers;      // for policy + payment bulk
    private List<Long> claimIds;
    private List<String> endorsementNumbers; // for transaction bulk
    private List<Long> quoteIds;
    private List<String> customerEmails;

}
