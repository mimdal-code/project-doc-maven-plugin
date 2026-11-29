package com.github.mimdal.installationguide.service;

import org.apache.poi.wp.usermodel.HeaderFooterType;
import org.apache.poi.xwpf.usermodel.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STJc;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class DocxTemplateRendererDirectionTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldApplyRightToLeftPropertiesToParagraphAndRuns() throws Exception {
        Path template = createTemplate();
        Path output = temporaryDirectory.resolve("rtl-output.docx");

        new DocxTemplateRenderer().render(
                template,
                output,
                Collections.emptyMap(),
                "rtl"
        );

        try (XWPFDocument document =
                     new XWPFDocument(Files.newInputStream(output))) {

            XWPFParagraph paragraph = document.getParagraphs().get(0);

            assertNotNull(paragraph.getCTP().getPPr());
            assertNotNull(paragraph.getCTP().getPPr().getBidi());
            assertNotNull(paragraph.getCTP().getPPr().getJc());
            assertEquals(
                    STJc.RIGHT,
                    paragraph.getCTP().getPPr().getJc().getVal()
            );

            assertNotNull(paragraph.getRuns().get(0).getCTR().getRPr());
            assertFalse(
                    paragraph.getRuns().get(0)
                            .getCTR().getRPr()
                            .getRtlList().isEmpty()
            );
        }
    }

    @Test
    void shouldPreserveLeftToRightTemplatePropertiesByDefault() throws Exception {
        Path template = createTemplate();
        Path output = temporaryDirectory.resolve("default-output.docx");

        new DocxTemplateRenderer().render(
                template,
                output,
                Collections.emptyMap()
        );

        try (XWPFDocument document =
                     new XWPFDocument(Files.newInputStream(output))) {

            XWPFParagraph paragraph = document.getParagraphs().get(0);

            assertTrue(
                    paragraph.getCTP().getPPr() == null
                            || paragraph.getCTP().getPPr().getBidi() == null
            );

            assertTrue(
                    paragraph.getRuns().get(0).getCTR().getRPr() == null
                            || paragraph.getRuns().get(0)
                            .getCTR().getRPr()
                            .getRtlList().isEmpty()
            );
        }
    }

    @Test
    void shouldApplyRightToLeftPropertiesInsideTableCells() throws Exception {
        Path template = createTemplateWithTable();
        Path output = temporaryDirectory.resolve("rtl-table-output.docx");

        new DocxTemplateRenderer().render(
                template,
                output,
                Collections.emptyMap(),
                "rtl"
        );

        try (XWPFDocument document =
                     new XWPFDocument(Files.newInputStream(output))) {

            XWPFTable table = document.getTables().get(0);
            XWPFTableRow row = table.getRows().get(0);
            XWPFTableCell cell = row.getTableCells().get(0);
            XWPFParagraph paragraph = cell.getParagraphs().get(0);

            assertNotNull(paragraph.getCTP().getPPr());
            assertNotNull(paragraph.getCTP().getPPr().getBidi());
            assertEquals(
                    STJc.RIGHT,
                    paragraph.getCTP().getPPr().getJc().getVal()
            );
            assertFalse(
                    paragraph.getRuns().get(0)
                            .getCTR().getRPr()
                            .getRtlList().isEmpty()
            );
        }
    }

    @Test
    void shouldApplyRightToLeftPropertiesToHeadersAndFooters() throws Exception {
        Path template = createTemplateWithHeaderAndFooter();
        Path output = temporaryDirectory.resolve("rtl-header-footer-output.docx");

        new DocxTemplateRenderer().render(
                template,
                output,
                Collections.emptyMap(),
                "rtl"
        );

        try (XWPFDocument document =
                     new XWPFDocument(Files.newInputStream(output))) {

            assertFalse(document.getHeaderList().isEmpty());
            assertFalse(document.getFooterList().isEmpty());

            XWPFParagraph headerParagraph =
                    document.getHeaderList().get(0).getParagraphs().get(0);

            assertNotNull(headerParagraph.getCTP().getPPr());
            assertNotNull(headerParagraph.getCTP().getPPr().getBidi());
            assertEquals(
                    STJc.RIGHT,
                    headerParagraph.getCTP().getPPr().getJc().getVal()
            );
            assertFalse(
                    headerParagraph.getRuns().get(0)
                            .getCTR().getRPr()
                            .getRtlList().isEmpty()
            );

            XWPFParagraph footerParagraph =
                    document.getFooterList().get(0).getParagraphs().get(0);

            assertNotNull(footerParagraph.getCTP().getPPr());
            assertNotNull(footerParagraph.getCTP().getPPr().getBidi());
            assertEquals(
                    STJc.RIGHT,
                    footerParagraph.getCTP().getPPr().getJc().getVal()
            );
            assertFalse(
                    footerParagraph.getRuns().get(0)
                            .getCTR().getRPr()
                            .getRtlList().isEmpty()
            );
        }
    }

    @Test
    void shouldApplyRightToLeftPropertiesInsideNestedTableCells() throws Exception {
        Path template = createTemplateWithNestedTable();
        Path output = temporaryDirectory.resolve("rtl-nested-table-output.docx");

        new DocxTemplateRenderer().render(
                template,
                output,
                Collections.emptyMap(),
                "rtl"
        );

        try (XWPFDocument document =
                     new XWPFDocument(Files.newInputStream(output))) {

            XWPFTable outerTable = document.getTables().get(0);
            XWPFTableCell outerCell =
                    outerTable.getRow(0).getCell(0);
            XWPFTable nestedTable = outerCell.getTables().get(0);
            XWPFTableCell nestedCell =
                    nestedTable.getRow(0).getCell(0);
            XWPFParagraph paragraph = nestedCell.getParagraphs().get(0);

            assertNotNull(paragraph.getCTP().getPPr());
            assertNotNull(paragraph.getCTP().getPPr().getBidi());
            assertNotNull(paragraph.getCTP().getPPr().getJc());
            assertEquals(
                    STJc.RIGHT,
                    paragraph.getCTP().getPPr().getJc().getVal()
            );

            assertNotNull(paragraph.getRuns().get(0).getCTR().getRPr());
            assertFalse(
                    paragraph.getRuns().get(0)
                            .getCTR().getRPr()
                            .getRtlList().isEmpty()
            );
        }
    }

    private Path createTemplateWithHeaderAndFooter() throws Exception {
        Path template = temporaryDirectory.resolve("header-footer-template.docx");

        try (XWPFDocument document = new XWPFDocument()) {
            XWPFHeader header =
                    document.createHeader(HeaderFooterType.DEFAULT);
            header.createParagraph()
                    .createRun().setText("Header direction test");

            XWPFFooter footer =
                    document.createFooter(HeaderFooterType.DEFAULT);
            footer.createParagraph()
                    .createRun().setText("Footer direction test");

            try (OutputStream output = Files.newOutputStream(template)) {
                document.write(output);
            }
        }

        return template;
    }





    private Path createTemplateWithNestedTable() throws Exception {
        Path template = temporaryDirectory.resolve("nested-table-template.docx");

        try (XWPFDocument document = new XWPFDocument()) {
            XWPFTable outerTable = document.createTable();
            XWPFTableCell outerCell =
                    outerTable.getRow(0).getCell(0);

            XWPFTable nestedTable = outerCell.insertNewTbl(
                    outerCell.getParagraphs().get(0).getCTP().newCursor()
            );

            XWPFTableRow nestedRow = nestedTable.createRow();

            if (nestedRow.getTableCells().isEmpty()) {
                nestedRow.addNewTableCell();
            }

            nestedRow.getCell(0)
                    .getParagraphs().get(0)
                    .createRun()
                    .setText("Nested table direction test");

            try (OutputStream output = Files.newOutputStream(template)) {
                document.write(output);
            }
        }

        return template;
    }

    private Path createTemplate() throws Exception {
        Path template = temporaryDirectory.resolve("template.docx");

        try (XWPFDocument document = new XWPFDocument()) {
            XWPFParagraph paragraph = document.createParagraph();
            XWPFRun run = paragraph.createRun();
            run.setText("Direction test");

            try (OutputStream output = Files.newOutputStream(template)) {
                document.write(output);
            }
        }

        return template;
    }

    private Path createTemplateWithTable() throws Exception {
        Path template = temporaryDirectory.resolve("table-template.docx");

        try (XWPFDocument document = new XWPFDocument()) {
            XWPFTable table = document.createTable();
            XWPFTableCell cell = table.getRows().get(0).getCell(0);
            cell.getParagraphs().get(0).createRun().setText("Table direction test");

            try (OutputStream output = Files.newOutputStream(template)) {
                document.write(output);
            }
        }

        return template;
    }
}
