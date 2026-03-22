package com.peraxis.monitoring.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.peraxis.monitoring.aspect.AuditLogAspect;
import com.peraxis.monitoring.filter.CorrelationIdFilter;
import com.peraxis.monitoring.kafka.AuditEventProducer;
import com.peraxis.monitoring.service.ActivityTrackingService;
import com.peraxis.monitoring.service.CustomMetricsService;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Spring Boot AutoConfiguration for the shared monitoring module.
 * Services add this module as a dependency — no additional @Import needed.
 */
@AutoConfiguration
@ComponentScan(basePackages = "com.peraxis.monitoring")
@EnableAspectJAutoProxy
@EnableAsync
public class MonitoringAutoConfiguration {

    /** ObjectMapper with Java 8 time support */
    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

    /** Dedicated thread pool for all async audit/tracking writes */
    @Bean(name = "auditExecutor")
    public Executor auditExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("audit-");
        executor.setRejectedExecutionHandler((r, e) -> {
            // If queue full, drop audit event (never block business logic)
        });
        executor.initialize();
        return executor;
    }

    @Bean
    @ConditionalOnMissingBean
    public CorrelationIdFilter correlationIdFilter() {
        return new CorrelationIdFilter();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditEventProducer auditEventProducer(KafkaTemplate<String, String> kafkaTemplate,
                                                   ObjectMapper objectMapper) {
        return new AuditEventProducer(kafkaTemplate, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditLogAspect auditLogAspect(AuditEventProducer producer, ObjectMapper objectMapper) {
        return new AuditLogAspect(producer, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public CustomMetricsService customMetricsService(MeterRegistry registry) {
        return new CustomMetricsService(registry);
    }
}
