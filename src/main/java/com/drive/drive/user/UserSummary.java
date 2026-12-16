package com.drive.drive.user;

// the little "person" shown next to a comment, a version or an activity
public record UserSummary(Long id, String fullName, String email) {

    public static UserSummary from(UserEntity user) {
        return user == null ? null : new UserSummary(user.getId(), user.getFullName(), user.getEmail());
    }
}
