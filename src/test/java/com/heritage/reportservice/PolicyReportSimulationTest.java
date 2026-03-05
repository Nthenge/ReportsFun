package com.heritage.reportservice;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.io.IOException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PolicyReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(8081);
        wireMockServer.start();
        WireMock.configureFor("localhost", 8081);
    }

    @AfterAll
    static void stopWireMock() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @Test
    void testPolicyScenarios_Combined() throws Exception {
        // 1. SCENARIO: ACTIVE
        stubPolicyWithDates("H-ACT-101", "2026-01-01", "2026-12-31", null);
        String activePdf = downloadAndExtract("H-ACT-101");
        assertTrue(activePdf.contains("11 Months 30 Days"), "Active policy period should show months/days");;

        // 2. SCENARIO: EXPIRED
        stubPolicyWithDates("H-EXP-202", "2023-01-01", "2023-12-31", null);
        String expiredPdf = downloadAndExtract("H-EXP-202");
        assertTrue(expiredPdf.contains("STATUS: EXPIRED"), "Missing Expired status label");

        // 3. SCENARIO: CANCELLED
        stubPolicyWithDates("H-CAN-303", "2026-01-01", "2026-12-31", "2026-03-15");
        String cancelledPdf = downloadAndExtract("H-CAN-303");
        assertTrue(cancelledPdf.contains("STATUS: CANCELLED"), "Missing Cancelled status label");
        assertTrue(cancelledPdf.contains("2 Months"), "Period should reflect cancellation date gap");
    }

    private void stubPolicyWithDates(String polNo, String start, String end, String cancel) {
        String cancelField = (cancel != null) ? ",\"cancellationDate\":\"" + cancel + "\"" : "";
        String json = """
        {
            "policyNumber": "%s",
            "productName": "Motor Private",
            "registrationNumber": "KDU 633A",
            "sumInsured": 1500000,
            "totalPremium": 45000,
            "vehicleMake": "Toyota",
            "yearOfManufacture": "2021",
            "isValuationDone": true,
            "coverType": "COMPREHENSIVE",
            "startDate": "%s",
            "endDate": "%s"
            %s
        }
        """.formatted(polNo, start, end, cancelField);

        wireMockServer.stubFor(get(urlEqualTo("/api/v1/policies/" + polNo))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody(json)));
    }

    private String downloadAndExtract(String polNo) throws Exception {
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/policies-reports/" + polNo + "/download"))
                .andExpect(status().isOk())
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();

        // Save each policy report with its policy number in the filename
        java.nio.file.Path outputPath = java.nio.file.Paths.get("target/test-reports/policy-report-" + polNo + ".pdf");
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, pdfBytes);
        System.out.println("PDF saved to: " + outputPath.toAbsolutePath());

        String content = extractTextFromPdf(pdfBytes);

        // ADD THIS LINE TO DEBUG
        System.out.println("DEBUG PDF Content for " + polNo + ":\n" + content);

        return content;
    }

    private String extractTextFromPdf(byte[] content) throws IOException {
        try (PDDocument doc = PDDocument.load(content)) {
            return new PDFTextStripper().getText(doc);
        }
    }
}
