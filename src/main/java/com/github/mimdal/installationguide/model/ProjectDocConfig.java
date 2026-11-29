package com.github.mimdal.installationguide.model;

import java.util.ArrayList;
import java.util.List;

public class ProjectDocConfig {

    private String outputDirectory;
    private List<TemplateConfig> templates = new ArrayList<>();

    public String getOutputDirectory() {
        return outputDirectory;
    }

    public void setOutputDirectory(String outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    public List<TemplateConfig> getTemplates() {
        return templates;
    }

    public void setTemplates(List<TemplateConfig> templates) {
        this.templates = templates;
    }
}
