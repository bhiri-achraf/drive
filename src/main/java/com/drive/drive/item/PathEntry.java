package com.drive.drive.item;

// one folder in the breadcrumb: just enough to show it and link to it
public record PathEntry(Long id, String name) {

    public static PathEntry from(ItemEntity folder) {
        return new PathEntry(folder.getId(), folder.getName());
    }
}