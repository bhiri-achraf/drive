package com.drive.drive.permission;

// what a user may do on an item, from nothing to everything. The order matters: each level includes the ones before it
public enum Access {
    NONE,       // can't even know it exists: 404
    VIEWER,     // open, download, list
    COMMENTER,  // + comment
    EDITOR,     // + create inside, upload versions, rename, move, drafts, trash
    OWNER;      // + share, restore, delete forever

    public boolean atLeast(Access needed) {
        return compareTo(needed) >= 0;
    }

    public static Access from(AccessRole role) {
        return valueOf(role.name());
    }

    public static Access max(Access a, Access b) {
        return a.atLeast(b) ? a : b;
    }
}
