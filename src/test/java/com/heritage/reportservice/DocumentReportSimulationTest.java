package com.heritage.reportservice;

import com.github.tomakehurst.wiremock.WireMockServer;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class DocumentReportSimulationTest {

    @Autowired
    private MockMvc mockMvc;

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(8081);
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @Test
    void testFullDocumentReportDownloadSimulation() throws Exception {
        Long quoteId = 550L;

        wireMockServer.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/api/v1/documents/quote/" + quoteId))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                    [
                        {
                            "id": 1001,
                            "quoteId": 550,
                            "documentType": "ID_CARD",
                            "purpose": "Identification",
                            "status": "VERIFIED",
                            "createdOn": "2026-02-27T10:00:00",
                            "updatedOn": "2026-02-27T10:30:00"
                        },
                        {
                            "id": 1002,
                            "quoteId": 550,
                            "documentType": "LOGBOOK",
                            "purpose": "Ownership",
                            "status": "PENDING",
                            "createdOn": "2026-02-27T11:00:00",
                            "updatedOn": "2026-02-27T11:15:00"
                        }
                    ]
                """)));

        MvcResult result = mockMvc.perform(get("/api/v1/documents-reports/download/" + quoteId))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();

        java.nio.file.Path outputPath = java.nio.file.Paths.get("target/test-reports/document-report.pdf");
        java.nio.file.Files.createDirectories(outputPath.getParent());
        java.nio.file.Files.write(outputPath, pdfBytes);
        System.out.println("PDF saved to: " + outputPath.toAbsolutePath());

        File file = new File("target/Document_Report_" + quoteId + ".pdf");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(pdfBytes);
        }

        String pdfText = extractTextFromPdf(pdfBytes);
        System.out.println("--- EXTRACTED PDF TEXT ---");
        System.out.println(pdfText);

        // Assertions
        assertTrue(pdfText.contains("ID_CARD"), "Type ID_CARD missing");
        assertTrue(pdfText.contains("LOGBOOK"), "Type LOGBOOK missing");
        assertTrue(pdfText.contains("VERIFIED"), "Status VERIFIED missing");

        // With corrected column widths, these should now stay as single words
        assertTrue(pdfText.contains("Identification"), "Purpose Identification missing");
        assertTrue(pdfText.contains("Ownership"), "Purpose Ownership missing");

        // Date check (MMM dd, yyyy)
        assertTrue(pdfText.contains("Feb 27, 2026"), "Report date missing");
    }

    private String extractTextFromPdf(byte[] content) throws IOException {
        try (PDDocument doc = PDDocument.load(content)) {
            return new PDFTextStripper().getText(doc);
        }
    }
}