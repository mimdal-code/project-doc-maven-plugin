package com.github.mimdal.installationguide.service;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PdfTemplateRendererTest {

    @TempDir
    Path temporaryDirectory;

    private final PdfTemplateRenderer renderer =
            new PdfTemplateRenderer();

    @Test
    void shouldConvertDocxToPdf() throws Exception {
        Path docxFile = temporaryDirectory.resolve("document.docx");
        Path pdfFile = temporaryDirectory.resolve("document.pdf");

        createDocx(docxFile, "Project documentation");

        renderer.render(docxFile, pdfFile);

        assertTrue(Files.isRegularFile(pdfFile));
        assertTrue(Files.size(pdfFile) > 0);

        byte[] content = Files.readAllBytes(pdfFile);
        assertTrue(
                new String(content, 0, Math.min(content.length, 5),
                        java.nio.charset.StandardCharsets.US_ASCII)
                        .startsWith("%PDF-")
        );
    }

    @Test
    void shouldPreserveExistingOutputWhenInputIsInvalid() throws Exception {
        Path invalidDocx = temporaryDirectory.resolve("invalid.docx");
        Path pdfFile = temporaryDirectory.resolve("existing.pdf");

        Files.write(invalidDocx, new byte[]{1, 2, 3, 4});

        byte[] originalContent = "existing PDF content".getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        );
        Files.write(pdfFile, originalContent);

        assertThrows(
                IOException.class,
                () -> renderer.render(invalidDocx, pdfFile)
        );

        assertArrayEquals(originalContent, Files.readAllBytes(pdfFile));
    }

    @Test
    void shouldRejectMissingDocxFile() {
        Path missingDocx = temporaryDirectory.resolve("missing.docx");
        Path pdfFile = temporaryDirectory.resolve("document.pdf");

        assertThrows(
                IOException.class,
                () -> renderer.render(missingDocx, pdfFile)
        );

        assertFalse(Files.exists(pdfFile));
    }

    @Test
    void shouldRejectNullInput() {
        Path pdfFile = temporaryDirectory.resolve("document.pdf");

        assertThrows(
                IllegalArgumentException.class,
                () -> renderer.render(null, pdfFile)
        );
    }

    @Test
    void shouldRejectNullOutput() {
        Path docxFile = temporaryDirectory.resolve("document.docx");

        assertThrows(
                IllegalArgumentException.class,
                () -> renderer.render(docxFile, null)
        );
    }

    private void createDocx(Path file, String text) throws IOException {
        try (XWPFDocument document = new XWPFDocument();
             OutputStream outputStream = Files.newOutputStream(file)) {

            document.createParagraph()
                    .createRun()
                    .setText(text);

            document.write(outputStream);
        }
    }
}
