package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.Utils.BulkReportJobTracker;
import com.heritage.reportservice.dto.response.BaseApiResponse;
import com.heritage.reportservice.kafka.ReportEventProducer;
import com.heritage.reportservice.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
@Slf4j
@Service
@RequiredArgsConstructor
public class BulkReportServiceImpl implements BulkReportService {

    private final PolicyReportService      policyReportService;
    private final ClaimReportService       claimReportService;
    private final PaymentReportService     paymentReportService;
    private final TransactionReportService transactionReportService;
    private final DocumentReportService    documentReportService;
    private final CustomerReportService    customerReportService;
    private final ReportEventProducer eventProducer;
    private final BulkReportJobTracker jobTracker;

    private static final int SYNC_THRESHOLD = 5;

    @Override
    public Object processBulkPolicyReports(List<String> policyNumbers, String requestedBy) throws IOException {
        if (policyNumbers.size() <= SYNC_THRESHOLD) {
            return generateBulkPolicyReports(policyNumbers);
        }

        String jobId = eventProducer.publishBulkReports(policyNumbers, "POLICY", requestedBy);
        jobTracker.initJob(jobId, "POLICY", policyNumbers.size(), requestedBy);

        Map<String, String> jobData = buildJobMap(jobId, policyNumbers.size(), "POLICY");
        return new BaseApiResponse<>(1, "Bulk processing started", jobData);
    }

    @Override
    public Object processBulkClaimReports(List<Long> claimIds, String requestedBy) throws IOException {
        if (claimIds.size() <= SYNC_THRESHOLD) {
            log.info("Claim bulk — sync path ({} reports)", claimIds.size());
            return generateBulkClaimReports(claimIds);
        }

        log.info("Claim bulk — async path ({} reports)", claimIds.size());
        List<String> ids = claimIds.stream().map(String::valueOf).collect(Collectors.toList());
        String jobId = eventProducer.publishBulkReports(ids, "CLAIM", requestedBy);
        jobTracker.initJob(jobId, "CLAIM", claimIds.size(), requestedBy);
        return buildJobResponse(jobId, claimIds.size(), "CLAIM");
    }

    @Override
    public Object processBulkPaymentReports(List<String> policyNumbers, String requestedBy) throws IOException {
        if (policyNumbers.size() <= SYNC_THRESHOLD) {
            log.info("Payment bulk — sync path ({} reports)", policyNumbers.size());
            return generateBulkPaymentReports(policyNumbers);
        }

        log.info("Payment bulk — async path ({} reports)", policyNumbers.size());
        String jobId = eventProducer.publishBulkReports(policyNumbers, "PAYMENT", requestedBy);
        jobTracker.initJob(jobId, "PAYMENT", policyNumbers.size(), requestedBy);
        return buildJobResponse(jobId, policyNumbers.size(), "PAYMENT");
    }

    @Override
    public Object processBulkTransactionReports(List<String> endorsementNumbers, String requestedBy) throws IOException {
        if (endorsementNumbers.size() <= SYNC_THRESHOLD) {
            log.info("Transaction bulk — sync path ({} reports)", endorsementNumbers.size());
            return generateBulkTransactionReports(endorsementNumbers);
        }

        log.info("Transaction bulk — async path ({} reports)", endorsementNumbers.size());
        String jobId = eventProducer.publishBulkReports(endorsementNumbers, "TRANSACTION", requestedBy);
        jobTracker.initJob(jobId, "TRANSACTION", endorsementNumbers.size(), requestedBy);
        return buildJobResponse(jobId, endorsementNumbers.size(), "TRANSACTION");
    }

    @Override
    public Object processBulkDocumentReports(List<Long> quoteIds, String requestedBy) throws IOException {
        if (quoteIds.size() <= SYNC_THRESHOLD) {
            log.info("Document bulk — sync path ({} reports)", quoteIds.size());
            return generateBulkDocumentReports(quoteIds);
        }

        log.info("Document bulk — async path ({} reports)", quoteIds.size());
        List<String> ids = quoteIds.stream().map(String::valueOf).collect(Collectors.toList());
        String jobId = eventProducer.publishBulkReports(ids, "DOCUMENT", requestedBy);
        jobTracker.initJob(jobId, "DOCUMENT", quoteIds.size(), requestedBy);
        return buildJobResponse(jobId, quoteIds.size(), "DOCUMENT");
    }

    @Override
    public Object processBulkCustomerReports(List<String> emails, String requestedBy) throws IOException {
        if (emails.size() <= SYNC_THRESHOLD) {
            log.info("Customer bulk — sync path ({} reports)", emails.size());
            return generateBulkCustomerReports(emails);
        }

        log.info("Customer bulk — async path ({} reports)", emails.size());
        String jobId = eventProducer.publishBulkReports(emails, "CUSTOMER", requestedBy);
        jobTracker.initJob(jobId, "CUSTOMER", emails.size(), requestedBy);
        return buildJobResponse(jobId, emails.size(), "CUSTOMER");
    }

