package com.github.mimdal.installationguide.service;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.apache.poi.wp.usermodel.HeaderFooterType;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocxTemplateRendererTest {

    @TempDir
    Path temporaryDirectory;

    private DocxTemplateRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new DocxTemplateRenderer();
    }

    @Test
    void shouldReplacePlaceholderInParagraph() throws Exception {

        Path template = createTemplate(document -> {
            XWPFParagraph paragraph = document.createParagraph();
            paragraph.createRun().setText("Hello ${main.title}!");
        });

        Path output = temporaryDirectory.resolve("output.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            assertEquals(
                    "Hello Maven!",
                    document.getParagraphs().get(0).getText()
            );
        }
    }

    @Test
    void shouldReplacePlaceholderSplitAcrossRuns() throws Exception {

        Path template = createTemplate(document -> {
            XWPFParagraph paragraph = document.createParagraph();

            paragraph.createRun().setText("Hello ${main.");
            paragraph.createRun().setText("title}!");
        });

        Path output = temporaryDirectory.resolve("split.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            assertEquals(
                    "Hello Maven!",
                    document.getParagraphs().get(0).getText()
            );
        }
    }

    @Test
    void shouldReplacePlaceholderInsideTableCell() throws Exception {

        Path template = createTemplate(document -> {
            XWPFTable table = document.createTable();

            table.getRow(0)
                    .getCell(0)
                    .getParagraphs()
                    .get(0)
                    .createRun()
                    .setText("${main.title}");
        });

        Path output = temporaryDirectory.resolve("table.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            assertEquals(
                    "Maven",
                    document.getTables()
                            .get(0)
                            .getRow(0)
                            .getCell(0)
                            .getText()
            );
        }
    }

    @Test
    void shouldResolveNestedMapValues() throws Exception {

        Path template = createTemplate(document -> {
            document.createParagraph()
                    .createRun()
                    .setText("${main.metadata.version}");
        });

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("version", "4.0.1");

        Map<String, Object> main = new HashMap<>();
        main.put("metadata", metadata);

        Map<String, Object> data = new HashMap<>();
        data.put("main", main);

        Path output = temporaryDirectory.resolve("nested.docx");

        renderer.render(template, output, data);

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            assertEquals(
                    "4.0.1",
                    document.getParagraphs().get(0).getText()
            );
        }
    }

    @Test
    void shouldFailWhenPlaceholderCannotBeResolved() throws Exception {

        Path template = createTemplate(document -> {
            document.createParagraph()
                    .createRun()
                    .setText("${main.missing}");
        });

        Path output = temporaryDirectory.resolve("unresolved.docx");

        IOException exception = assertThrows(
                IOException.class,
                () -> renderer.render(template, output, dataModel("Maven"))
        );

        assertTrue(
                exception.getMessage().contains("${main.missing}")
        );
        assertTrue(Files.notExists(output));
    }

    @Test
    void shouldPreserveExistingOutputWhenRenderingFails() throws Exception {

        Path template = createTemplate(document -> {
            document.createParagraph()
                    .createRun()
                    .setText("${main.missing}");
        });

        Path output = temporaryDirectory.resolve("existing.docx");
        byte[] previousContent = "previous output".getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        );

        Files.write(output, previousContent);

        assertThrows(
                IOException.class,
                () -> renderer.render(template, output, dataModel("Maven"))
        );

        assertTrue(java.util.Arrays.equals(
                previousContent,
                Files.readAllBytes(output)
        ));
    }

    @Test
    void shouldResolveNestedListValues() throws Exception {

        Path template = createTemplate(document -> {
            document.createParagraph()
                    .createRun()
                    .setText(
                            "${properties.sections.0.heading} - "
                                    + "${properties.sections.0.items.1.name}"
                    );
        });

        Map<String, Object> firstItem = new HashMap<>();
        firstItem.put("name", "database.url");

        Map<String, Object> secondItem = new HashMap<>();
        secondItem.put("name", "database.username");

        Map<String, Object> section = new HashMap<>();
        section.put("heading", "Database settings");
        section.put(
                "items",
                java.util.Arrays.asList(firstItem, secondItem)
        );

        Map<String, Object> properties = new HashMap<>();
        properties.put("sections", java.util.Arrays.asList(section));

        Map<String, Object> data = new HashMap<>();
        data.put("properties", properties);

        Path output = temporaryDirectory.resolve("nested-list.docx");

        renderer.render(template, output, data);

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            assertEquals(
                    "Database settings - database.username",
                    document.getParagraphs().get(0).getText()
            );
        }
    }

    @Test
    void shouldFailWhenListIndexIsInvalidOrOutOfRange() throws Exception {

        Map<String, Object> section = new HashMap<>();
        section.put("heading", "Database settings");

        Map<String, Object> properties = new HashMap<>();
        properties.put("sections", java.util.Arrays.asList(section));

        Map<String, Object> data = new HashMap<>();
        data.put("properties", properties);

        for (String expression : java.util.Arrays.asList(
                "properties.sections.5.heading",
                "properties.sections.invalid.heading",
                "properties.sections.-1.heading"
        )) {
            Path template = createTemplate(document ->
                    document.createParagraph()
                            .createRun()
                            .setText("${" + expression + "}")
            );

            Path output = temporaryDirectory.resolve(
                    "invalid-index-" + Math.abs(expression.hashCode()) + ".docx"
            );

            IOException exception = assertThrows(
                    IOException.class,
                    () -> renderer.render(template, output, data)
            );

            assertTrue(
                    exception.getMessage().contains("${" + expression + "}")
            );
            assertTrue(Files.notExists(output));
        }
    }

    private Map<String, Object> dataModel(String title) {
        Map<String, Object> main = new HashMap<>();
        main.put("title", title);

        Map<String, Object> data = new HashMap<>();
        data.put("main", main);

        return data;
    }

    private Path createTemplate(DocumentWriter writer) throws Exception {

        Path file = temporaryDirectory.resolve(
                "template-" + System.nanoTime() + ".docx"
        );

        try (XWPFDocument document = new XWPFDocument()) {
            writer.write(document);

            try (java.io.OutputStream output = Files.newOutputStream(file)) {
                document.write(output);
            }
        }

        return file;
    }

    @FunctionalInterface
    private interface DocumentWriter {
        void write(XWPFDocument document) throws Exception;
    }

    @Test
    void shouldRenderPlaceholdersInHeadersAndFooters() throws Exception {
        Path template = temporaryDirectory.resolve("header-footer-template.docx");
        Path output = temporaryDirectory.resolve("header-footer-output.docx");

        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText("${main.body}");

            org.apache.poi.xwpf.usermodel.XWPFHeader header =
                    document.createHeader(HeaderFooterType.DEFAULT);
            header.createParagraph().createRun().setText("Header: ${main.title}");

            org.apache.poi.xwpf.usermodel.XWPFFooter footer =
                    document.createFooter(HeaderFooterType.DEFAULT);
            footer.createParagraph().createRun().setText("Footer: ${main.version}");

            try (java.io.OutputStream stream = Files.newOutputStream(template)) {
                document.write(stream);
            }
        }

        Map<String, Object> main = new HashMap<>();
        main.put("body", "Document body");
        main.put("title", "Installation Guide");
        main.put("version", "4.0.1");

        Map<String, Object> model = new HashMap<>();
        model.put("main", main);

        new DocxTemplateRenderer().render(template, output, model);

        try (XWPFDocument rendered = new XWPFDocument(Files.newInputStream(output))) {
            assertEquals(
                    "Document body",
                    rendered.getParagraphs().get(0).getText()
            );

            assertEquals(
                    "Header: Installation Guide",
                    rendered.getHeaderList().get(0).getParagraphs().get(0).getText()
            );

            assertEquals(
                    "Footer: 4.0.1",
                    rendered.getFooterList().get(0).getParagraphs().get(0).getText()
            );
        }
    }

    @Test
    void shouldRenderMultiplePlaceholdersInOneParagraph() throws Exception {
        Path template = temporaryDirectory.resolve("multiple-template.docx");
        Path output = temporaryDirectory.resolve("multiple-output.docx");

        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText(
                    "${main.first} - ${main.second} - ${main.first}"
            );

            try (java.io.OutputStream stream = Files.newOutputStream(template)) {
                document.write(stream);
            }
        }

        Map<String, Object> main = new HashMap<>();
        main.put("first", "Alpha");
        main.put("second", "Beta");

        Map<String, Object> model = new HashMap<>();
        model.put("main", main);

        new DocxTemplateRenderer().render(template, output, model);

        try (XWPFDocument rendered = new XWPFDocument(Files.newInputStream(output))) {
            assertEquals(
                    "Alpha - Beta - Alpha",
                    rendered.getParagraphs().get(0).getText()
            );
        }
    }


    @Test
    void shouldPreserveFormattingWhenPlaceholderStartsAtRunBoundary()
            throws Exception {

        Path template = createTemplate(document -> {
            XWPFParagraph paragraph = document.createParagraph();

            paragraph.createRun().setText("Prefix ");

            XWPFRun placeholderRun = paragraph.createRun();
            placeholderRun.setBold(true);
            placeholderRun.setText("${main.title}");

            paragraph.createRun().setText(" suffix");
        });

        Path output = temporaryDirectory.resolve("run-boundary.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            XWPFParagraph paragraph = document.getParagraphs().get(0);

            assertEquals("Prefix Maven suffix", paragraph.getText());
            assertTrue(paragraph.getRuns().get(1).isBold());
            assertEquals("Maven", paragraph.getRuns().get(1).text());
        }
    }



    @Test
    void shouldPreserveTabsAndLineBreaksOutsidePlaceholders()
            throws Exception {

        Path template = createTemplate(document -> {
            XWPFParagraph paragraph = document.createParagraph();

            paragraph.createRun().setText("Title: ${main.title}");

            XWPFRun tabRun = paragraph.createRun();
            tabRun.addTab();

            paragraph.createRun().setText("After tab");

            XWPFRun breakRun = paragraph.createRun();
            breakRun.addBreak();

            paragraph.createRun().setText("After break");
        });

        Path output = temporaryDirectory.resolve("preserved-layout.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            XWPFParagraph paragraph = document.getParagraphs().get(0);

            assertEquals(
                    "Title: Maven\tAfter tab\nAfter break",
                    paragraph.getText()
            );

            assertTrue(
                    paragraph.getRuns().stream()
                            .anyMatch(run -> run.getCTR().sizeOfTabArray() > 0),
                    "The original tab element should be preserved"
            );

            assertTrue(
                    paragraph.getRuns().stream()
                            .anyMatch(run -> run.getCTR().sizeOfBrArray() > 0),
                    "The original line break element should be preserved"
            );
        }
    }



    @Test
    void shouldReplacePlaceholderAcrossMultipleTextNodesInOneRun()
            throws Exception {

        Path template = createTemplate(document -> {
            XWPFParagraph paragraph = document.createParagraph();
            XWPFRun run = paragraph.createRun();

            run.setText("Value: ${main.", 0);
            run.setText("ti", 1);
            run.setText("tle}", 2);
            run.setText("!", 3);
        });

        Path output = temporaryDirectory.resolve("multiple-text-nodes.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            assertEquals(
                    "Value: Maven!",
                    document.getParagraphs().get(0).getText()
            );
        }
    }



    @Test
    void shouldNotReplacePlaceholderAcrossTabBoundary() throws Exception {

        Path template = createTemplate(document -> {
            XWPFParagraph paragraph = document.createParagraph();
            paragraph.createRun().setText("${main.");
            paragraph.createRun().addTab();
            paragraph.createRun().setText("title}");
        });

        Path output = temporaryDirectory.resolve("tab-boundary.docx");

        renderer.render(template, output, dataModel("Maven"));

        try (InputStream input = Files.newInputStream(output);
             XWPFDocument document = new XWPFDocument(input)) {

            XWPFParagraph paragraph = document.getParagraphs().get(0);

            assertTrue(paragraph.getText().contains("${main."));
            assertTrue(paragraph.getText().contains("title}"));
            assertTrue(paragraph.getRuns().stream()
                    .anyMatch(run -> run.getCTR().sizeOfTabArray() > 0));
        }
    }


}
