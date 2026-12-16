package com.drive.drive.extraction;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

/**
 * One way of reading text out of a file. Today: PDFBox (PDFs with real text) and Tesseract (images).
 * Adding Google Vision or AWS Textract later = one more class implementing this, nothing else changes.
 */
public interface TextExtractor {

    ExtractionEngine engine();

    List<PageText> extract(InputStream content, String language) throws Exception;

    // confidence: 0-100 for OCR, null when the text is exact (PDF text)
    record PageText(int pageNumber, String content, BigDecimal confidence) {
    }
}
