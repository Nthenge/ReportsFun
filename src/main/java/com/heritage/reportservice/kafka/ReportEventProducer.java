package com.heritage.reportservice.kafka;

import com.heritage.reportservice.dto.request.ReportRequestEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportEventProducer {

    private final KafkaTemplate<String, ReportRequestEvent> kafkaTemplate;

    private static final String TOPIC = "report.requested";

    public String publishBulkReports(List<String> referenceIds, String reportType, String requestedBy) {
        String jobId = "BULK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        log.info("Starting bulk publish for jobId: {} | type: {} | total: {}",
                jobId, reportType, referenceIds.size());

        for (String referenceId : referenceIds) {
            ReportRequestEvent event = ReportRequestEvent.builder()
                    .jobId(jobId)
                    .reportType(reportType)
                    .referenceId(referenceId)
                    .totalInJob(referenceIds.size())
                    .requestedBy(requestedBy)
                    .requestedAt(LocalDateTime.now())
                    .build();

            CompletableFuture<SendResult<String, ReportRequestEvent>> future =
                    kafkaTemplate.send(TOPIC, referenceId, event);

            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    log.info("Published {} report | ref: {} | jobId: {} | partition: {} | offset: {}",
                            reportType,
                            referenceId,
                            jobId,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                } else {
                    log.error("Failed to publish {} report | ref: {} | jobId: {} | reason: {}",
                            reportType,
                            referenceId,
                            jobId,
                            ex.getMessage());
                }
            });
        }

        return jobId;
    }
}