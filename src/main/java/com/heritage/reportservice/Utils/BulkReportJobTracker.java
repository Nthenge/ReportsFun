package com.heritage.reportservice.Utils;


import com.heritage.reportservice.dto.request.BulkReportJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Component
public class BulkReportJobTracker {

    private final Map<String, BulkReportJob> jobs = new ConcurrentHashMap<>();

    private final Map<String, Map<String, byte[]>> jobReports = new ConcurrentHashMap<>();

    public void initJob(String jobId, String reportType, int total, String requestedBy) {
        BulkReportJob job = BulkReportJob.builder()
                .jobId(jobId)
                .reportType(reportType)
                .totalRequested(total)
                .totalCompleted(0)
                .totalFailed(0)
                .status("PROCESSING")
                .requestedBy(requestedBy)
                .startedAt(LocalDateTime.now())
                .build();

        jobs.put(jobId, job);
        jobReports.put(jobId, new ConcurrentHashMap<>());
        log.info("Job initialized: {} for {} {} reports", jobId, total, reportType);
    }

    public void markSuccess(String jobId, String referenceId, byte[] pdf) {
        BulkReportJob job = jobs.get(jobId);
        if (job == null) return;

        String filename = job.getReportType() + "_Report_" + referenceId + ".pdf";
        jobReports.get(jobId).put(filename, pdf);

        job.setTotalCompleted(job.getTotalCompleted() + 1);
        checkAndFinalizeJob(job);
    }

    public void markFailed(String jobId, String referenceId, String reason) {
        BulkReportJob job = jobs.get(jobId);
        if (job == null) return;

        job.setTotalFailed(job.getTotalFailed() + 1);
        log.warn("Report failed for jobId={}, ref={}, reason={}", jobId, referenceId, reason);
        checkAndFinalizeJob(job);
    }

    private void checkAndFinalizeJob(BulkReportJob job) {
        int processed = job.getTotalCompleted() + job.getTotalFailed();

        if (processed >= job.getTotalRequested()) {
            if (job.getTotalFailed() == 0) {
                job.setStatus("COMPLETED");
            } else if (job.getTotalCompleted() == 0) {
                job.setStatus("FAILED");
            } else {
                job.setStatus("PARTIAL"); // some succeeded, some failed
            }
            job.setCompletedAt(LocalDateTime.now());
            log.info("Job {} finalized with status: {}", job.getJobId(), job.getStatus());
        }
    }

    public BulkReportJob getJob(String jobId) {
        BulkReportJob job = jobs.get(jobId);
        if (job == null) {
            throw new RuntimeException("Job not found: " + jobId);
        }
        return job;
    }

    public byte[] getZippedReports(String jobId) throws IOException {
        Map<String, byte[]> reports = jobReports.get(jobId);

        if (reports == null || reports.isEmpty()) {
            throw new RuntimeException("No reports found for job: " + jobId);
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
