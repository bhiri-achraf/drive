package com.drive.drive.item;

import com.drive.drive.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemNamesTest {

    @Test
    void clean_trimsSpaces() {
        assertThat(ItemNames.clean("  Report 2026.pdf  ")).isEqualTo("Report 2026.pdf");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", ".", "..", "a/b", "a\\b", "../etc/passwd"})
    void clean_refusesNamesThatCouldBePaths(String name) {
        assertThatThrownBy(() -> ItemNames.clean(name)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void clean_refusesMoreThan255Characters() {
        assertThat(ItemNames.clean("a".repeat(255))).hasSize(255);
        assertThatThrownBy(() -> ItemNames.clean("a".repeat(256))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void fromUpload_keepsOnlyTheFileName() {
        assertThat(ItemNames.fromUpload("C:\\Users\\me\\report.pdf")).isEqualTo("report.pdf");
        assertThat(ItemNames.fromUpload("photos/2026/beach.jpg")).isEqualTo("beach.jpg");
        assertThat(ItemNames.fromUpload("notes.txt")).isEqualTo("notes.txt");
    }

    @Test
    void fromUpload_refusesAPathEndingWithASlash() {
        assertThatThrownBy(() -> ItemNames.fromUpload("folder/")).isInstanceOf(BadRequestException.class);
    }
}
