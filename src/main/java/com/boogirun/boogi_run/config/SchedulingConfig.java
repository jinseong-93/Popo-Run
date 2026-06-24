package com.boogirun.boogi_run.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// 공공데이터 일일 갱신 배치(@Scheduled) 활성화
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
