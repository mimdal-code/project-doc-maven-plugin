package com.github.mimdal.installationguide.mojo;

import org.apache.maven.plugin.logging.Log;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GenerateMojoPdfIntegrationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldGeneratePdfFromConfiguredDocxTemplate() throws Exception {
        Path projectDirectory = Files.createDirectories(
                temporaryDirectory.resolve("project")
        );

        Path templateDirectory = Files.createDirectories(
                projectDirectory.resolve("project-doc/templates")
        );

        Path dataDirectory = Files.createDirectories(
                projectDirectory.resolve("project-doc/data")
        );

        Path docxTemplate = templateDirectory.resolve("guide.docx");
        Path yamlData = dataDirectory.resolve("guide.yaml");
        Path configFile = projectDirectory.resolve("project-doc.yaml");

        Path outputDirectory = projectDirectory.resolve("target/project-doc");
        Path outputPdf = outputDirectory.resolve("guide.pdf");

        createDocxTemplate(docxTemplate);

        Files.writeString(
                yamlData,
                "template-key: main\n"
                        + "title: PDF integration test\n",
                StandardCharsets.UTF_8
        );

        Files.writeString(
                configFile,
                "output-directory: target/project-doc\n"
                        + "templates:\n"
                        + "  - name: guide-pdf\n"
                        + "    format: pdf\n"
                        + "    template: project-doc/templates/guide.docx\n"
                        + "    output: guide.pdf\n"
                        + "    data-files:\n"
                        + "      - project-doc/data/guide.yaml\n",
                StandardCharsets.UTF_8
        );

        GenerateMojo mojo = new GenerateMojo();

        setField(mojo, "projectDirectory", projectDirectory.toFile());
        setField(mojo, "configFile", configFile.toFile());
        setField(mojo, "defaultOutputDirectory",
                projectDirectory.resolve("target/default").toFile());
        setField(mojo, "skip", false);
        setField(mojo, "failOnError", true);

        mojo.setLog(createLog());

        mojo.execute();

        assertTrue(
                Files.isRegularFile(outputPdf),
                "The configured PDF output should exist."
        );

        assertTrue(
                Files.size(outputPdf) > 0,
                "The generated PDF should not be empty."
        );

        byte[] signature = new byte[5];

        try (java.io.InputStream input = Files.newInputStream(outputPdf)) {
            assertTrue(
                    input.read(signature) == signature.length,
                    "The generated PDF should contain a file signature."
            );
        }

        assertTrue(
                "%PDF-".equals(new String(signature, StandardCharsets.US_ASCII)),
                "The generated output should have a valid PDF signature."
        );
    }

    private void createDocxTemplate(Path path) throws Exception {
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFParagraph paragraph = document.createParagraph();
            paragraph.createRun().setText("Documentation: ${main.title}");

            try (OutputStream output = Files.newOutputStream(path)) {
                document.write(output);
            }
        }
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

                    if (returnType == boolean.class) {
                        return false;
                    }

                    if (returnType == int.class) {
                        return 0;
                    }

                    if (returnType == long.class) {
                        return 0L;
                    }

                    if (returnType == float.class) {
                        return 0.0f;
                    }

                    if (returnType == double.class) {
                        return 0.0d;
                    }

                    if (returnType == char.class) {
                        return '\0';
                    }

                    return null;
                }
        );
    }
}
