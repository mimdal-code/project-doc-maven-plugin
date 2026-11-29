package com.github.mimdal.installationguide.service;

import com.github.mimdal.installationguide.model.ProjectDocConfig;
import com.github.mimdal.installationguide.model.TemplateConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigYamlLoaderTest {

    @TempDir
    Path temporaryDirectory;

    private final ConfigYamlLoader loader = new ConfigYamlLoader();

    @Test
    void shouldLoadConfiguration() throws Exception {
        Path file = writeConfig(
                "output-directory: target/project-doc\n"
                        + "templates:\n"
                        + "  - name: guide-markdown\n"
                        + "    format: markdown\n"
                        + "    template: project-doc/templates/guide.md.tmpl\n"
                        + "    output: guide.md\n"
                        + "    data-files:\n"
                        + "      - project-doc/data/guide.yaml\n"
                        + "  - name: guide-docx\n"
                        + "    format: docx\n"
                        + "    template: project-doc/templates/guide.docx\n"
                        + "    output: guide.docx\n"
                        + "    data-files:\n"
                        + "      - project-doc/data/guide.yaml\n"
        );

        ProjectDocConfig config = loader.load(file);

        assertEquals("target/project-doc", config.getOutputDirectory());
        assertEquals(2, config.getTemplates().size());

        TemplateConfig markdown = config.getTemplates().get(0);

        assertEquals("guide-markdown", markdown.getName());
        assertEquals("markdown", markdown.getFormat());
        assertEquals(
                "project-doc/templates/guide.md.tmpl",
                markdown.getFile()
        );
        assertEquals("guide.md", markdown.getOutput());
        assertEquals(
                "project-doc/data/guide.yaml",
                markdown.getDataFiles().get(0)
        );

        TemplateConfig docx = config.getTemplates().get(1);

        assertEquals("guide-docx", docx.getName());
        assertEquals("docx", docx.getFormat());
        assertEquals(
                "project-doc/templates/guide.docx",
                docx.getFile()
        );
    }

    @Test
    void shouldRejectNonMappingRoot() throws Exception {
        Path file = writeConfig("- item\n");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> loader.load(file)
        );

        assertTrue(exception.getMessage().contains("root must be a mapping"));
    }

    @Test
    void shouldRejectMissingTemplates() throws Exception {
        Path file = writeConfig("output-directory: target/docs\n");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> loader.load(file)
        );

        assertTrue(exception.getMessage().contains("templates"));
    }

    @Test
    void shouldRejectMissingTemplateFields() throws Exception {
        Path file = writeConfig(
                "templates:\n"
                        + "  - name: guide\n"
                        + "    format: markdown\n"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> loader.load(file)
        );

        assertTrue(exception.getMessage().contains("template file"));
    }

    @Test
    void shouldRejectNonStringDataFile() throws Exception {
        Path file = writeConfig(
                "templates:\n"
                        + "  - name: guide\n"
                        + "    format: markdown\n"
                        + "    template: guide.md.tmpl\n"
                        + "    output: guide.md\n"
                        + "    data-files:\n"
                        + "      - 123\n"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> loader.load(file)
        );

        assertTrue(exception.getMessage().contains("data file path"));
    }

    private Path writeConfig(String content) throws Exception {
        Path file = temporaryDirectory.resolve("config.yaml");

        Files.writeString(
                file,
                content,
                StandardCharsets.UTF_8
        );

        return file;
    }
}
