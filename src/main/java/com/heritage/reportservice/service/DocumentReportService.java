package com.heritage.reportservice.service;

import com.heritage.reportservice.dto.response.DocumentReportResponse;

import java.util.List;

public interface DocumentReportService {

    byte[] generateDocumentSummaryPdf(Long quoteId);
}
