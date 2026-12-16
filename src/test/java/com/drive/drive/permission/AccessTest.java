package com.drive.drive.permission;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccessTest {

    @Test
    void eachLevelIncludesTheOnesBelow() {
        assertThat(Access.OWNER.atLeast(Access.EDITOR)).isTrue();
        assertThat(Access.EDITOR.atLeast(Access.EDITOR)).isTrue();
        assertThat(Access.COMMENTER.atLeast(Access.VIEWER)).isTrue();
        assertThat(Access.VIEWER.atLeast(Access.COMMENTER)).isFalse();
        assertThat(Access.NONE.atLeast(Access.VIEWER)).isFalse();
    }

    @Test
    void max_keepsTheHighest_soTheBestInheritedRoleWins() {
        assertThat(Access.max(Access.VIEWER, Access.EDITOR)).isEqualTo(Access.EDITOR);
        assertThat(Access.max(Access.OWNER, Access.NONE)).isEqualTo(Access.OWNER);
        assertThat(Access.max(Access.NONE, Access.NONE)).isEqualTo(Access.NONE);
    }

    @Test
    void from_mapsEverySharingRole() {
        for (AccessRole role : AccessRole.values()) {
            assertThat(Access.from(role).name()).isEqualTo(role.name());
        }
    }
}
