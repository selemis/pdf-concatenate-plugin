package com.selectrix.plugin.impl;

import org.apache.pdfbox.multipdf.PDFMergerUtility;
import com.selectrix.plugin.ActionLogger;
import com.selectrix.plugin.FileAction;
import com.selectrix.plugin.ProcessingContext;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Plugin that concatenates multiple PDF files into a single PDF named "output.pdf".
 * Only processes files that are selected and have .pdf extension.
 */
public class PdfConcatenateAction implements FileAction {

    /**
     * Context class to hold state during PDF concatenation process.
     */
    private static class PdfConcatContext extends ProcessingContext {
        List<File> pdfFiles = new ArrayList<>();
        File outputFile;
    }

    @Override
    public String getActionName() {
        return "Concatenate PDFs";
    }

    @Override
    public String getDescription() {
        return "Concatenates multiple PDF files into a single PDF document named 'output.pdf'";
    }

    @Override
    public ProcessingContext beforeProcessing(ActionLogger logger) throws Exception {
        logger.info("Starting PDF concatenation process...");
        PdfConcatContext context = new PdfConcatContext();
        return context;
    }

    @Override
    public void execute(File file, ProcessingContext contextObj, ActionLogger logger) throws Exception {
        PdfConcatContext context = (PdfConcatContext) contextObj;

        // Collect PDF files (this will be called once per selected file)
        if (file.isFile() && file.getName().toLowerCase().endsWith(".pdf")) {
            context.pdfFiles.add(file);
            logger.info("Added to concatenation queue: " + file.getName());

            // Set output file location based on first PDF's parent directory
            if (context.outputFile == null) {
                context.outputFile = new File(file.getParentFile(), "output.pdf");
            }
        } else if (file.isDirectory()) {
            logger.info("Skipping directory: " + file.getName());
        } else {
            logger.info("Skipping non-PDF file: " + file.getName());
        }
    }

    @Override
    public void afterProcessing(ProcessingContext contextObj, ActionLogger logger) throws Exception {
        PdfConcatContext context = (PdfConcatContext) contextObj;

        if (context.pdfFiles.isEmpty()) {
            logger.error("No PDF files were selected for concatenation");
            return;
        }

        if (context.pdfFiles.size() == 1) {
            logger.info("Only one PDF file selected. Concatenation requires at least 2 files.");
            return;
        }

        File outputFile = context.outputFile;

        // Warn if output file already exists
        if (outputFile.exists()) {
            logger.info("Warning: output.pdf already exists and will be overwritten");
        }

        logger.info("Concatenating " + context.pdfFiles.size() + " PDF files:");
        logger.info("Output file: " + outputFile.getAbsolutePath());

        // Use PDFBox to merge PDFs
        PDFMergerUtility pdfMerger = new PDFMergerUtility();
        pdfMerger.setDestinationFileName(outputFile.getAbsolutePath());

        try {
            for (File pdfFile : context.pdfFiles) {
                logger.info("  + " + pdfFile.getName());
                pdfMerger.addSource(pdfFile);
            }

            pdfMerger.mergeDocuments(null);
            logger.info("PDF concatenation completed successfully!");
            logger.info("Created: " + outputFile.getAbsolutePath());

        } catch (IOException e) {
            logger.error("Failed to concatenate PDFs: " + e.getMessage());
            throw e;
        }
    }
}
