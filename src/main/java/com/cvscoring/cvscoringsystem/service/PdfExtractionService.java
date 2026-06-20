package com.cvscoring.cvscoringsystem.service;

import com.cvscoring.cvscoringsystem.exception.CvScoringException;
import lombok.extern.slf4j.Slf4j;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Service class for extracting text content from PDF files. This class provides methods to validate and process PDF files,
 * ensuring that they are suitable for text extraction and handling any errors that may occur during the process.
 */
@Slf4j
@Service
public class PdfExtractionService {

    private static final int MIN_TEXT_LENGTH = 50;

    /**
     * Extracts text content from a PDF file. Validates the file type and checks for encryption and minimum text length.
     *
     * @param file the MultipartFile representing the uploaded PDF
     * @return the extracted text content from the PDF
     * @throws CvScoringException if the file is invalid, encrypted, or contains insufficient text
     */
    public String extractText(MultipartFile file) {
        validateFile(file);

        try (PDDocument document = Loader.loadPDF(file.getBytes())) {

            if (document.isEncrypted()) {
                throw new CvScoringException("PDF_ENCRYPTED",
                        "File is encrypted and cannot be read: " + file.getOriginalFilename());
            }

            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document).trim();

            if (text.length() < MIN_TEXT_LENGTH) {
                throw new CvScoringException("PDF_EMPTY_TEXT",
                        "Extracted text is too short or empty (possibly contains only images): "
                                + file.getOriginalFilename());
            }

            log.info("Extracted {} characters from: {}", text.length(), file.getOriginalFilename());
            return text;

        } catch (CvScoringException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new CvScoringException("PDF_PARSE_ERROR",
                    "Failed to read the file: " + file.getOriginalFilename(), ex);
        }
    }

    /**
     * Validates the uploaded PDF file.
     *
     * @param file the MultipartFile representing the uploaded PDF
     * @throws CvScoringException if the file is invalid
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CvScoringException("EMPTY_FILE", "File is empty or does not exist");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase().endsWith(".pdf")) {
            throw new CvScoringException("INVALID_FILE_TYPE",
                    "Invalid file type, must be PDF: " + originalName);
        }
    }
}