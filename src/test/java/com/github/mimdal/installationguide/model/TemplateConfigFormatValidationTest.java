package com.github.mimdal.installationguide.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TemplateConfigFormatValidationTest {

    @Test
    void acceptsSupportedFormats() {
        TemplateConfig config = new TemplateConfig();

        config.setFormat("markdown");
        assertEquals("markdown", config.getFormat());

        config.setFormat("HTML");
        assertEquals("html", config.getFormat());

        config.setFormat("Docx");
        assertEquals("docx", config.getFormat());

        config.setFormat("PDF");
        assertEquals("pdf", config.getFormat());
    }

    @Test
    void normalizesWhitespaceAndCase() {
        TemplateConfig config = new TemplateConfig();

        config.setFormat("  Markdown  ");

        assertEquals("markdown", config.getFormat());
        assertEquals(TemplateFormat.MARKDOWN, config.getTemplateFormat());
    }

    @Test
    void rejectsNullFormat() {
        TemplateConfig config = new TemplateConfig();

        assertThrows(
                IllegalArgumentException.class,
                () -> config.setFormat(null)
        );
    }

    @Test
    void rejectsEmptyFormat() {
        TemplateConfig config = new TemplateConfig();

        assertThrows(
                IllegalArgumentException.class,
                () -> config.setFormat("   ")
        );
    }

    @Test
    void rejectsUnsupportedFormat() {
        TemplateConfig config = new TemplateConfig();

        assertThrows(
                IllegalArgumentException.class,
                () -> config.setFormat("word")
        );
    }
}
