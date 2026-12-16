package com.drive.drive.storage;

// what StorageService.save returns: where the bytes are, how many, and their fingerprint
public record StoredFile(String key, long sizeBytes, String checksumSha256) {
}
