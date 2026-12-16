package com.drive.drive.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// turns on @Scheduled methods (the text extraction worker)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
