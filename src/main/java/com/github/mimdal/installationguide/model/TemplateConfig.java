package com.github.mimdal.installationguide.model;

import java.util.ArrayList;
import java.util.List;

public class TemplateConfig {

    private String name;
    private String format;
    private String file;
    private String output;
    private List<String> dataFiles = new ArrayList<>();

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
    public TemplateFormat getTemplateFormat() {
        return TemplateFormat.fromValue(format);
    }
}