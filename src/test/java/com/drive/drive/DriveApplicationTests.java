package com.drive.drive;

import com.drive.drive.common.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole app, on the local database (docker compose up -d) with the settings of .env:
 * Flyway runs, Hibernate validates every entity against the tables, the settings bind.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DriveApplicationTests {

    @Autowired
    AppProperties properties;

    @Autowired
    MockMvc mvc;

    @Test
    void settingsAreBoundWithTheirUnits() {
        assertThat(properties.jwt().accessTokenMinutes()).isEqualTo(Duration.ofMinutes(15));
        assertThat(properties.refreshTokenDays()).isEqualTo(Duration.ofDays(30));
        assertThat(properties.invitationDays()).isEqualTo(Duration.ofDays(7));
        assertThat(properties.extraction().pollMs()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void healthIsPublicAndUp_withoutDetails() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void otherActuatorEndpointsAreNotExposed() throws Exception {
        // env, beans, heapdump... would leak secrets: only health is on the web
        mvc.perform(get("/actuator/env")).andExpect(status().is4xxClientError());
    }
}
