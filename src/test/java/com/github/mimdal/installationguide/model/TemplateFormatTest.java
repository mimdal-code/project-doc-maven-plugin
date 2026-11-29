package com.github.mimdal.installationguide.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateFormatTest {

    @Test
    void resolvesAllSupportedFormats() {
        assertEquals(TemplateFormat.MARKDOWN,
                TemplateFormat.fromValue("markdown"));
        assertEquals(TemplateFormat.HTML,
                TemplateFormat.fromValue("html"));
        assertEquals(TemplateFormat.DOCX,
                TemplateFormat.fromValue("docx"));
        assertEquals(TemplateFormat.PDF,
                TemplateFormat.fromValue("pdf"));
    }

    @Test
    void formatValuesAreCaseInsensitiveAndTrimmed() {
        assertEquals(TemplateFormat.MARKDOWN,
                TemplateFormat.fromValue(" Markdown "));
        assertEquals(TemplateFormat.HTML,
                TemplateFormat.fromValue("HTML"));
        assertEquals(TemplateFormat.DOCX,
                TemplateFormat.fromValue("Docx"));
        assertEquals(TemplateFormat.PDF,
                TemplateFormat.fromValue(" PDF "));
    }

    @Test
    void exposesExpectedOutputExtensions() {
        assertEquals("md", TemplateFormat.MARKDOWN.getExtension());
        assertEquals("html", TemplateFormat.HTML.getExtension());
        assertEquals("docx", TemplateFormat.DOCX.getExtension());
        assertEquals("pdf", TemplateFormat.PDF.getExtension());
    }

    @Test
    void distinguishesTextAndBinaryTemplateFormats() {
        assertTrue(TemplateFormat.MARKDOWN.isTextTemplate());
        assertTrue(TemplateFormat.HTML.isTextTemplate());
        assertFalse(TemplateFormat.DOCX.isTextTemplate());
        assertFalse(TemplateFormat.PDF.isTextTemplate());
    }

    @Test
    void rejectsNullAndEmptyValues() {
        assertThrows(
                IllegalArgumentException.class,
                () -> TemplateFormat.fromValue(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> TemplateFormat.fromValue("  ")
        );
    }

    @Test
    void rejectsUnsupportedValues() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> TemplateFormat.fromValue("word")
        );

        assertTrue(exception.getMessage().contains("word"));
        assertTrue(exception.getMessage().contains("markdown"));
        assertTrue(exception.getMessage().contains("pdf"));
    }

    @Test
    void listsSupportedFormats() {
        assertEquals(
                "markdown, html, docx, pdf",
                TemplateFormat.supportedValues()
        );
    }
}
