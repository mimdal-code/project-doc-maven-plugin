package com.github.mimdal.installationguide.model;

import java.util.ArrayList;
import java.util.List;

public class TemplateConfig {

    private String name;
    private String format;
    private String file;
    private String output;
    private List<String> dataFiles = new ArrayList<>();
    private String direction = "ltr";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = TemplateFormat.fromValue(format).getValue();
    }

    public String getFile() {
        return file;
    }

    public void setFile(String file) {
        this.file = file;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }

    public List<String> getDataFiles() {
        return dataFiles;
    }

    public void setDataFiles(List<String> dataFiles) {
        this.dataFiles = dataFiles;
    }

    /**
     * Returns the parsed output format declared by this template.
     *
     * @return the configured template format
     * @throws IllegalArgumentException when the format is missing or unsupported
     */
    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        if (direction == null || direction.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Template direction must be 'ltr' or 'rtl'.");
        }

        String normalized = direction.trim().toLowerCase(java.util.Locale.ROOT);
        if (!"ltr".equals(normalized) && !"rtl".equals(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported template direction '" + direction
                            + "'. Expected 'ltr' or 'rtl'.");
        }

        this.direction = normalized;
    }

    public TemplateFormat getTemplateFormat() {
        return TemplateFormat.fromValue(format);
    }
}