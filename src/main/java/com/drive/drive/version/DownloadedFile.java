package com.drive.drive.version;

import java.io.InputStream;

// everything the controller needs to send a file: the bytes come as a stream, never fully in memory
public record DownloadedFile(String name, String mimeType, long sizeBytes, InputStream content) {
}
