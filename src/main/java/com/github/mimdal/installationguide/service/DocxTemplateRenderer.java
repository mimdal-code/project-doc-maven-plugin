package com.github.mimdal.installationguide.service;

import org.apache.poi.xwpf.usermodel.IBody;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STJc;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.xmlbeans.XmlCursor;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTText;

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
        render(templateFile, outputFile, dataModel, "ltr");
    }

    public void render(
            Path templateFile,
            Path outputFile,
            Map<String, Object> dataModel,
            String direction
    ) throws IOException {

        if (direction == null
                || (!"ltr".equalsIgnoreCase(direction.trim())
                && !"rtl".equalsIgnoreCase(direction.trim()))) {
            throw new IllegalArgumentException(
                    "Template direction must be 'ltr' or 'rtl'.");
        }

        boolean rtl = "rtl".equalsIgnoreCase(direction.trim());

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

                renderBody(document, dataModel, rtl);

                for (XWPFHeader header : document.getHeaderList()) {
                    renderBody(header, dataModel, rtl);
                }

                for (XWPFFooter footer : document.getFooterList()) {
                    renderBody(footer, dataModel, rtl);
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
            Map<String, Object> dataModel,
            boolean rtl
    ) throws IOException {

        for (IBodyElement element : body.getBodyElements()) {

            if (element instanceof XWPFParagraph) {
                renderParagraph((XWPFParagraph) element, dataModel, rtl);

            } else if (element instanceof XWPFTable) {
                renderTable((XWPFTable) element, dataModel, rtl);
            }
        }
    }

    private void renderTable(
            XWPFTable table,
            Map<String, Object> dataModel,
            boolean rtl
    ) throws IOException {

        for (org.apache.poi.xwpf.usermodel.XWPFTableRow row
                : table.getRows()) {

            for (XWPFTableCell cell : row.getTableCells()) {

                for (XWPFParagraph paragraph : cell.getParagraphs()) {
                    renderParagraph(paragraph, dataModel, rtl);
                }

                for (XWPFTable nestedTable : cell.getTables()) {
                    renderTable(nestedTable, dataModel, rtl);
                }
            }
        }
    }

    private void renderParagraph(
            XWPFParagraph paragraph,
            Map<String, Object> dataModel,
            boolean rtl
    ) throws IOException {

        List<TextNode> segment = new ArrayList<>();

        for (XWPFRun run : paragraph.getRuns()) {
            try (XmlCursor cursor = run.getCTR().newCursor()) {
                if (!cursor.toFirstChild()) {
                    continue;
                }

                do {
                    javax.xml.namespace.QName name = cursor.getName();
                    String localName = name == null
                            ? null
                            : name.getLocalPart();

                    if ("rPr".equals(localName)) {
                        continue;
                    }

                    if ("t".equals(localName)) {
                        Object object = cursor.getObject();

                        if (!(object instanceof CTText)) {
                            throw new IOException(
                                    "Unable to access DOCX text element."
                            );
                        }

                        CTText textNode = (CTText) object;

                        segment.add(new TextNode(
                                textNode,
                                textNode.getStringValue()
                        ));
                    } else {
                        renderTextSegment(segment, dataModel);
                        segment.clear();
                    }
                } while (cursor.toNextSibling());
            }
        }

        renderTextSegment(segment, dataModel);

        if (rtl) {
            applyRightToLeft(paragraph);
        }
    }

    private void renderTextSegment(
            List<TextNode> nodes,
            Map<String, Object> dataModel
    ) throws IOException {

        if (nodes.isEmpty()) {
            return;
        }

        StringBuilder text = new StringBuilder();

        for (TextNode node : nodes) {
            text.append(node.text);
        }

        Matcher matcher = PLACEHOLDER.matcher(text.toString());
        List<Replacement> replacements = new ArrayList<>();

        while (matcher.find()) {
            String expression = matcher.group(1).trim();

            if (expression.isEmpty()) {
                throw new IOException("Empty placeholder in DOCX paragraph.");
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

        List<String> nodeTexts = new ArrayList<>();

        for (TextNode node : nodes) {
            nodeTexts.add(node.text);
        }

        for (int i = replacements.size() - 1; i >= 0; i--) {
            Replacement replacement = replacements.get(i);

            Position startPosition = locate(nodeTexts, replacement.start, true);
            Position endPosition = locate(nodeTexts, replacement.end, false);

            if (startPosition.runIndex == endPosition.runIndex) {
                String value = nodeTexts.get(startPosition.runIndex);

                nodeTexts.set(
                        startPosition.runIndex,
                        value.substring(0, startPosition.offset)
                                + replacement.value
                                + value.substring(endPosition.offset)
                );
                continue;
            }

            String first = nodeTexts.get(startPosition.runIndex);
            String last = nodeTexts.get(endPosition.runIndex);

            nodeTexts.set(
                    startPosition.runIndex,
                    first.substring(0, startPosition.offset)
                            + replacement.value
            );

            for (int j = startPosition.runIndex + 1;
                 j < endPosition.runIndex;
                 j++) {
                nodeTexts.set(j, "");
            }

            nodeTexts.set(
                    endPosition.runIndex,
                    last.substring(endPosition.offset)
            );
        }

        for (int i = 0; i < nodes.size(); i++) {
            nodes.get(i).node.setStringValue(nodeTexts.get(i));
        }
    }

    private Position locate(
            List<String> texts,
            int absoluteOffset,
            boolean preferNextNode
    ) {

        int remaining = absoluteOffset;

        for (int i = 0; i < texts.size(); i++) {
            int length = texts.get(i).length();

            if (remaining < length) {
                return new Position(i, remaining);
            }

            if (remaining == length) {
                if (preferNextNode && i + 1 < texts.size()) {
                    return new Position(i + 1, 0);
                }

                return new Position(i, length);
            }

            remaining -= length;
        }

        int lastIndex = texts.size() - 1;

        return new Position(lastIndex, texts.get(lastIndex).length());
    }

    private static final class TextNode {
        private final CTText node;
        private final String text;

        private TextNode(CTText node, String text) {
            this.node = node;
            this.text = text == null ? "" : text;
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

    private Object resolveValue(
            String expression,
            Map<String, Object> dataModel
    ) {

        String[] parts = expression.split("\\.");
        Object current = dataModel;

        for (String part : parts) {

            if (current instanceof Map<?, ?>) {
                current = ((Map<?, ?>) current).get(part);

            } else if (current instanceof java.util.List<?>) {
                int index;

                try {
                    index = Integer.parseInt(part);
                } catch (NumberFormatException exception) {
                    return null;
                }

                java.util.List<?> values = (java.util.List<?>) current;

                if (index < 0 || index >= values.size()) {
                    return null;
                }

                current = values.get(index);

            } else {
                return null;
            }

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



    private void applyRightToLeft(XWPFParagraph paragraph) {
        CTPPr paragraphProperties = paragraph.getCTP().isSetPPr()
                ? paragraph.getCTP().getPPr()
                : paragraph.getCTP().addNewPPr();

        if (!paragraphProperties.isSetBidi()) {
            paragraphProperties.addNewBidi();
        }

        if (!paragraphProperties.isSetJc()) {
            paragraphProperties.addNewJc();
        }

        paragraphProperties.getJc().setVal(STJc.RIGHT);

        for (XWPFRun run : paragraph.getRuns()) {
            CTRPr runProperties = run.getCTR().isSetRPr()
                    ? run.getCTR().getRPr()
                    : run.getCTR().addNewRPr();

            runProperties.addNewRtl();
        }
    }
}
