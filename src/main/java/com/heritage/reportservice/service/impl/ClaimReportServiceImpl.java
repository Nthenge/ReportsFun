package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.client.QuotationServiceClient;
import com.heritage.reportservice.dto.event.ClaimReportEventDTO;
import com.heritage.reportservice.dto.response.ClaimReportResponse;
import com.heritage.reportservice.mapper.ClaimReportMapper;
import com.heritage.reportservice.service.ClaimReportService;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimReportServiceImpl implements ClaimReportService {

    private final QuotationServiceClient quotationServiceClient;
    private final ClaimReportMapper mapper;

    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private static final Color HERITAGE_RED        = new Color(180, 0, 35);
    private static final Color HERITAGE_DARK       = new Color(30, 30, 30);
    private static final Color HERITAGE_GREY       = new Color(100, 100, 100);
    private static final Color HERITAGE_LIGHT_GREY = new Color(245, 245, 245);
    private static final Color HERITAGE_WHITE      = Color.WHITE;

    public ClaimReportResponse getClaimById(Long id) {
        ClaimReportEventDTO data = quotationServiceClient.fetchClaimById(id);
        return mapper.toResponse(data);
    }

    @Override
    public byte[] generateClaimPdf(Long id) {
        ClaimReportResponse data = getClaimById(id);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    22, HERITAGE_WHITE);
            Font subFont     = FontFactory.getFont(FontFactory.HELVETICA,         10, HERITAGE_WHITE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    12, HERITAGE_RED);
            Font labelFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    10, HERITAGE_GREY);
            Font valueFont   = FontFactory.getFont(FontFactory.HELVETICA,         10, HERITAGE_DARK);
            Font footerFont  = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE,  9, HERITAGE_GREY);

            PdfPTable headerTable = new PdfPTable(1);
            headerTable.setWidthPercentage(100);
            headerTable.setSpacingAfter(12f);

            PdfPCell headerCell = new PdfPCell();
            headerCell.setBackgroundColor(HERITAGE_RED);
            headerCell.setPadding(16);
            headerCell.setBorder(Rectangle.NO_BORDER);
            headerCell.addElement(new Paragraph("HERITAGE INSURANCE", titleFont));
            headerCell.addElement(new Paragraph("Heritage Insurance Company Ltd  |  Claim Report", subFont));
            headerTable.addCell(headerCell);
            document.add(headerTable);

            String claimRef  = data.getClaimNumber() != null ? data.getClaimNumber() : "N/A";
            String generated = java.time.LocalDateTime.now().format(formatter);

            addField(document, "Claim Reference:", claimRef,  labelFont, valueFont);
            addField(document, "Generated On:",   generated,  labelFont, valueFont);
            document.add(new Paragraph(" "));

            document.add(redDivider());
            document.add(new Paragraph(" "));

            document.add(sectionHeader("Insured Information", sectionFont));

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{2f, 3f});
            infoTable.setSpacingAfter(10f);

            addRow(infoTable, "Insured Name",  data.getInsuredName(),  labelFont, valueFont, true);
            addRow(infoTable, "Product",       data.getProductName(),  labelFont, valueFont, false);
            addRow(infoTable, "Policy Name",   data.getPolicyName(),   labelFont, valueFont, true);
            addRow(infoTable, "Policy Ref",    String.valueOf(data.getPolicyId()), labelFont, valueFont, false);
            document.add(infoTable);

            document.add(sectionHeader("Incident Details", sectionFont));

            String lossDate   = data.getDateOfLoss()        != null ? data.getDateOfLoss().format(formatter)        : "N/A";
            String notifyDate = data.getNotificationDate()  != null ? data.getNotificationDate().format(formatter)  : "N/A";

            PdfPTable incidentTable = new PdfPTable(2);
            incidentTable.setWidthPercentage(100);
            incidentTable.setWidths(new float[]{2f, 3f});
            incidentTable.setSpacingAfter(10f);

            addRow(incidentTable, "Date of Loss",    lossDate,   labelFont, valueFont, true);
            addRow(incidentTable, "Date Reported",   notifyDate, labelFont, valueFont, false);
            document.add(incidentTable);

            document.add(new Paragraph(" "));
            document.add(redDivider());
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph("Thank you for choosing Heritage Insurance.", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("Error generating PDF for Claim ID {}: {}", id, e.getMessage());
            throw new RuntimeException("Failed to generate PDF report");
        }
    }

    private PdfPTable redDivider() {
        PdfPTable divider = new PdfPTable(1);
        divider.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(HERITAGE_RED);
        cell.setFixedHeight(3f);
        cell.setBorder(Rectangle.NO_BORDER);
        divider.addCell(cell);
        return divider;
    }

    private Paragraph sectionHeader(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(6f);
        p.setSpacingAfter(6f);
        return p;
    }

    private void addField(Document doc, String label, String value, Font labelFont, Font valueFont) throws DocumentException {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label + " ", labelFont));
        p.add(new Chunk(value,       valueFont));
        p.setSpacingAfter(3f);
        doc.add(p);
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont, boolean shaded) {
        Color bg = shaded ? HERITAGE_LIGHT_GREY : HERITAGE_WHITE;

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(bg);
        labelCell.setPadding(6);
        labelCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "N/A", valueFont));
        valueCell.setBackgroundColor(bg);
        valueCell.setPadding(6);
        valueCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(valueCell);
    }
}