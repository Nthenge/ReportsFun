package com.heritage.reportservice.service;

import com.heritage.reportservice.dto.response.ClaimReportResponse;

public interface ClaimReportService {

    byte[] generateClaimPdf(Long id);

}