    // ── EXISTING SYNC METHODS (unchanged) ─────────────────────────────────

    @Override
    public byte[] generateBulkPolicyReports(List<String> policyNumbers) throws IOException {
        log.info("Generating bulk policy reports for {} policies", policyNumbers.size());
        Map<String, byte[]> reports = new LinkedHashMap<>();
        for (String policyNumber : policyNumbers) {
            try {
                reports.put("Policy_Report_" + policyNumber + ".pdf",
                        policyReportService.generatePolicyPdf(policyNumber));
            } catch (Exception e) {
                log.error("Failed to generate policy report for {}: {}", policyNumber, e.getMessage());
            }
        }
        return zipReports(reports);
    }

    @Override
    public byte[] generateBulkClaimReports(List<Long> claimIds) throws IOException {
        log.info("Generating bulk claim reports for {} claims", claimIds.size());
        Map<String, byte[]> reports = new LinkedHashMap<>();
        for (Long claimId : claimIds) {
            try {
                reports.put("Claim_Report_" + claimId + ".pdf",
                        claimReportService.generateClaimPdf(claimId));
            } catch (Exception e) {
                log.error("Failed to generate claim report for {}: {}", claimId, e.getMessage());
            }
        }
        return zipReports(reports);
    }

    @Override
    public byte[] generateBulkPaymentReports(List<String> policyNumbers) throws IOException {
        log.info("Generating bulk payment reports for {} policies", policyNumbers.size());
        Map<String, byte[]> reports = new LinkedHashMap<>();
        for (String policyNumber : policyNumbers) {
            try {
                reports.put("Payment_Report_" + policyNumber + ".pdf",
                        paymentReportService.generatePaymentPdf(policyNumber));
            } catch (Exception e) {
                log.error("Failed to generate payment report for {}: {}", policyNumber, e.getMessage());
            }
        }
        return zipReports(reports);
    }

    @Override
    public byte[] generateBulkTransactionReports(List<String> endorsementNumbers) throws IOException {
        log.info("Generating bulk transaction reports for {} endorsements", endorsementNumbers.size());
        Map<String, byte[]> reports = new LinkedHashMap<>();
        for (String endorsementNumber : endorsementNumbers) {
            try {
                reports.put("Transaction_Report_" + endorsementNumber + ".pdf",
                        transactionReportService.generateTransactionPdf(endorsementNumber));
            } catch (Exception e) {
                log.error("Failed to generate transaction report for {}: {}", endorsementNumber, e.getMessage());
            }
        }
        return zipReports(reports);
    }

    @Override
    public byte[] generateBulkDocumentReports(List<Long> quoteIds) throws IOException {
        log.info("Generating bulk document reports for {} quotes", quoteIds.size());
        Map<String, byte[]> reports = new LinkedHashMap<>();
        for (Long quoteId : quoteIds) {
            try {
                reports.put("Document_Report_Quote_" + quoteId + ".pdf",
                        documentReportService.generateDocumentSummaryPdf(quoteId));
            } catch (Exception e) {
                log.error("Failed to generate document report for quote {}: {}", quoteId, e.getMessage());
            }
        }
        return zipReports(reports);
    }

    @Override
    public byte[] generateBulkCustomerReports(List<String> emails) throws IOException {
        log.info("Generating bulk customer reports for {} customers", emails.size());
        Map<String, byte[]> reports = new LinkedHashMap<>();
        for (String email : emails) {
            try {
                reports.put("Customer_Report_" + email + ".pdf",
                        customerReportService.generateCustomerPdf(email));
            } catch (Exception e) {
                log.error("Failed to generate customer report for {}: {}", email, e.getMessage());
            }
        }
        return zipReports(reports);
    }

    private Map<String, String> buildJobResponse(String jobId, int count, String reportType) {
        return Map.of(
                "jobId",       jobId,
                "status",      "PROCESSING",
                "reportType",  reportType,
                "message",     "Generating " + count + " " + reportType + " reports in background",
                "statusUrl",   "/api/v1/bulk-reports/status/" + jobId,
                "downloadUrl", "/api/v1/bulk-reports/" + jobId + "/download"
        );
    }

    private Map<String, String> buildJobMap(String jobId, int count, String reportType) {
        return Map.of(
                "jobId",       jobId,
                "status",      "PROCESSING",
                "statusUrl",   "/api/v1/bulk-reports/status/" + jobId,
                "downloadUrl", "/api/v1/bulk-reports/" + jobId + "/download"
        );
    }

    private byte[] zipReports(Map<String, byte[]> reports) throws IOException {
        if (reports.isEmpty()) {
            throw new RuntimeException("No reports were successfully generated.");
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (Map.Entry<String, byte[]> entry : reports.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(entry.getKey());
                zos.putNextEntry(zipEntry);
                zos.write(entry.getValue());
                zos.closeEntry();
            }
            zos.finish();
            return baos.toByteArray();
        }
    }
}
