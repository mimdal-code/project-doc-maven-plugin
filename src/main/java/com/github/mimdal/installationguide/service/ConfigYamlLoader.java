package com.github.mimdal.installationguide.service;

import com.github.mimdal.installationguide.model.ProjectDocConfig;
import com.github.mimdal.installationguide.model.TemplateConfig;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ConfigYamlLoader {

    public ProjectDocConfig load(Path file) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException(
                    "Configuration file path must not be null."
            );
        }

        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IOException(
                    "Configuration file is missing or unreadable: " + file
            );
        }

        LoaderOptions options = new LoaderOptions();
        Yaml yaml = new Yaml(new SafeConstructor(options));

        Object document;

        try (Reader reader = Files.newBufferedReader(file)) {
            document = yaml.load(reader);
        }

        if (!(document instanceof Map<?, ?>)) {
            throw new IllegalArgumentException(
                    "Configuration YAML root must be a mapping: " + file
            );
        }

        Map<?, ?> root = (Map<?, ?>) document;
        ProjectDocConfig config = new ProjectDocConfig();

        Object outputDirectory = root.get("output-directory");
        if (outputDirectory != null) {
            config.setOutputDirectory(
                    requireString(outputDirectory, "output-directory")
            );
        }

        Object templatesValue = root.get("templates");

        if (!(templatesValue instanceof List<?>)) {
            throw new IllegalArgumentException(
                    "Configuration must contain a 'templates' list."
            );
        }

        List<TemplateConfig> templates = new ArrayList<>();

        for (Object item : (List<?>) templatesValue) {
            if (!(item instanceof Map<?, ?>)) {
                throw new IllegalArgumentException(
                        "Every templates entry must be a mapping."
                );
            }

            Map<?, ?> values = (Map<?, ?>) item;
            TemplateConfig template = new TemplateConfig();

            template.setName(
                    requireString(values.get("name"), "template name")
            );

            template.setFormat(
                    requireString(values.get("format"), "template format")
            );

            template.setFile(
                    requireString(values.get("template"), "template file")
            );

            template.setOutput(
                    requireString(values.get("output"), "template output")
            );

            Object dataFilesValue = values.get("data-files");

            if (!(dataFilesValue instanceof List<?>)) {
                throw new IllegalArgumentException(
                        "Template '" + template.getName()
                                + "' must contain a 'data-files' list."
                );
            }

            List<String> dataFiles = new ArrayList<>();

            for (Object dataFile : (List<?>) dataFilesValue) {
                dataFiles.add(
                        requireString(dataFile, "data file path")
                );
            }

            template.setDataFiles(dataFiles);

            if (values.containsKey("direction")) {
                template.setDirection(
                        requireString(values.get("direction"), "template direction"));
            }
            templates.add(template);
        }

        config.setTemplates(templates);
        return config;
    }

    private String requireString(Object value, String field) {
        if (!(value instanceof String)
                || ((String) value).trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Configuration field '" + field
                            + "' must be a non-empty string."
            );
        }

        return ((String) value).trim();
    }
}
