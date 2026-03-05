package com.heritage.reportservice.bulkTests;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.*;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class BulkPolicyReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().port(8081));
        wireMockServer.start();
        configureFor("localhost", 8081);
    }

    @BeforeEach
    void resetStubs() {
        wireMockServer.resetAll();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    // ── HELPER: updated to handle dynamic dates for status calculation ──
    private void stubPolicy(String policyNumber, String status) {
        // Logic to trigger the "EXPIRED" branch in PolicyReportServiceImpl
        String endDate = status.equals("EXPIRED") ? "2025-12-31" : "2026-12-31";

        String cancellationField = status.equals("CANCELLED")
                ? ",\"cancellationDate\": \"2026-02-01\""
                : "";

        wireMockServer.stubFor(get(urlEqualTo("/api/v1/policies/" + policyNumber))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                        {
                            "policyNumber": "%s",
                            "productName": "Motor Private",
                            "registrationNumber": "KBA 001A",
                            "sumInsured": 2000000,
                            "totalPremium": 50000,
                            "vehicleMake": "Toyota",
                            "yearOfManufacture": "2020",
                            "isValuationDone": true,
                            "coverType": "COMPREHENSIVE",
                            "startDate": "2025-01-01",
                            "endDate": "%s"
                            %s
                        }
                        """.formatted(policyNumber, endDate, cancellationField))));
    }

    // ── TEST 1: Small batch — sync path, expect immediate ZIP ─────────────
    @Test
    void testSmallBatch_SyncPath_ReturnsZipImmediately() throws Exception {
        // Stub 3 policies (under threshold of 5)
        stubPolicy("H-POL-001", "ACTIVE");
        stubPolicy("H-POL-002", "ACTIVE");
        stubPolicy("H-POL-003", "ACTIVE");

        String requestBody = """
                ["H-POL-001", "H-POL-002", "H-POL-003"]
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/bulk-reports/policies/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andReturn();

        // Extract and verify ZIP contents
        byte[] zipBytes = result.getResponse().getContentAsByteArray();
        Map<String, byte[]> pdfs = extractZip(zipBytes);

        // Save ZIP locally for inspection
        saveZip(zipBytes, "target/test-reports/bulk/small-batch-policies.zip");

        System.out.println("\n===== SMALL BATCH ZIP CONTENTS =====");
        pdfs.forEach((filename, bytes) -> {
            System.out.println("File: " + filename + " (" + bytes.length + " bytes)");
        });
        System.out.println("=====================================\n");

        // Assertions
        assertEquals(3, pdfs.size(), "ZIP should contain 3 PDFs");
        assertTrue(pdfs.containsKey("Policy_Report_H-POL-001.pdf"), "Missing H-POL-001");
        assertTrue(pdfs.containsKey("Policy_Report_H-POL-002.pdf"), "Missing H-POL-002");
        assertTrue(pdfs.containsKey("Policy_Report_H-POL-003.pdf"), "Missing H-POL-003");

        // Verify PDF content
        for (Map.Entry<String, byte[]> entry : pdfs.entrySet()) {
            String text = extractTextFromPdf(entry.getValue());
            System.out.println("--- " + entry.getKey() + " ---");
            System.out.println(text);
            assertTrue(text.contains("HERITAGE INSURANCE"), "Missing header in " + entry.getKey());
            assertTrue(text.contains("Motor Private"),      "Missing product in " + entry.getKey());
        }
    }

    // ── TEST 2: Large batch — async path, expect jobId response ───────────
    @Test
    void testLargeBatch_AsyncPath_ReturnsJobId() throws Exception {
        // Stub 7 policies (over threshold of 5)
        for (int i = 1; i <= 7; i++) {
            stubPolicy("H-POL-10" + i, "ACTIVE");
        }

        String requestBody = """
                ["H-POL-101","H-POL-102","H-POL-103","H-POL-104","H-POL-105","H-POL-106","H-POL-107"]
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/bulk-reports/policies/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isAccepted())           // 202 not 200
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        String response = result.getResponse().getContentAsString();
        System.out.println("\n===== ASYNC RESPONSE =====");
        System.out.println(response);
        System.out.println("==========================\n");

        // Verify jobId is in response
        assertTrue(response.contains("jobId"),       "Missing jobId in response");
        assertTrue(response.contains("PROCESSING"),  "Missing PROCESSING status");
        assertTrue(response.contains("statusUrl"),   "Missing statusUrl");
        assertTrue(response.contains("downloadUrl"), "Missing downloadUrl");
    }

    // ── TEST 3: Mixed policies — active, expired, cancelled ───────────────
    @Test
    void testSmallBatch_MixedStatuses() throws Exception {
        stubPolicy("H-ACT-001", "ACTIVE");
        stubPolicy("H-EXP-002", "EXPIRED");
        stubPolicy("H-CAN-003", "CANCELLED");

        String requestBody = """
                ["H-ACT-001", "H-EXP-002", "H-CAN-003"]
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/bulk-reports/policies/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();

        byte[] zipBytes = result.getResponse().getContentAsByteArray();
        Map<String, byte[]> pdfs = extractZip(zipBytes);

        saveZip(zipBytes, "target/test-reports/bulk/mixed-status-policies.zip");

        assertEquals(3, pdfs.size(), "Should have 3 PDFs");

        // Verify cancelled policy shows cancellation status
        String cancelledText = extractTextFromPdf(pdfs.get("Policy_Report_H-CAN-003.pdf"));
        System.out.println("--- Cancelled Policy ---");
        System.out.println(cancelledText);
        assertTrue(cancelledText.contains("CANCELLED"), "Should show CANCELLED status");

        // Verify expired policy
        String expiredText = extractTextFromPdf(pdfs.get("Policy_Report_H-EXP-002.pdf"));
        System.out.println("--- Expired Policy ---");
        System.out.println(expiredText);
        assertTrue(expiredText.contains("EXPIRED"), "Should show EXPIRED status");
    }

    // ── TEST 4: One policy fails — rest should still generate ─────────────
    @Test
    void testSmallBatch_OneFailsRestSucceed() throws Exception {
        stubPolicy("H-POL-GOOD-1", "ACTIVE");
        stubPolicy("H-POL-GOOD-2", "ACTIVE");

        // Stub a failing policy — returns 404
        wireMockServer.stubFor(get(urlEqualTo("/api/v1/policies/H-POL-BAD"))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withBody("Policy not found")));

        String requestBody = """
                ["H-POL-GOOD-1", "H-POL-BAD", "H-POL-GOOD-2"]
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/bulk-reports/policies/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();

        byte[] zipBytes = result.getResponse().getContentAsByteArray();
        Map<String, byte[]> pdfs = extractZip(zipBytes);

        saveZip(zipBytes, "target/test-reports/bulk/partial-success-policies.zip");

        System.out.println("\n===== PARTIAL SUCCESS =====");
        System.out.println("Generated: " + pdfs.size() + " out of 3");
        pdfs.keySet().forEach(System.out::println);
        System.out.println("===========================\n");

        // Only 2 should succeed — bad one is skipped
        assertEquals(2, pdfs.size(), "Should have 2 PDFs — bad one skipped");
        assertTrue(pdfs.containsKey("Policy_Report_H-POL-GOOD-1.pdf"));
        assertTrue(pdfs.containsKey("Policy_Report_H-POL-GOOD-2.pdf"));
        assertFalse(pdfs.containsKey("Policy_Report_H-POL-BAD.pdf"));
    }

    // ── HELPERS ───────────────────────────────────────────────────────────

    // Unzips all PDFs from a ZIP byte array into a map of filename -> bytes
    private Map<String, byte[]> extractZip(byte[] zipBytes) throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                files.put(entry.getName(), zis.readAllBytes());
                zis.closeEntry();
            }
        }
        return files;
    }

    private String extractTextFromPdf(byte[] pdfBytes) throws IOException {
        try (PDDocument doc = PDDocument.load(pdfBytes)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private void saveZip(byte[] zipBytes, String path) throws IOException {
        java.nio.file.Path outputPath = java.nio.file.Paths.get(path);
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, zipBytes);
        System.out.println("ZIP saved to: " + outputPath.toAbsolutePath());
    }
}
