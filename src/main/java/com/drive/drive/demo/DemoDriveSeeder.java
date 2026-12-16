package com.drive.drive.demo;

import com.drive.drive.common.config.AppProperties;
import com.drive.drive.file.FileService;
import com.drive.drive.item.FolderRequest;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemRepository;
import com.drive.drive.item.ItemService;
import com.drive.drive.item.ItemType;
import com.drive.drive.user.UserEntity;
import com.drive.drive.user.UserRepository;
import com.drive.drive.user.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The public demo: demo@demo.com / demo1234, role VIEWER (read-only, see SecurityConfig).
 * At each start it copies app.demo.seed-dir into the demo account's My Drive:
 * a sub-folder becomes a drive folder, a file is uploaded. What is already there is kept;
 * a file whose size changed (a new CV) gets a new version, so its history stays visible.
 * Turned on with app.demo.enabled=true (DEMO_ENABLED=true on the server).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnBooleanProperty("app.demo.enabled")
public class DemoDriveSeeder implements ApplicationRunner {

    static final String EMAIL = "demo@demo.com";
    static final String PASSWORD = "demo1234";

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ItemRepository itemRepository;
    private final ItemService itemService;
    private final FileService fileService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        UserEntity demo = demoUser();
        Path root = Path.of(properties.demo().seedDir());
        if (!Files.isDirectory(root)) {
            log.warn("Demo seed folder {} not found: the demo drive stays as it is", root.toAbsolutePath());
            return;
        }
        int[] added = {0};
        copyFolder(demo.getId(), root, null, added);
        log.info("Demo drive is ready for {} ({} files or folders added or updated)", EMAIL, added[0]);
    }

    // creates the account, or puts back its password and role in case someone changed them
    private UserEntity demoUser() {
        UserEntity user = userRepository.findByEmail(EMAIL).orElseGet(UserEntity::new);
        if (user.getId() == null) {
            user.setEmail(EMAIL);
            user.setFullName("Demo visitor");
        }
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(UserRole.VIEWER);
        user.setActive(true);
        return userRepository.save(user);
    }

    private void copyFolder(Long userId, Path dir, Long parentId, int[] added) throws IOException {
        for (Path path : sortedChildren(dir)) {
            String name = path.getFileName().toString();
            if (name.startsWith(".")) {
                continue; // .gitkeep, .DS_Store...
            }
            Optional<ItemEntity> existing = find(userId, parentId, name);

            if (Files.isDirectory(path)) {
                Long folderId = existing.filter(i -> i.getType() == ItemType.FOLDER).map(ItemEntity::getId)
                        .orElseGet(() -> {
                            added[0]++;
                            return itemService.createFolder(userId, new FolderRequest(name, parentId)).id();
                        });
                copyFolder(userId, path, folderId, added);
            } else if (existing.isEmpty()) {
                fileService.upload(userId, parentId, new PathMultipartFile(path));
                added[0]++;
            } else if (changed(existing.get(), path)) {
                fileService.addVersion(userId, existing.get().getId(), new PathMultipartFile(path), "Updated");
                added[0]++;
            }
        }
    }

    private Optional<ItemEntity> find(Long userId, Long parentId, String name) {
        return parentId == null
                ? itemRepository.findByOwnerIdAndParentIsNullAndNameIgnoreCaseAndTrashedAtIsNull(userId, name)
                : itemRepository.findByParentIdAndNameIgnoreCaseAndTrashedAtIsNull(parentId, name);
    }

    private static boolean changed(ItemEntity item, Path path) throws IOException {
        return item.getType() == ItemType.FILE
                && item.getCurrentVersion() != null
                && item.getCurrentVersion().getStoredObject().getSizeBytes() != Files.size(path);
    }

    private static List<Path> sortedChildren(Path dir) throws IOException {
        try (Stream<Path> children = Files.list(dir)) {
            return children.sorted(Comparator.comparing(Path::toString)).toList();
        }
    }
}
