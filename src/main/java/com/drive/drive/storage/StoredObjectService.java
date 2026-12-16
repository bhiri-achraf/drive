package com.drive.drive.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.InputStream;
import java.util.Collection;
import java.util.List;

/**
 * Keeps the disk and the stored_object table in step. The database can roll back, the disk can't,
 * so every disk change is tied to the end of the transaction:
 * - a new file is deleted again if the transaction fails
 * - an unused file is deleted only once the transaction has committed
 */
@Service
@RequiredArgsConstructor
public class StoredObjectService {

    private final StorageService storageService;
    private final StoredObjectRepository storedObjectRepository;

    @Transactional
    public StoredObjectEntity store(InputStream in, String mimeType) {
        StoredFile file = storageService.save(in);

        // the same bytes are already stored (same SHA-256): keep one copy, reuse the row
        var same = storedObjectRepository.findByChecksumSha256(file.checksumSha256());
        if (same.isPresent()) {
            storageService.delete(file.key());
            return same.get();
        }

        afterCompletion(false, file.key());
        StoredObjectEntity object = new StoredObjectEntity();
        object.setStorageKey(file.key());
        object.setChecksumSha256(file.checksumSha256());
        object.setMimeType(cleanMimeType(mimeType));
        object.setSizeBytes(file.sizeBytes());
        return storedObjectRepository.save(object);
    }

    public InputStream open(StoredObjectEntity object) {
        return storageService.open(object.getStorageKey());
    }

    // after a "delete forever": remove the files nobody uses anymore
    @Transactional
    public void deleteUnused(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        List<StoredObjectEntity> unused = storedObjectRepository.findUnused(ids);
        if (unused.isEmpty()) {
            return;
        }
        storedObjectRepository.deleteByIds(unused.stream().map(StoredObjectEntity::getId).toList());
        unused.forEach(o -> afterCompletion(true, o.getStorageKey()));
    }

    // onCommit = true: delete the file if the transaction commits; false: delete it if it rolls back
    private void afterCompletion(boolean onCommit, String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if ((status == STATUS_COMMITTED) == onCommit) {
                    storageService.delete(key);
                }
            }
        });
    }

    // the client says what type the file is: keep it only if it's a valid "type/subtype"
    private static String cleanMimeType(String mimeType) {
        try {
            if (mimeType != null && mimeType.length() <= 150) {
                return org.springframework.http.MediaType.parseMediaType(mimeType).toString();
            }
        } catch (org.springframework.util.InvalidMimeTypeException | org.springframework.http.InvalidMediaTypeException ignored) {
            // falls through
        }
        return "application/octet-stream";
    }
}
