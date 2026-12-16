package com.drive.drive.item;

import com.drive.drive.common.exception.BadRequestException;

// the rules for a file or folder name, shared by folders, uploads and renames
public final class ItemNames {

    private ItemNames() {
    }

    // trims the name, and refuses anything that could look like a path
    public static String clean(String raw) {
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..")
                || name.contains("/") || name.contains("\\") || name.length() > 255) {
            throw new BadRequestException("Invalid name: it can't be empty, '.', '..', longer than 255, or contain / or \\");
        }
        return name;
    }

    // some browsers send "C:\Users\me\report.pdf": keep only the last part
    public static String fromUpload(String originalFilename) {
        String name = originalFilename == null ? "" : originalFilename;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        return clean(name);
    }
}
