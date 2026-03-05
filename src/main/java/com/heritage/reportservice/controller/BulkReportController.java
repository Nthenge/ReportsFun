package com.heritage.reportservice.controller;

import com.heritage.reportservice.Utils.BulkReportJobTracker;
import com.heritage.reportservice.dto.request.BulkReportJob;
import com.heritage.reportservice.dto.response.BaseApiResponse; // Assuming this package
import com.heritage.reportservice.security.SecurityUtils;
import com.heritage.reportservice.service.BulkReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/bulk-reports")
@RequiredArgsConstructor
public class BulkReportController {

    private final BulkReportService    bulkReportService;
    private final BulkReportJobTracker jobTracker;
    private final SecurityUtils        securityUtils;

    @PostMapping("/policies/download")
    public ResponseEntity<?> bulkPolicyReports(@RequestBody List<String> policyNumbers) throws IOException {
        Object result = bulkReportService.processBulkPolicyReports(policyNumbers, securityUtils.getCurrentUser());
        return buildUniformResponse(result, "Bulk_Policies_" + LocalDate.now() + ".zip");
    }

    @PostMapping("/claims/download")
    public ResponseEntity<?> bulkClaimReports(@RequestBody List<Long> claimIds) throws IOException {
        Object result = bulkReportService.processBulkClaimReports(claimIds, securityUtils.getCurrentUser());
        return buildUniformResponse(result, "Bulk_Claims_" + LocalDate.now() + ".zip");
    }

    @PostMapping("/payments/download")
    public ResponseEntity<?> bulkPaymentReports(@RequestBody List<String> policyNumbers) throws IOException {
        Object result = bulkReportService.processBulkPaymentReports(policyNumbers, securityUtils.getCurrentUser());
        return buildUniformResponse(result, "Bulk_Payments_" + LocalDate.now() + ".zip");
    }

    @PostMapping("/transactions/download")
    public ResponseEntity<?> bulkTransactionReports(@RequestBody List<String> endorsementNumbers) throws IOException {
        Object result = bulkReportService.processBulkTransactionReports(endorsementNumbers, securityUtils.getCurrentUser());
        return buildUniformResponse(result, "Bulk_Transactions_" + LocalDate.now() + ".zip");
    }

    @PostMapping("/documents/download")
    public ResponseEntity<?> bulkDocumentReports(@RequestBody List<Long> quoteIds) throws IOException {
        Object result = bulkReportService.processBulkDocumentReports(quoteIds, securityUtils.getCurrentUser());
        return buildUniformResponse(result, "Bulk_Documents_" + LocalDate.now() + ".zip");
    }

    @PostMapping("/customers/download")
    public ResponseEntity<?> bulkCustomerReports(@RequestBody List<String> emails) throws IOException {
        Object result = bulkReportService.processBulkCustomerReports(emails, securityUtils.getCurrentUser());
        return buildUniformResponse(result, "Bulk_Customers_" + LocalDate.now() + ".zip");
    }

    @GetMapping("/status/{jobId}")
    public ResponseEntity<BaseApiResponse<BulkReportJob>> checkJobStatus(@PathVariable String jobId) {
        BulkReportJob job = jobTracker.getJob(jobId);
        return ResponseEntity.ok(new BaseApiResponse<>(1, "Job status retrieved", job));
    }

    @GetMapping("/{jobId}/download")
    public ResponseEntity<?> downloadCompletedJob(@PathVariable String jobId) throws IOException {
        BulkReportJob job = jobTracker.getJob(jobId);

        if ("PROCESSING".equals(job.getStatus())) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(new BaseApiResponse<>(1, "Processing", Map.of(
                    "jobId", jobId,
                    "completed", job.getTotalCompleted(),
                    "total", job.getTotalRequested()
            )));
        }

        if ("FAILED".equals(job.getStatus())) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new BaseApiResponse<>(0, "All reports failed to generate", null));
        }

        byte[] zip = jobTracker.getZippedReports(jobId);
        String filename = "Bulk_" + job.getReportType() + "_Reports_" + LocalDate.now() + ".zip";

        return handleBinaryDownload(zip, filename);
    }

    private ResponseEntity<?> buildUniformResponse(Object result, String filename) {
        if (result instanceof BaseApiResponse<?> response) {

            if (response.getStatus() == 1 && response.getData() instanceof byte[] bytes) {
                return handleBinaryDownload(bytes, filename);
            }

            if (response.getStatus() == 1) {
                return ResponseEntity.accepted().body(response);
            }

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }

        if (result instanceof byte[]) {
            return handleBinaryDownload((byte[]) result, filename);
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
    }

    private ResponseEntity<byte[]> handleBinaryDownload(byte[] data, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/zip"))
                .contentLength(data.length)
                .body(data);
    }
}