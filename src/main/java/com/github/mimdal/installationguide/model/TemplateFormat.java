package com.github.mimdal.installationguide.model;

import java.util.Locale;

/**
 * Output formats supported by project documentation templates.
 *
 * Each format has its own rendering implementation. The format name
 * is declared in config.yaml and is case-insensitive.
 */
public enum TemplateFormat {

    MARKDOWN("markdown", "md", true),
    HTML("html", "html", true),
    DOCX("docx", "docx", false),
    PDF("pdf", "pdf", false);

    private final String value;
    private final String extension;
    private final boolean textTemplate;

    TemplateFormat(
            String value,
            String extension,
            boolean textTemplate
    ) {
        this.value = value;
        this.extension = extension;
        this.textTemplate = textTemplate;
    }

    public String getValue() {
        return value;
    }

    public String getExtension() {
        return extension;
    }

    public boolean isTextTemplate() {
        return textTemplate;
    }

    /**
     * Resolves a configuration value to a supported format.
     *
     * @param value format value from config.yaml
     * @return matching format
     * @throws IllegalArgumentException when the value is null or unsupported
     */
    public static TemplateFormat fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Template format must not be empty."
            );
        }

        String normalized = value.trim().toLowerCase(Locale.ROOT);

        for (TemplateFormat format : values()) {
            if (format.value.equals(normalized)) {
                return format;
            }
        }

        throw new IllegalArgumentException(
                "Unsupported template format '" + value
                        + "'. Supported formats: " + supportedValues() + "."
        );
    }

    public static String supportedValues() {
        StringBuilder values = new StringBuilder();

        for (TemplateFormat format : values()) {
            if (values.length() > 0) {
                values.append(", ");
            }

            values.append(format.value);
        }

        return values.toString();
    }
}
