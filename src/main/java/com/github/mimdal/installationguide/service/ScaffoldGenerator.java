package com.github.mimdal.installationguide.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.StandardOpenOption;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFStyle;
import org.apache.poi.xwpf.usermodel.XWPFStyles;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTStyle;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STStyleType;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public class ScaffoldGenerator {

    private static final String RESOURCE_ROOT = "scaffold/";
    private static final List<String> FILES = Arrays.asList(
            "project-doc.yaml",
            "template/installation-guide.md.tmpl",
            "template/installation-guide.html.tmpl",
            "template/installation-guide.docx",
            "data/en/doc-main.yaml",
            "data/en/doc-vault.yaml",
            "data/en/doc-properties.yaml",
            "data/fa/doc-main.yaml",
            "data/fa/doc-vault.yaml",
            "data/fa/doc-properties.yaml",
            "data/ar/doc-main.yaml",
            "data/ar/doc-vault.yaml",
            "data/ar/doc-properties.yaml",
            "data/he/doc-main.yaml",
            "data/he/doc-vault.yaml",
            "data/he/doc-properties.yaml",
            "data/de/doc-main.yaml",
            "data/de/doc-vault.yaml",
            "data/de/doc-properties.yaml",
            "data/fr/doc-main.yaml",
            "data/fr/doc-vault.yaml",
            "data/fr/doc-properties.yaml",
            "data/cn/doc-main.yaml",
            "data/cn/doc-vault.yaml",
            "data/cn/doc-properties.yaml"
    );

    private final ClassLoader classLoader;

    public ScaffoldGenerator() {
        this(ScaffoldGenerator.class.getClassLoader());
    }

    ScaffoldGenerator(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    public Result generate(Path projectDirectory) throws IOException {
        if (projectDirectory == null) {
            throw new IllegalArgumentException("Project directory must not be null.");
        }

        Path targetRoot = projectDirectory.toAbsolutePath().normalize()
                .resolve("project-doc");

        if (Files.exists(targetRoot) && !Files.isDirectory(targetRoot)) {
            throw new IOException(
                    "Scaffold directory exists but is not a directory: " + targetRoot
            );
        }

        int created = 0;
        int skipped = 0;

        for (String relativeFile : FILES) {
            Path target = targetRoot.resolve(relativeFile).normalize();
            if (!target.startsWith(targetRoot)) {
                throw new IOException("Invalid scaffold resource path: " + relativeFile);
            }

            if (Files.exists(target)) {
                if (!Files.isRegularFile(target)) {
                    throw new IOException(
                            "Scaffold target exists but is not a regular file: " + target
                    );
                }
                skipped++;
                continue;
            }

            Path parent = target.getParent();
            if (Files.exists(parent) && !Files.isDirectory(parent)) {
                throw new IOException(
                        "Scaffold parent path exists but is not a directory: " + parent
                );
            }
            Files.createDirectories(parent);

            if ("template/installation-guide.docx".equals(relativeFile)) {
                try (XWPFDocument document = new XWPFDocument()) {
                    document.createStyles();

                    org.apache.poi.xwpf.usermodel.XWPFStyles styles =
                            document.getStyles();
                    org.openxmlformats.schemas.wordprocessingml.x2006.main.CTStyle normalStyle =
                            styles.getCtStyles().addNewStyle();

                    normalStyle.setType(
                            org.openxmlformats.schemas.wordprocessingml.x2006.main.STStyleType.PARAGRAPH
                    );
                    normalStyle.setStyleId("Normal");
                    normalStyle.setDefault(Boolean.TRUE);
                    normalStyle.addNewName().setVal("Normal");

                    org.openxmlformats.schemas.wordprocessingml.x2006.main.CTDocDefaults defaults =
                            styles.getCtStyles().addNewDocDefaults();

                    org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts fonts =
                            defaults.addNewRPrDefault()
                                    .addNewRPr()
                                    .addNewRFonts();

                    fonts.setAscii("Arial");
                    fonts.setHAnsi("Arial");
                    fonts.setEastAsia("SimSun");
                    fonts.setCs("Arial");

                    document.getSettings().getCTSettings().addNewCompat();

                    addParagraphStyle(styles, "Title", "Title", 28, true, "1F4E78", -1);
                    addParagraphStyle(styles, "Subtitle", "Subtitle", 14, false, "666666", -1);
                    addParagraphStyle(styles, "Heading1", "Heading 1", 18, true, "1F4E78", 0);
                    addParagraphStyle(styles, "Heading2", "Heading 2", 14, true, "2F5597", 1);

                    org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr section =
                            document.getDocument().getBody().isSetSectPr()
                                    ? document.getDocument().getBody().getSectPr()
                                    : document.getDocument().getBody().addNewSectPr();

                    org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz pageSize =
                            section.addNewPgSz();
                    pageSize.setW(BigInteger.valueOf(11906));
                    pageSize.setH(BigInteger.valueOf(16838));

                    org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar margins =
                            section.addNewPgMar();
                    margins.setTop(BigInteger.valueOf(1440));
                    margins.setBottom(BigInteger.valueOf(1440));
                    margins.setLeft(BigInteger.valueOf(1440));
                    margins.setRight(BigInteger.valueOf(1440));
                    margins.setHeader(BigInteger.valueOf(720));
                    margins.setFooter(BigInteger.valueOf(720));

                    document.createParagraph()
                            .createRun()
                            .setText("${main.document.title}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.document.subtitle}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.document.version}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.introduction.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.introduction.body}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.environment.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.environment.description}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.step1-heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.step1-body}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.step2-heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.step2-body}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.step3-heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.installation.step3-body}");

                    document.createParagraph()
                            .createRun()
                            .setText("${vault.vault.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${vault.vault.intro}");

                    document.createParagraph()
                            .createRun()
                            .setText("${vault.vault.database.username}");

                    document.createParagraph()
                            .createRun()
                            .setText("${vault.vault.database.password}");

                    document.createParagraph()
                            .createRun()
                            .setText("${vault.vault.authentication.client-secret}");

                    document.createParagraph()
                            .createRun()
                            .setText("${properties.properties.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${properties.properties.description}");

                    document.createParagraph()
                            .createRun()
                            .setText("${properties.properties.sections.0.heading}");

                    org.apache.poi.xwpf.usermodel.XWPFTable table =
                            document.createTable(4, 3);

                    String[][] tableValues = {
                            {"Property", "Example value", "Description"},
                            {"${properties.properties.sections.0.items.0.name}",
                             "${properties.properties.sections.0.items.0.value}",
                             "${properties.properties.sections.0.items.0.description}"},
                            {"${properties.properties.sections.0.items.1.name}",
                             "${properties.properties.sections.0.items.1.value}",
                             "${properties.properties.sections.0.items.1.description}"},
                            {"${properties.properties.sections.1.items.0.name}",
                             "${properties.properties.sections.1.items.0.value}",
                             "${properties.properties.sections.1.items.0.description}"}
                    };

                    for (int row = 0; row < tableValues.length; row++) {
                        for (int column = 0; column < tableValues[row].length; column++) {
                            table.getRow(row).getCell(column)
                                    .setText(tableValues[row][column]);
                        }
                    }

                    document.createParagraph()
                            .createRun()
                            .setText("${main.troubleshooting.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.troubleshooting.question}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.troubleshooting.answer}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.references.heading}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.references.name}");

                    document.createParagraph()
                            .createRun()
                            .setText("${main.references.url}");

                    applyDocxFormatting(document);

                    try (OutputStream output = Files.newOutputStream(
                            target,
                            StandardOpenOption.CREATE_NEW,
                            StandardOpenOption.WRITE)) {
                        document.write(output);
                    }

                    created++;
                } catch (java.nio.file.FileAlreadyExistsException exception) {
                    skipped++;
                }
                continue;
            }

            try (InputStream input = classLoader.getResourceAsStream(
                    RESOURCE_ROOT + relativeFile)) {
                if (input == null) {
                    throw new IOException(
                            "Scaffold resource is missing from the plugin: "
                                    + RESOURCE_ROOT + relativeFile
                    );
                }

                try {
                    Files.copy(input, target);
                    created++;
                } catch (java.nio.file.FileAlreadyExistsException exception) {
                    skipped++;
                }
            }
        }

        return new Result(targetRoot, created, skipped);
    }

    private void addParagraphStyle(
            XWPFStyles styles,
            String styleId,
            String name,
            int fontSize,
            boolean bold,
            String color,
            int outlineLevel
    ) {
        CTStyle style = CTStyle.Factory.newInstance();
        style.setType(STStyleType.PARAGRAPH);
        style.setStyleId(styleId);
        style.addNewName().setVal(name);
        style.addNewBasedOn().setVal("Normal");

        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr runProperties =
                style.addNewRPr();
        org.openxmlformats.schemas.wordprocessingml.x2006.main.CTFonts fonts =
                runProperties.addNewRFonts();
        fonts.setAscii("Arial");
        fonts.setHAnsi("Arial");
        fonts.setEastAsia("SimSun");
        fonts.setCs("Arial");

        runProperties.addNewSz().setVal(BigInteger.valueOf(fontSize * 2L));
        runProperties.addNewSzCs().setVal(BigInteger.valueOf(fontSize * 2L));
        runProperties.addNewColor().setVal(color);

        if (bold) {
            runProperties.addNewB();
            runProperties.addNewBCs();
        }

        if (outlineLevel >= 0) {
            style.addNewPPr()
                    .addNewOutlineLvl()
                    .setVal(BigInteger.valueOf(outlineLevel));
        }

        styles.addStyle(new XWPFStyle(style));
    }

    private void applyDocxFormatting(XWPFDocument document) {
        List<org.apache.poi.xwpf.usermodel.XWPFParagraph> paragraphs =
                document.getParagraphs();

        String[] styles = {
                "Title",
                "Subtitle",
                "Normal",
                "Heading1",
                "Normal",
                "Heading1",
                "Normal",
                "Heading1",
                "Heading2",
                "Normal",
                "Heading2",
                "Normal",
                "Heading2",
                "Normal",
                "Heading1",
                "Normal",
                "Normal",
                "Normal",
                "Normal",
                "Heading1",
                "Normal",
                "Heading2",
                "Heading1",
                "Heading2",
                "Normal",
                "Heading1",
                "Normal",
                "Normal"
        };

        if (paragraphs.size() != styles.length) {
            throw new IllegalStateException(
                    "Unexpected DOCX scaffold paragraph count: " + paragraphs.size()
            );
        }

        for (int index = 0; index < styles.length; index++) {
            paragraphs.get(index).setStyle(styles[index]);
        }
    }

    public static class Result {
        private final Path directory;
        private final int created;
        private final int skipped;

        public Result(Path directory, int created, int skipped) {
            this.directory = directory;
            this.created = created;
            this.skipped = skipped;
        }

        public Path getDirectory() {
            return directory;
        }

        public int getCreated() {
            return created;
        }

        public int getSkipped() {
            return skipped;
        }
    }
}
