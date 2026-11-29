package com.github.mimdal.installationguide.service;

import org.docx4j.Docx4J;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Converts a rendered DOCX document into PDF.
 *
 * The DOCX document must already have its template placeholders resolved.
 */
public class PdfTemplateRenderer {

    public void render(Path docxFile, Path outputFile) throws IOException {
        if (docxFile == null) {
            throw new IllegalArgumentException("DOCX file must not be null.");
        }

        if (outputFile == null) {
            throw new IllegalArgumentException("PDF output file must not be null.");
        }

        if (!Files.isRegularFile(docxFile)) {
            throw new IOException(
                    "DOCX input file does not exist or is not a regular file: "
                            + docxFile
            );
        }

        Path absoluteOutput = outputFile.toAbsolutePath();
        Path outputDirectory = absoluteOutput.getParent();

        if (outputDirectory == null) {
            throw new IOException(
                    "PDF output directory cannot be determined: " + outputFile
            );
        }

        Files.createDirectories(outputDirectory);

        Path temporaryFile = Files.createTempFile(
                outputDirectory,
                "project-doc-",
                ".pdf.tmp"
        );

        try {
            WordprocessingMLPackage document =
                    WordprocessingMLPackage.load(docxFile.toFile());

            try (OutputStream outputStream =
                         Files.newOutputStream(temporaryFile)) {
                Docx4J.toPDF(document, outputStream);
            }

            if (!Files.isRegularFile(temporaryFile)
                    || Files.size(temporaryFile) == 0) {
                throw new IOException(
                        "PDF conversion produced an empty output file."
                );
            }

            replaceOutput(temporaryFile, absoluteOutput);

        } catch (Exception exception) {
            if (exception instanceof IOException) {
                throw (IOException) exception;
            }

            throw new IOException(
                    "Failed to convert DOCX to PDF: " + docxFile,
                    exception
            );
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private void replaceOutput(Path temporaryFile, Path outputFile)
            throws IOException {
        try {
            Files.move(
                    temporaryFile,
                    outputFile,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(
                    temporaryFile,
                    outputFile,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }
}
