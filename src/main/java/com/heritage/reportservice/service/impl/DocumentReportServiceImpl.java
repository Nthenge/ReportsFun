package com.heritage.reportservice.service.impl;

import com.heritage.reportservice.client.QuotationServiceClient;
import com.heritage.reportservice.dto.event.DocumentReportEventDTO;
import com.heritage.reportservice.mapper.DocumentReportMapper;
import com.heritage.reportservice.service.DocumentReportService;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentReportServiceImpl implements DocumentReportService {

    private final QuotationServiceClient quotationServiceClient;
    private final DocumentReportMapper mapper;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private static final Color HERITAGE_RED        = new Color(180, 0, 35);
    private static final Color HERITAGE_DARK       = new Color(30, 30, 30);
    private static final Color HERITAGE_GREY       = new Color(100, 100, 100);
    private static final Color HERITAGE_LIGHT_GREY = new Color(245, 245, 245);
    private static final Color HERITAGE_WHITE      = Color.WHITE;

    @Override
    public byte[] generateDocumentSummaryPdf(Long quoteId) {
        List<DocumentReportEventDTO> docs = quotationServiceClient.fetchByQuoteId(quoteId);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    22, HERITAGE_WHITE);
            Font subFont     = FontFactory.getFont(FontFactory.HELVETICA,         10, HERITAGE_WHITE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    12, HERITAGE_RED);
            Font labelFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD,    10, HERITAGE_GREY);
            Font valueFont   = FontFactory.getFont(FontFactory.HELVETICA,         10, HERITAGE_DARK);
            Font headFont    = FontFactory.getFont(FontFactory.HELVETICA_BOLD,     9, HERITAGE_WHITE);
            Font cellFont    = FontFactory.getFont(FontFactory.HELVETICA,          9, HERITAGE_DARK);
            Font footerFont  = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE,  9, HERITAGE_GREY);

            PdfPTable headerTable = new PdfPTable(1);
            headerTable.setWidthPercentage(100);
            headerTable.setSpacingAfter(12f);

            PdfPCell headerCell = new PdfPCell();
            headerCell.setBackgroundColor(HERITAGE_RED);
            headerCell.setPadding(16);
            headerCell.setBorder(Rectangle.NO_BORDER);
            headerCell.addElement(new Paragraph("HERITAGE INSURANCE", titleFont));
            headerCell.addElement(new Paragraph("Heritage Insurance Company Ltd  |  Document Checklist Report", subFont));
            headerTable.addCell(headerCell);
            document.add(headerTable);

            addField(document, "Quote Reference:", String.valueOf(quoteId),                  labelFont, valueFont);
            addField(document, "Report Date:",     LocalDateTime.now().format(formatter),    labelFont, valueFont);
            document.add(new Paragraph(" "));

            document.add(redDivider());
            document.add(new Paragraph(" "));

            if (docs == null || docs.isEmpty()) {
                Paragraph empty = new Paragraph(
                        "No documents have been uploaded for this quote yet.",
                        FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 11, HERITAGE_GREY)
                );
                empty.setAlignment(Element.ALIGN_CENTER);
                document.add(empty);

            } else {
                document.add(sectionHeader("Document Summary", sectionFont));

                PdfPTable summaryTable = new PdfPTable(2);
                summaryTable.setWidthPercentage(100);
                summaryTable.setWidths(new float[]{2f, 3f});
                summaryTable.setSpacingAfter(10f);

                addRow(summaryTable, "Total Documents", String.valueOf(docs.size()), labelFont, valueFont, true);
                document.add(summaryTable);

                document.add(sectionHeader("Uploaded Documents", sectionFont));

                PdfPTable table = new PdfPTable(5);
                table.setWidthPercentage(100);
                table.setWidths(new float[]{3.5f, 4.5f, 3f, 4.5f, 4.5f});
                table.setSpacingAfter(10f);

                addTableHeader(table, "Type",       headFont);
                addTableHeader(table, "Purpose",    headFont);
                addTableHeader(table, "Status",     headFont);
                addTableHeader(table, "Created On", headFont);
                addTableHeader(table, "Updated On", headFont);

                boolean alternate = false;
                for (DocumentReportEventDTO doc : docs) {
                    Color rowBg = alternate ? HERITAGE_LIGHT_GREY : HERITAGE_WHITE;

                    addDataCell(table, doc.getDocumentType(), cellFont, rowBg);
                    addDataCell(table, doc.getPurpose(),      cellFont, rowBg);
                    table.addCell(createStatusCell(doc.getStatus(), cellFont));

                    String createdStr = doc.getCreatedOn() != null ? doc.getCreatedOn().format(formatter) : "N/A";
                    String updatedStr = doc.getUpdatedOn() != null ? doc.getUpdatedOn().format(formatter) : "N/A";
                    addDataCell(table, createdStr, cellFont, rowBg);
                    addDataCell(table, updatedStr, cellFont, rowBg);

                    alternate = !alternate;
                }

                document.add(table);
            }

            document.add(new Paragraph(" "));
            document.add(redDivider());
            document.add(new Paragraph(" "));

            Paragraph footer = new Paragraph("Thank you for choosing Heritage Insurance.", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("Error generating Document Summary PDF for Quote {}: {}", quoteId, e.getMessage());
            throw new RuntimeException("Failed to generate document report", e);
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

    private void addTableHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(HERITAGE_RED);
        cell.setPadding(6);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBorderColor(HERITAGE_RED);
        table.addCell(cell);
    }

    private void addDataCell(PdfPTable table, String value, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(value != null ? value : "N/A", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5);
        cell.setBorderColor(new Color(220, 220, 220));
        table.addCell(cell);
    }

    private PdfPCell createStatusCell(String status, Font font) {
        String displayStatus = (status != null) ? status.toUpperCase() : "PENDING";

        Color bg;
        switch (displayStatus) {
            case "VERIFIED":
            case "APPROVED":
                bg = new Color(204, 255, 204); // soft green
                break;
            case "REJECTED":
                bg = new Color(255, 204, 204); // soft red
                break;
            case "PENDING":
                bg = new Color(255, 243, 176); // soft yellow
                break;
            default:
                bg = HERITAGE_WHITE;
        }

        PdfPCell cell = new PdfPCell(new Phrase(displayStatus, font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBorderColor(new Color(220, 220, 220));
        return cell;
    }
}