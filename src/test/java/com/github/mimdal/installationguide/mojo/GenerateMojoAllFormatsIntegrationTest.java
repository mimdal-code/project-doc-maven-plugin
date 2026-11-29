package com.github.mimdal.installationguide.mojo;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.logging.Log;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenerateMojoAllFormatsIntegrationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldGenerateMarkdownHtmlDocxAndPdf() throws Exception {
        Path project = createProject("all-formats");
        Path output = project.resolve("target/project-doc");

        createInputs(project);
        createDocxTemplate(project.resolve("project-doc/templates/guide.docx"));
        createConfiguration(project, false);

        executeMojo(project);

        Path markdown = output.resolve("guide.md");
        Path html = output.resolve("guide.html");
        Path docx = output.resolve("guide.docx");
        Path pdf = output.resolve("guide.pdf");

        assertTrue(Files.isRegularFile(markdown));
        assertTrue(Files.isRegularFile(html));
        assertTrue(Files.isRegularFile(docx));
        assertTrue(Files.isRegularFile(pdf));

        String markdownContent = Files.readString(markdown, StandardCharsets.UTF_8);
        String htmlContent = Files.readString(html, StandardCharsets.UTF_8);

        assertTrue(markdownContent.contains("Integration Guide"));
        assertTrue(markdownContent.contains("Installation Environment"));
        assertTrue(htmlContent.contains("Integration Guide"));
        assertTrue(htmlContent.contains("Installation Environment"));

        try (InputStream input = Files.newInputStream(docx);
             XWPFDocument document = new XWPFDocument(input)) {
            assertTrue(
                    document.getParagraphs().get(0).getText()
                            .contains("Integration Guide")
            );
        }

        assertPdf(pdf);
    }


    @Test
    void shouldGenerateAllFormatsFromScaffold() throws Exception {
        Path project = createProject("scaffold-workflow");

        ScaffoldMojo scaffoldMojo = new ScaffoldMojo();
        setField(scaffoldMojo, "projectDirectory", project.toFile());
        scaffoldMojo.setLog(createLog());
        scaffoldMojo.execute();

        Path config = project.resolve("project-doc/project-doc.yaml");
        assertTrue(Files.isRegularFile(config));

        GenerateMojo mojo = createMojo(project);
        setField(mojo, "configFile", config.toFile());
        mojo.execute();

        Path output = project.resolve("target/project-doc");
        Path markdown = output.resolve("en/installation-guide.md");
        Path html = output.resolve("en/installation-guide.html");
        Path docx = output.resolve("en/installation-guide.docx");
        Path pdf = output.resolve("en/installation-guide.pdf");

        assertTrue(Files.isRegularFile(markdown));
        assertTrue(Files.isRegularFile(html));
        assertTrue(Files.isRegularFile(docx));
        assertTrue(Files.isRegularFile(pdf));

        assertTrue(Files.readString(markdown).contains(
                "Application Installation and Configuration Guide"));
        assertTrue(Files.readString(html).contains(
                "Application Installation and Configuration Guide"));

        try (InputStream input = Files.newInputStream(docx);
             XWPFDocument document = new XWPFDocument(input)) {
            assertTrue(document.getParagraphs().stream()
                    .anyMatch(paragraph -> paragraph.getText()
                            .contains("Application Installation and Configuration Guide")));
        }

        assertPdf(pdf);
    }

    @Test
    void shouldRejectOutputPathOutsideConfiguredDirectory() throws Exception {
        Path project = createProject("unsafe-output");
        createInputs(project);
        createConfiguration(project, true);

        GenerateMojo mojo = createMojo(project);

        assertThrows(
                MojoExecutionException.class,
                mojo::execute
        );

        assertFalse(
                Files.exists(project.resolve("target/escaped.md")),
                "An output outside the configured directory must not be created."
        );
    }

    private Path createProject(String name) throws Exception {
        return Files.createDirectories(temporaryDirectory.resolve(name));
    }

    private void createInputs(Path project) throws Exception {
        Path data = Files.createDirectories(
                project.resolve("project-doc/data")
        );

        Files.createDirectories(
                project.resolve("project-doc/templates")
        );

        Files.writeString(
                data.resolve("main.yaml"),
                "template-key: main\n"
                        + "document:\n"
                        + "  title: Integration Guide\n"
                        + "  subtitle: End-to-end test\n"
                        + "environment:\n"
                        + "  heading: Installation Environment\n"
                        + "  description: Integration environment description\n",
                StandardCharsets.UTF_8
        );

        Files.writeString(
                data.resolve("vault.yaml"),
                "template-key: vault\n"
                        + "vault:\n"
                        + "  heading: Vault Configuration\n"
                        + "  intro: Configure secrets securely.\n"
                        + "  groups: []\n",
                StandardCharsets.UTF_8
        );

        Files.writeString(
                data.resolve("properties.yaml"),
                "template-key: properties\n"
                        + "properties:\n"
                        + "  heading: Application Properties\n"
                        + "  description: Application configuration.\n"
                        + "  sections: []\n",
                StandardCharsets.UTF_8
        );
    }

    private void createDocxTemplate(Path path) throws Exception {
        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph()
                    .createRun()
                    .setText("Documentation: ${main.document.title}");

            document.createParagraph()
                    .createRun()
                    .setText("${main.environment.heading}");

            try (OutputStream output = Files.newOutputStream(path)) {
                document.write(output);
            }
        }
    }

    private void createConfiguration(
            Path project,
            boolean unsafeOutput
    ) throws Exception {
        String output = unsafeOutput ? "../escaped.md" : "guide.md";

        String configuration =
                "output-directory: target/project-doc\n"
                + "templates:\n"
                + "  - name: guide-markdown\n"
                + "    format: markdown\n"
                + "    template: project-doc/templates/guide.md.tmpl\n"
                + "    output: " + output + "\n"
                + "    data-files:\n"
                + "      - project-doc/data/main.yaml\n"
                + "      - project-doc/data/vault.yaml\n"
                + "      - project-doc/data/properties.yaml\n";

        if (!unsafeOutput) {
            configuration +=
                    "  - name: guide-html\n"
                    + "    format: html\n"
                    + "    template: project-doc/templates/guide.html.tmpl\n"
                    + "    output: guide.html\n"
                    + "    data-files:\n"
                    + "      - project-doc/data/main.yaml\n"
                    + "      - project-doc/data/vault.yaml\n"
                    + "      - project-doc/data/properties.yaml\n"
                    + "  - name: guide-docx\n"
                    + "    format: docx\n"
                    + "    template: project-doc/templates/guide.docx\n"
                    + "    output: guide.docx\n"
                    + "    data-files:\n"
                    + "      - project-doc/data/main.yaml\n"
                    + "      - project-doc/data/vault.yaml\n"
                    + "      - project-doc/data/properties.yaml\n"
                    + "  - name: guide-pdf\n"
                    + "    format: pdf\n"
                    + "    template: project-doc/templates/guide.docx\n"
                    + "    output: guide.pdf\n"
                    + "    data-files:\n"
                    + "      - project-doc/data/main.yaml\n"
                    + "      - project-doc/data/vault.yaml\n"
                    + "      - project-doc/data/properties.yaml\n";

            Files.writeString(
                    project.resolve("project-doc/templates/guide.md.tmpl"),
                    "# ${main.document.title}\n\n"
                            + "## ${main.environment.heading}\n\n"
                            + "${main.environment.description}\n",
                    StandardCharsets.UTF_8
            );

            Files.writeString(
                    project.resolve("project-doc/templates/guide.html.tmpl"),
                    "<!DOCTYPE html><html><body>"
                            + "<h1>${main.document.title?html}</h1>"
                            + "<h2>${main.environment.heading?html}</h2>"
                            + "<p>${main.environment.description?html}</p>"
                            + "</body></html>",
                    StandardCharsets.UTF_8
            );
        }

        Files.writeString(
                project.resolve("project-doc.yaml"),
                configuration,
                StandardCharsets.UTF_8
        );
    }

    private void assertPdf(Path pdf) throws Exception {
        assertTrue(Files.isRegularFile(pdf));
        assertTrue(Files.size(pdf) > 0);

        byte[] signature = new byte[5];

        try (InputStream input = Files.newInputStream(pdf)) {
            assertEquals(signature.length, input.read(signature));
        }

        assertEquals(
                "%PDF-",
                new String(signature, StandardCharsets.US_ASCII)
        );
    }

    private void executeMojo(Path project) throws Exception {
        createMojo(project).execute();
    }

    private GenerateMojo createMojo(Path project) throws Exception {
        GenerateMojo mojo = new GenerateMojo();

        setField(mojo, "projectDirectory", project.toFile());
        setField(mojo, "configFile", project.resolve("project-doc.yaml").toFile());
        setField(
                mojo,
                "defaultOutputDirectory",
                project.resolve("target/default").toFile()
        );
        setField(mojo, "skip", false);
        setField(mojo, "failOnError", true);

        mojo.setLog(createLog());
        return mojo;
    }

    private void setField(
            Object target,
            String fieldName,
            Object value
    ) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private Log createLog() {
        return (Log) Proxy.newProxyInstance(
                Log.class.getClassLoader(),
                new Class<?>[]{Log.class},
                (proxy, method, arguments) -> {
                    Class<?> returnType = method.getReturnType();

                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    if (returnType == float.class) return 0.0f;
                    if (returnType == double.class) return 0.0d;
                    if (returnType == char.class) return '\0';

                    return null;
                }
        );
    }
}
