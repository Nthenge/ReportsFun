package com.heritage.reportservice.service;

import com.heritage.reportservice.dto.response.CustomerReportResponse;

import java.util.List;


public interface CustomerReportService {

    byte[] generateCustomerPdf(String email);
}
