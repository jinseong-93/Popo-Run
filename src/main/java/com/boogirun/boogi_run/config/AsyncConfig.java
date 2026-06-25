package com.boogirun.boogi_run.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// API 호출 이력 비동기 저장(@Async) 활성화
@Configuration
@EnableAsync
public class AsyncConfig {
}
