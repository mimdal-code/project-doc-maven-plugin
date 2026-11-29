package com.github.mimdal.installationguide.service;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.io.InputStream;
import java.nio.file.Files;
import java.io.IOException;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScaffoldGeneratorTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldCreateStarterFilesAndDirectories() throws Exception {
        ScaffoldGenerator.Result result =
                new ScaffoldGenerator().generate(temporaryDirectory);

        Path root = temporaryDirectory.resolve("project-doc");

        assertEquals(root, result.getDirectory());
        assertEquals(25, result.getCreated());
        assertEquals(0, result.getSkipped());

        assertTrue(Files.isRegularFile(root.resolve("project-doc.yaml")));
        assertTrue(Files.isRegularFile(
                root.resolve("template/installation-guide.md.tmpl")));
        assertTrue(Files.isRegularFile(
                root.resolve("template/installation-guide.html.tmpl")));
        assertTrue(Files.isRegularFile(
                root.resolve("template/installation-guide.docx")));
        for (String language : new String[]{
                "en", "fa", "ar", "he", "de", "fr", "cn"
        }) {
            assertTrue(Files.isRegularFile(
                    root.resolve("data/" + language + "/doc-main.yaml")));
            assertTrue(Files.isRegularFile(
                    root.resolve("data/" + language + "/doc-vault.yaml")));
            assertTrue(Files.isRegularFile(
                    root.resolve("data/" + language + "/doc-properties.yaml")));
        }
    }

    @Test
    void shouldNotOverwriteExistingFilesAndShouldCreateMissingFiles() throws Exception {
        Path root = temporaryDirectory.resolve("project-doc");
        Path existing = root.resolve("data/en/doc-main.yaml");
        Files.createDirectories(existing.getParent());
        Files.writeString(existing, "custom: true", StandardCharsets.UTF_8);

        ScaffoldGenerator.Result result =
                new ScaffoldGenerator().generate(temporaryDirectory);

        assertEquals(24, result.getCreated());
        assertEquals(1, result.getSkipped());
        assertEquals(
                "custom: true",
                Files.readString(existing, StandardCharsets.UTF_8)
        );
        assertTrue(Files.isRegularFile(root.resolve("data/en/doc-vault.yaml")));
    }

    @Test
    void shouldBeSafeToRunMoreThanOnce() throws Exception {
        ScaffoldGenerator generator = new ScaffoldGenerator();

        ScaffoldGenerator.Result first = generator.generate(temporaryDirectory);
        ScaffoldGenerator.Result second = generator.generate(temporaryDirectory);

        assertEquals(25, first.getCreated());
        assertEquals(0, first.getSkipped());
        assertEquals(0, second.getCreated());
        assertEquals(25, second.getSkipped());
    }

    @Test
    void shouldCreateValidDocxTemplate() throws Exception {
        new ScaffoldGenerator().generate(temporaryDirectory);

        Path template = temporaryDirectory.resolve(
                "project-doc/template/installation-guide.docx");

        try (InputStream input = Files.newInputStream(template);
             XWPFDocument document = new XWPFDocument(input)) {
            assertTrue(
                    !document.getParagraphs().isEmpty()
                            || !document.getTables().isEmpty(),
                    "Scaffold DOCX template should contain document content"
            );
        }
    }


    @Test
    void shouldCreateDocxWithDefaultStyleFontDefaultsAndCompatibilitySettings()
            throws Exception {
        new ScaffoldGenerator().generate(temporaryDirectory);

        Path template = temporaryDirectory.resolve(
                "project-doc/template/installation-guide.docx");

        try (ZipFile archive = new ZipFile(template.toFile())) {
            String stylesXml;
            try (InputStream input = archive.getInputStream(
                    archive.getEntry("word/styles.xml"))) {
                stylesXml = new String(
                        input.readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8
                );
            }

            String settingsXml;
            try (InputStream input = archive.getInputStream(
                    archive.getEntry("word/settings.xml"))) {
                settingsXml = new String(
                        input.readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8
                );
            }

            assertTrue(stylesXml.contains("w:styleId=\"Normal\""),
                    "DOCX should define the Normal style");
            assertTrue(stylesXml.contains("w:default="),
                    "Normal style should be marked as the default style");
            assertTrue(stylesXml.contains("w:docDefaults"),
                    "DOCX should define document defaults");
            assertTrue(stylesXml.contains("w:ascii=\"Arial\""),
                    "DOCX should define the default ASCII font");
            assertTrue(stylesXml.contains("w:hAnsi=\"Arial\""),
                    "DOCX should define the default high ANSI font");
            assertTrue(stylesXml.contains("w:eastAsia=\"SimSun\""),
                    "DOCX should define the default East Asian font");
            assertTrue(stylesXml.contains("w:cs=\"Arial\""),
                    "DOCX should define the default complex-script font");
            assertTrue(settingsXml.contains("w:compat"),
                    "DOCX should contain Word compatibility settings");
        }
    }

    @Test
    void shouldCreateDocxWithSemanticStylesAndA4PageLayout() throws Exception {
        new ScaffoldGenerator().generate(temporaryDirectory);

        Path template = temporaryDirectory.resolve(
                "project-doc/template/installation-guide.docx");

        try (InputStream input = Files.newInputStream(template);
             XWPFDocument document = new XWPFDocument(input);
             ZipFile archive = new ZipFile(template.toFile())) {

            assertEquals("Title", document.getParagraphs().get(0).getStyle());
            assertEquals("Subtitle", document.getParagraphs().get(1).getStyle());
            assertEquals("Heading1", document.getParagraphs().get(3).getStyle());
            assertEquals("Heading2", document.getParagraphs().get(8).getStyle());

            String stylesXml;
            try (InputStream stylesInput = archive.getInputStream(
                    archive.getEntry("word/styles.xml"))) {
                stylesXml = new String(
                        stylesInput.readAllBytes(),
                        StandardCharsets.UTF_8
                );
            }

            String documentXml;
            try (InputStream documentInput = archive.getInputStream(
                    archive.getEntry("word/document.xml"))) {
                documentXml = new String(
                        documentInput.readAllBytes(),
                        StandardCharsets.UTF_8
                );
            }

            assertTrue(stylesXml.contains("w:styleId=\"Title\""));
            assertTrue(stylesXml.contains("w:styleId=\"Subtitle\""));
            assertTrue(stylesXml.contains("w:styleId=\"Heading1\""));
            assertTrue(stylesXml.contains("w:styleId=\"Heading2\""));
            assertTrue(stylesXml.contains("w:eastAsia=\"SimSun\""));
            assertTrue(documentXml.contains("w:pgSz"));
            assertTrue(documentXml.contains("w:pgMar"));
            assertTrue(documentXml.contains("w:w=\"11906\""));
            assertTrue(documentXml.contains("w:h=\"16838\""));
        }
    }

    @Test
    void shouldCreateDocxWithStylesPartWhenGeneratedByPoi() throws Exception {
        new ScaffoldGenerator().generate(temporaryDirectory);

        Path template = temporaryDirectory.resolve(
                "project-doc/template/installation-guide.docx");

        try (ZipFile archive = new ZipFile(template.toFile())) {
            assertTrue(
                    archive.getEntry("word/styles.xml") != null,
                    "Scaffold DOCX should contain a styles part"
            );
        }
    }

    @Test
    void shouldCreateSevenLanguageContentSetsAndTwentyEightOutputDefinitions()
            throws Exception {
        new ScaffoldGenerator().generate(temporaryDirectory);

        Path root = temporaryDirectory.resolve("project-doc");
        String configuration = Files.readString(
                root.resolve("project-doc.yaml"),
                StandardCharsets.UTF_8
        );

        assertEquals(28, configuration.split(
                "(?m)^  - name:", -1).length - 1);

        for (String language : new String[]{
                "en", "fa", "ar", "he", "de", "fr", "cn"
        }) {
            Path main = root.resolve(
                    "data/" + language + "/doc-main.yaml");
            Path vault = root.resolve(
                    "data/" + language + "/doc-vault.yaml");
            Path properties = root.resolve(
                    "data/" + language + "/doc-properties.yaml");

            assertTrue(Files.isRegularFile(main));
            assertTrue(Files.isRegularFile(vault));
            assertTrue(Files.isRegularFile(properties));

            assertTrue(Files.readString(main, StandardCharsets.UTF_8)
                    .contains("template-key: main"));
            assertTrue(Files.readString(vault, StandardCharsets.UTF_8)
                    .contains("template-key: vault"));
            assertTrue(Files.readString(properties, StandardCharsets.UTF_8)
                    .contains("template-key: properties"));
        }
    }

    @Test
    void shouldKeepExistingLanguageContentWhenScaffoldRunsAgain()
            throws Exception {
        Path existing = temporaryDirectory.resolve(
                "project-doc/data/fa/doc-main.yaml");
        Files.createDirectories(existing.getParent());
        Files.writeString(existing, "custom: true", StandardCharsets.UTF_8);

        ScaffoldGenerator.Result result =
                new ScaffoldGenerator().generate(temporaryDirectory);

        assertEquals(24, result.getCreated());
        assertEquals(1, result.getSkipped());
        assertEquals(
                "custom: true",
                Files.readString(existing, StandardCharsets.UTF_8)
        );
    }

    @Test
    void shouldRejectProjectDocPathWhenItIsAFile() throws Exception {
        Path scaffoldRoot = temporaryDirectory.resolve("project-doc");
        Files.writeString(scaffoldRoot, "not a directory", StandardCharsets.UTF_8);

        IOException exception = assertThrows(
                IOException.class,
                () -> new ScaffoldGenerator().generate(temporaryDirectory)
        );

        assertTrue(exception.getMessage().contains(
                "Scaffold directory exists but is not a directory"));
    }

    @Test
    void shouldRejectParentPathWhenItIsAFile() throws Exception {
        Path templateDirectory = temporaryDirectory.resolve("project-doc/template");
        Files.createDirectories(temporaryDirectory.resolve("project-doc"));
        Files.writeString(templateDirectory, "not a directory", StandardCharsets.UTF_8);

        IOException exception = assertThrows(
                IOException.class,
                () -> new ScaffoldGenerator().generate(temporaryDirectory)
        );

        assertTrue(exception.getMessage().contains(
                "Scaffold parent path exists but is not a directory"));
    }


}
