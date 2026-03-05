package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.client.QuotationServiceClient;
import com.heritage.reportservice.dto.event.TransactionEventDTO;
import com.heritage.reportservice.dto.response.TransactionReportResponse;
import com.heritage.reportservice.enums.TypeOfTransaction;
import com.heritage.reportservice.mapper.TransactionReportMapper;
import com.heritage.reportservice.service.TransactionReportService;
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
public class TransactionReportServiceImpl implements TransactionReportService {

    private final QuotationServiceClient quotationServiceClient;
    private final TransactionReportMapper mapper;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Color HERITAGE_RED        = new Color(180, 0, 35);
    private static final Color HERITAGE_DARK       = new Color(30, 30, 30);
    private static final Color HERITAGE_GREY       = new Color(100, 100, 100);
    private static final Color HERITAGE_LIGHT_GREY = new Color(245, 245, 245);
    private static final Color HERITAGE_WHITE      = Color.WHITE;
    private static final Color STATUS_GREEN        = new Color(204, 255, 204);
    private static final Color WARNING_RED         = new Color(255, 204, 204);

    @Override
    public byte[] generateTransactionPdf(String endorsementNumber) {
        TransactionEventDTO rawData = quotationServiceClient.fetchByEndorsement(endorsementNumber);
        TransactionReportResponse data = mapper.toResponse(rawData);

        boolean isCancellation = data.getTypeOfTransaction() == TypeOfTransaction.CANCELLATION;
        String reportSubtitle  = isCancellation ? "Credit Note / Cancellation Report" : "Transaction Report";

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
            headerCell.addElement(new Paragraph("Heritage Insurance Company Ltd  |  " + reportSubtitle, subFont));
            headerTable.addCell(headerCell);
            document.add(headerTable);

            addField(document, "Endorsement No:", data.getEndorsementNumber(),           labelFont, valueFont);
            addField(document, "Date:",           LocalDateTime.now().format(formatter), labelFont, valueFont);
            document.add(new Paragraph(" "));

            document.add(redDivider());
            document.add(new Paragraph(" "));

            if (isCancellation) {
                addStatusBanner(document,
                        "CANCELLATION: This document serves as a Credit Advice for the cancelled portion of the risk.",
                        WARNING_RED);
                document.add(new Paragraph(" "));
            }

            document.add(sectionHeader("Transaction Details", sectionFont));

            String startStr = data.getStartDate() != null ? data.getStartDate().format(formatter) : "N/A";
            String endStr   = data.getEndDate()   != null ? data.getEndDate().format(formatter)   : "N/A";
            String amountLabel = isCancellation ? "Refund Amount" : "Transaction Amount";

            PdfPTable txTable = new PdfPTable(2);
            txTable.setWidthPercentage(100);
            txTable.setWidths(new float[]{2f, 3f});
            txTable.setSpacingAfter(10f);

            addRow(txTable, "Product",          data.getProductName(),                      labelFont, valueFont, true);
            addRow(txTable, "Transaction Type", String.valueOf(data.getTypeOfTransaction()), labelFont, valueFont, false);
            addRow(txTable, "Validity Period",  startStr + "  to  " + endStr,              labelFont, valueFont, true);
            addRow(txTable, "Status",           String.valueOf(data.getStatus()),           labelFont, valueFont, false);
            addAmountRow(txTable, amountLabel, "KES " + data.getTransactionAmount(), labelFont, isCancellation);
            document.add(txTable);

            document.add(new Paragraph(" "));
            document.add(redDivider());
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph("Thank you for choosing Heritage Insurance.", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("Transaction PDF Error: {}", e.getMessage());
            throw new RuntimeException("Failed to generate transaction report");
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

    private void addStatusBanner(Document doc, String text, Color bg) throws DocumentException {
        Font bannerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, HERITAGE_DARK);
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(text, bannerFont));
        cell.setBackgroundColor(bg);
        cell.setPadding(8);
        cell.setBorder(Rectangle.NO_BORDER);
        banner.addCell(cell);
        doc.add(banner);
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
        p.add(new Chunk(value != null ? value : "N/A", valueFont));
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

    private void addAmountRow(PdfPTable table, String label, String value, Font labelFont, boolean isCancellation) {
        Font boldDark = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, HERITAGE_DARK);
        Color valueBg = isCancellation ? WARNING_RED : STATUS_GREEN;

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(HERITAGE_LIGHT_GREY);
        labelCell.setPadding(6);
        labelCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "N/A", boldDark));
        valueCell.setBackgroundColor(valueBg);
        valueCell.setPadding(6);
        valueCell.setBorderColor(new Color(220, 220, 220));
        table.addCell(valueCell);
    }
}