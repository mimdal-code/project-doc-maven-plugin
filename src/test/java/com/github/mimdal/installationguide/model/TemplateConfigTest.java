package com.github.mimdal.installationguide.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TemplateConfigTest {

    @Test
    void resolvesConfiguredFormat() {
        TemplateConfig config = new TemplateConfig();
        config.setFormat("markdown");

        assertEquals(TemplateFormat.MARKDOWN, config.getTemplateFormat());
    }

    @Test
    void resolvesFormatWithoutCaseSensitivity() {
        TemplateConfig config = new TemplateConfig();
        config.setFormat(" HTML ");

        assertEquals(TemplateFormat.HTML, config.getTemplateFormat());
    }

    @Test
    void rejectsMissingFormat() {
        TemplateConfig config = new TemplateConfig();

        assertThrows(
                IllegalArgumentException.class,
                config::getTemplateFormat
        );
    }

    @Test
    void rejectsUnsupportedFormat() {
        TemplateConfig config = new TemplateConfig();
        config.setFormat("word");

        assertThrows(
                IllegalArgumentException.class,
                config::getTemplateFormat
        );
    }
}
