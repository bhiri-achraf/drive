package com.drive.drive.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * The only class that touches the disk. To move to S3 one day, only this class changes.
 * Files are named by a random UUID, never by the user's file name: two "report.pdf" never collide,
 * and a name like "../../x" can't escape the folder.
 */
@Service
public class StorageService {

    private final Path root;

    public StorageService(@Value("${app.storage.root}") String root) throws IOException {
        this.root = Path.of(root).toAbsolutePath().normalize();
        Files.createDirectories(this.root.resolve("tmp"));
    }

    // copies the bytes to disk, measuring the size and the SHA-256 on the way (one single read)
    public StoredFile save(InputStream in) {
        Path tmp = null;
        try {
            tmp = Files.createTempFile(root.resolve("tmp"), "upload-", ".part");
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            long size;
            try (InputStream digesting = new DigestInputStream(in, sha)) {
                size = Files.copy(digesting, tmp, StandardCopyOption.REPLACE_EXISTING);
            }
            // only a complete file gets its final name: a crash mid-upload leaves junk in tmp/, never a half file
            String key = UUID.randomUUID().toString();
            Path target = pathOf(key);
            Files.createDirectories(target.getParent());
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
            return new StoredFile(key, size, HexFormat.of().formatHex(sha.digest()));
        } catch (IOException e) {
            deleteQuietly(tmp);
            throw new UncheckedIOException("Could not save the file", e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }

    public InputStream open(String key) {
        try {
            return Files.newInputStream(pathOf(key));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the file " + key, e);
        }
    }

    public void delete(String key) {
        deleteQuietly(pathOf(key));
    }

    // "3f2a...": stored as root/3f/3f2a..., so no folder ends up with millions of files
    private Path pathOf(String key) {
        Path path = root.resolve(key.substring(0, 2)).resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return path;
    }

    private static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // a leftover file wastes space but breaks nothing
        }
    }
}
