package com.drive.drive.extraction;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Images, read by the Tesseract OCR program (an external tool, installed separately:
 * https://github.com/tesseract-ocr/tesseract). If it isn't installed, the job fails with a clear message.
 */
@Component
public class TesseractExtractor implements TextExtractor {

    private final String command;

    public TesseractExtractor(@Value("${app.extraction.tesseract-command}") String command) {
        this.command = command;
    }

    @Override
    public ExtractionEngine engine() {
        return ExtractionEngine.TESSERACT;
    }

    @Override
    public List<PageText> extract(InputStream content, String language) throws Exception {
        // the language goes on a command line: only letters, _ and + ("eng", "fra+eng")
        String lang = language == null || language.isBlank() ? "eng" : language;
        if (!lang.matches("[a-z_+]{3,40}")) {
            throw new IllegalArgumentException("Invalid OCR language: " + lang);
        }

        Path image = Files.createTempFile("ocr-", ".img");
        try {
            Files.copy(content, image, StandardCopyOption.REPLACE_EXISTING);
            // no shell: the arguments can't be used to run another command
            Process process;
            try {
                process = new ProcessBuilder(command, image.toString(), "stdout", "-l", lang)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
            } catch (IOException e) {
                throw new IllegalStateException("Tesseract is not installed on the server, images can't be read yet");
            }
            String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("OCR took more than 2 minutes");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("Tesseract failed with exit code " + process.exitValue());
            }
            return List.of(new PageText(1, text, null));
        } finally {
            Files.deleteIfExists(image);
        }
    }
}
