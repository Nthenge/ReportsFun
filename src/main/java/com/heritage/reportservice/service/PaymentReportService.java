package com.heritage.reportservice.service;

import com.heritage.reportservice.dto.response.PaymentReportResponse;

import java.util.List;


public interface PaymentReportService {

    byte[] generatePaymentPdf(String policyNumber);

}
