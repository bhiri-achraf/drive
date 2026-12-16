package com.drive.drive.extraction;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

// PDFs that contain real text (made by Word, a browser...). A scanned PDF is only images: its pages come out empty
@Component
public class PdfBoxExtractor implements TextExtractor {

    @Override
    public ExtractionEngine engine() {
        return ExtractionEngine.PDFBOX;
    }

    @Override
    public List<PageText> extract(InputStream content, String language) throws Exception {
        try (PDDocument pdf = Loader.loadPDF(new RandomAccessReadBuffer(content))) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<PageText> pages = new ArrayList<>();
            for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(new PageText(page, stripper.getText(pdf), null));
            }
            return pages;
        }
    }
}
