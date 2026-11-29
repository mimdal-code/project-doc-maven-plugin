package com.github.mimdal.installationguide.service;

import org.apache.poi.xwpf.usermodel.IBody;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DocxTemplateRenderer {

    private static final Pattern PLACEHOLDER =
            Pattern.compile("\\$\\{([^{}]+)}");

    public void render(
            Path templateFile,
            Path outputFile,
            Map<String, Object> dataModel
    ) throws IOException {

        if (templateFile == null) {
            throw new IllegalArgumentException(
                    "DOCX template file must not be null."
            );
        }

        if (outputFile == null) {
            throw new IllegalArgumentException(
                    "DOCX output file must not be null."
            );
        }

        if (dataModel == null) {
            throw new IllegalArgumentException(
                    "DOCX data model must not be null."
            );
        }

        Path absoluteOutput = outputFile.toAbsolutePath().normalize();
        Path parent = absoluteOutput.getParent();

        if (parent == null) {
            throw new IOException(
                    "Unable to determine output directory for: " + outputFile
            );
        }

        Files.createDirectories(parent);

        Path temporaryFile = Files.createTempFile(
                parent,
                "docx-",
                ".tmp"
        );

        boolean completed = false;

        try {
            try (InputStream input = Files.newInputStream(templateFile);
                 XWPFDocument document = new XWPFDocument(input)) {

                renderBody(document, dataModel);

                for (XWPFHeader header : document.getHeaderList()) {
                    renderBody(header, dataModel);
                }

                for (XWPFFooter footer : document.getFooterList()) {
                    renderBody(footer, dataModel);
                }

                try (OutputStream output =
                             Files.newOutputStream(temporaryFile)) {
                    document.write(output);
                }
            }

            replaceOutput(temporaryFile, absoluteOutput);
            completed = true;

        } finally {
            if (!completed) {
                Files.deleteIfExists(temporaryFile);
            }
        }
    }

    private void renderBody(
            IBody body,
            Map<String, Object> dataModel
    ) throws IOException {

        for (IBodyElement element : body.getBodyElements()) {

            if (element instanceof XWPFParagraph) {
                renderParagraph(
                        (XWPFParagraph) element,
                        dataModel
                );

            } else if (element instanceof XWPFTable) {
                renderTable(
                        (XWPFTable) element,
                        dataModel
                );
            }
        }
    }

    private void renderTable(
            XWPFTable table,
            Map<String, Object> dataModel
    ) throws IOException {

        for (org.apache.poi.xwpf.usermodel.XWPFTableRow row
                : table.getRows()) {

            for (XWPFTableCell cell : row.getTableCells()) {

                for (XWPFParagraph paragraph : cell.getParagraphs()) {
                    renderParagraph(paragraph, dataModel);
                }

                for (XWPFTable nestedTable : cell.getTables()) {
                    renderTable(nestedTable, dataModel);
                }
            }
        }
    }

    private void renderParagraph(
            XWPFParagraph paragraph,
            Map<String, Object> dataModel
    ) throws IOException {

        List<XWPFRun> runs = paragraph.getRuns();

        if (runs.isEmpty()) {
            return;
        }

        List<String> runTexts = new ArrayList<>();
        StringBuilder paragraphText = new StringBuilder();

        for (XWPFRun run : runs) {
            String text = run.getText(0);

            if (text == null) {
                text = "";
            }

            runTexts.add(text);
            paragraphText.append(text);
        }

        String originalText = paragraphText.toString();
        Matcher matcher = PLACEHOLDER.matcher(originalText);

        List<Replacement> replacements = new ArrayList<>();

        while (matcher.find()) {
            String expression = matcher.group(1).trim();

            if (expression.isEmpty()) {
                throw new IOException(
                        "Empty placeholder in DOCX paragraph."
                );
            }

            Object value = resolveValue(expression, dataModel);

            if (value == null) {
                throw new IOException(
                        "Unable to resolve DOCX placeholder: ${"
                                + expression + "}"
                );
            }

            replacements.add(new Replacement(
                    matcher.start(),
                    matcher.end(),
                    String.valueOf(value)
            ));
        }

        if (replacements.isEmpty()) {
            return;
        }

        for (int i = replacements.size() - 1; i >= 0; i--) {
            Replacement replacement = replacements.get(i);

            replaceAcrossRuns(
                    runs,
                    runTexts,
                    replacement.start,
                    replacement.end,
                    replacement.value
            );
        }

        for (int i = 0; i < runs.size(); i++) {
            XWPFRun run = runs.get(i);
            String text = runTexts.get(i);

            run.setText(text, 0);
        }
    }

    private void replaceAcrossRuns(
            List<XWPFRun> runs,
            List<String> runTexts,
            int start,
            int end,
            String replacement
    ) {

        Position startPosition = locate(runTexts, start, true);
        Position endPosition = locate(runTexts, end, false);

        if (startPosition.runIndex == endPosition.runIndex) {
            String text = runTexts.get(startPosition.runIndex);

            runTexts.set(
                    startPosition.runIndex,
                    text.substring(0, startPosition.offset)
                            + replacement
                            + text.substring(endPosition.offset)
            );

            return;
        }

        String firstText = runTexts.get(startPosition.runIndex);
        String lastText = runTexts.get(endPosition.runIndex);

        runTexts.set(
                startPosition.runIndex,
                firstText.substring(0, startPosition.offset) + replacement
        );

        for (int i = startPosition.runIndex + 1;
             i < endPosition.runIndex;
             i++) {
            runTexts.set(i, "");
        }

        runTexts.set(
                endPosition.runIndex,
                lastText.substring(endPosition.offset)
        );
    }

    private Position locate(
            List<String> runTexts,
            int absoluteOffset,
            boolean preferNextRun
    ) {

        int remaining = absoluteOffset;

        for (int i = 0; i < runTexts.size(); i++) {
            int length = runTexts.get(i).length();

            if (remaining < length) {
                return new Position(i, remaining);
            }

            if (remaining == length) {
                if (preferNextRun && i + 1 < runTexts.size()) {
                    return new Position(i + 1, 0);
                }

                return new Position(i, length);
            }

            remaining -= length;
        }

        int lastIndex = runTexts.size() - 1;

        return new Position(
                lastIndex,
                runTexts.get(lastIndex).length()
        );
    }

    private Object resolveValue(
            String expression,
            Map<String, Object> dataModel
    ) {

        String[] parts = expression.split("\\.");
        Object current = dataModel;

        for (String part : parts) {

            if (!(current instanceof Map<?, ?>)) {
                return null;
            }

            current = ((Map<?, ?>) current).get(part);

            if (current == null) {
                return null;
            }
        }

        return current;
    }

    private void replaceOutput(
            Path temporaryFile,
            Path outputFile
    ) throws IOException {

        try {
            Files.move(
                    temporaryFile,
                    outputFile,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(
                    temporaryFile,
                    outputFile,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    private static final class Position {

        private final int runIndex;
        private final int offset;

        private Position(int runIndex, int offset) {
            this.runIndex = runIndex;
            this.offset = offset;
        }
    }

    private static final class Replacement {

        private final int start;
        private final int end;
        private final String value;

        private Replacement(int start, int end, String value) {
            this.start = start;
            this.end = end;
            this.value = value;
        }
    }
}
