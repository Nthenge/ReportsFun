package com.heritage.reportservice.service;

import java.io.IOException;
import java.util.List;

public interface BulkReportService {

    byte[] generateBulkPolicyReports(List<String> policyNumbers) throws IOException;
    byte[] generateBulkClaimReports(List<Long> claimIds) throws IOException;
    byte[] generateBulkPaymentReports(List<String> policyNumbers) throws IOException;
    byte[] generateBulkTransactionReports(List<String> endorsementNumbers) throws IOException;
    byte[] generateBulkDocumentReports(List<Long> quoteIds) throws IOException;
    byte[] generateBulkCustomerReports(List<String> emails) throws IOException;

    Object processBulkPolicyReports(List<String> policyNumbers, String requestedBy) throws IOException;
    Object processBulkClaimReports(List<Long> claimIds, String requestedBy) throws IOException;
    Object processBulkPaymentReports(List<String> policyNumbers, String requestedBy) throws IOException;
    Object processBulkTransactionReports(List<String> endorsementNumbers, String requestedBy) throws IOException;
    Object processBulkDocumentReports(List<Long> quoteIds, String requestedBy) throws IOException;
    Object processBulkCustomerReports(List<String> emails, String requestedBy) throws IOException;
}
