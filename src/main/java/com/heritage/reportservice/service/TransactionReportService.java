package com.heritage.reportservice.service;

import com.heritage.reportservice.dto.response.TransactionReportResponse;

import java.util.List;

public interface TransactionReportService {

    byte[] generateTransactionPdf(String endorsementNumber);

}
