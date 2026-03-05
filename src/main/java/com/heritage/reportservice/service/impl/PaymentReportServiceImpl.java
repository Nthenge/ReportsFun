package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.client.QuotationServiceClient;
import com.heritage.reportservice.dto.event.PaymentReportEventDTO;
import com.heritage.reportservice.dto.response.PaymentReportResponse;
import com.heritage.reportservice.exception.ReportExceptions;
import com.heritage.reportservice.mapper.PaymentReportMapper;
import com.heritage.reportservice.service.PaymentReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentReportServiceImpl implements PaymentReportService {

    private final QuotationServiceClient quotationServiceClient;
    private final PaymentReportMapper mapper;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private static final Color HERITAGE_RED        = new Color(180, 0, 35);
    private static final Color HERITAGE_DARK       = new Color(30, 30, 30);
    private static final Color HERITAGE_GREY       = new Color(100, 100, 100);
    private static final Color HERITAGE_LIGHT_GREY = new Color(245, 245, 245);
    private static final Color HERITAGE_WHITE      = Color.WHITE;
    private static final Color STATUS_GREEN        = new Color(204, 255, 204);
    private static final Color STATUS_YELLOW       = new Color(255, 243, 176);
    private static final Color WARNING_RED         = new Color(255, 204, 204);

    public PaymentReportResponse getPaymentByPolicy(String policyNumber) {
        log.info("Fetching live payment data for Policy Number: {}", policyNumber);
        try {
            PaymentReportEventDTO rawData = quotationServiceClient.fetchByPaymentPolicyNumber(policyNumber);
            if (rawData == null) {
                throw new ReportExceptions.ResourceNotFoundException("Payment record for policy " + policyNumber + " not found.");
            }
            return mapper.toResponse(rawData);
        } catch (feign.FeignException.NotFound e) {
            throw new ReportExceptions.ResourceNotFoundException("Payment data unavailable for this policy.");
        } catch (Exception e) {
            log.error("Unexpected error fetching payment for Policy {}: {}", policyNumber, e.getMessage());
            throw new RuntimeException("An error occurred while retrieving the payment report.");
        }
    }

    @Override
    public byte[] generatePaymentPdf(String policyNumber) {
        PaymentReportResponse data = getPaymentByPolicy(policyNumber);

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
            headerCell.addElement(new Paragraph("Heritage Insurance Company Ltd  |  Payment Report", subFont));
            headerTable.addCell(headerCell);
            document.add(headerTable);

            addField(document, "Generated:", LocalDateTime.now().format(formatter), labelFont, valueFont);
            document.add(new Paragraph(" "));

            document.add(redDivider());
            document.add(new Paragraph(" "));

            document.add(sectionHeader("Policy Details", sectionFont));

            boolean isSettled = data.getPaymentStatus();
            String statusText = isSettled ? "SETTLED" : "PENDING / UNPAID";
            Color statusBg    = isSettled ? STATUS_GREEN : WARNING_RED;

            PdfPTable policyTable = new PdfPTable(2);
            policyTable.setWidthPercentage(100);
            policyTable.setWidths(new float[]{2f, 3f});
            policyTable.setSpacingAfter(10f);

            addRow(policyTable, "Policy Number",  data.getPolicyNumber(),   labelFont, valueFont, true);
            addRow(policyTable, "Payment Mode",   data.getModeOfPayment(),  labelFont, valueFont, false);
            addStatusRow(policyTable, "Status",   statusText, labelFont, statusBg);
            document.add(policyTable);

            document.add(sectionHeader("Financial Summary", sectionFont));

            boolean hasBalance = !data.getBalance().contains("0.00");
            Color balanceBg    = hasBalance ? WARNING_RED : STATUS_GREEN;

            PdfPTable finTable = new PdfPTable(2);
            finTable.setWidthPercentage(100);
            finTable.setWidths(new float[]{2f, 3f});
            finTable.setSpacingAfter(10f);

            addRow(finTable, "Premium Payable",  data.getGrossPremiumPayable(), labelFont, valueFont, true);
            addRow(finTable, "Total Paid",        data.getPaymentAmount(),       labelFont, valueFont, false);
            addStatusRow(finTable, "Outstanding Balance", data.getBalance(), labelFont, balanceBg);
            document.add(finTable);

            document.add(new Paragraph(" "));
            document.add(redDivider());
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph("Thank you for choosing Heritage Insurance.", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("Payment PDF Error: {}", e.getMessage());
            throw new RuntimeException("Could not generate payment report");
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
        p.add(new Chunk(value, valueFont));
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

    private void addStatusRow(PdfPTable table, String label, String value, Font labelFont, Color statusBg) {
        Font boldDark = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, HERITAGE_DARK);

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(HERITAGE_LIGHT_GREY);
        labelCell.setPadding(6);
        labelCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "N/A", boldDark));
        valueCell.setBackgroundColor(statusBg);
        valueCell.setPadding(6);
        valueCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(valueCell);
    }
}