package io.github.weepwood.auditkit.spring.config;

import tools.jackson.databind.ObjectMapper;
import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.actuator.AuditKitEndpoint;
import io.github.weepwood.auditkit.spring.aspect.*;
import io.github.weepwood.auditkit.spring.dispatch.AuditEventDispatcher;
import io.github.weepwood.auditkit.spring.error.AuditKitExceptionHandler;
import io.github.weepwood.auditkit.spring.retention.*;
import io.github.weepwood.auditkit.spring.security.AuditSecurityEventListener;
import io.github.weepwood.auditkit.spring.slow.SlowRequestRecorder;
import io.github.weepwood.auditkit.spring.storage.*;
import io.github.weepwood.auditkit.spring.support.*;
import io.github.weepwood.auditkit.spring.web.*;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.Filter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import javax.sql.DataSource;

@AutoConfiguration
@EnableScheduling
@EnableConfigurationProperties(AuditKitProperties.class)
@ConditionalOnProperty(prefix = "auditkit", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AuditKitAutoConfiguration {

    @Bean(initMethod = "initialize")
    @ConditionalOnMissingBean
    AuditSchemaInitializer auditSchemaInitializer(DataSource dataSource, AuditKitProperties properties) {
        return new AuditSchemaInitializer(dataSource, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    AuditEventRepository auditEventRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper, AuditKitProperties properties) {
        return new JdbcAuditEventRepository(jdbcTemplate, objectMapper, properties.getStorage().getTableName());
    }

    @Bean(name = "auditKitTaskExecutor")
    @ConditionalOnMissingBean(name = "auditKitTaskExecutor")
    org.springframework.core.task.TaskExecutor auditKitTaskExecutor(AuditKitProperties properties) {
        if (!properties.getDispatch().isAsync()) return new SyncTaskExecutor();
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(properties.getDispatch().getQueueCapacity());
        executor.setThreadNamePrefix("auditkit-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(properties.getDispatch().getShutdownAwaitSeconds());
        executor.initialize();
        return executor;
    }

    @Bean
    @ConditionalOnMissingBean
    AuditEventPublisher auditEventPublisher(AuditEventRepository repository,
            @org.springframework.beans.factory.annotation.Qualifier("auditKitTaskExecutor") org.springframework.core.task.TaskExecutor executor,
            AuditKitProperties properties, MeterRegistry meterRegistry) {
        return new AuditEventDispatcher(repository, executor, properties.getDispatch().isAsync(), meterRegistry);
    }

    @Bean
    @ConditionalOnMissingBean
    AuditActorProvider auditActorProvider() { return new SpringSecurityActorProvider(); }

    @Bean
    @ConditionalOnMissingBean
    AuditValueSanitizer auditValueSanitizer(ObjectMapper mapper, AuditKitProperties properties) {
        return new AuditValueSanitizer(mapper, properties);
    }

    @Bean AuditDiffService auditDiffService(ObjectMapper mapper) { return new AuditDiffService(mapper); }
    @Bean AuditOperationAspect auditOperationAspect(AuditEventPublisher p, AuditActorProvider a, AuditValueSanitizer s) { return new AuditOperationAspect(p, a, s); }
    @Bean AuditDataChangeAspect auditDataChangeAspect(AuditEventPublisher p, AuditActorProvider a, AuditValueSanitizer s, AuditDiffService d) { return new AuditDataChangeAspect(p, a, s, d); }

    @Bean
    @ConditionalOnClass(name = "org.springframework.security.authentication.event.AuthenticationSuccessEvent")
    AuditSecurityEventListener auditSecurityEventListener(AuditEventPublisher publisher) { return new AuditSecurityEventListener(publisher); }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnProperty(prefix = "auditkit.trace", name = "enabled", havingValue = "true", matchIfMissing = true)
    FilterRegistrationBean<TraceIdFilter> traceIdFilter(AuditKitProperties properties) {
        FilterRegistrationBean<TraceIdFilter> bean = new FilterRegistrationBean<>(new TraceIdFilter(properties));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return bean;
    }

    @Bean
    SlowRequestRecorder slowRequestRecorder(AuditKitProperties properties) {
        return new SlowRequestRecorder(properties.getSlowRequest().getMaxRoutes());
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnProperty(prefix = "auditkit.slow-request", name = "enabled", havingValue = "true", matchIfMissing = true)
    FilterRegistrationBean<SlowRequestFilter> slowRequestFilter(AuditKitProperties properties, SlowRequestRecorder recorder,
            AuditEventPublisher publisher, AuditActorProvider actorProvider, MeterRegistry meterRegistry) {
        FilterRegistrationBean<SlowRequestFilter> bean = new FilterRegistrationBean<>(new SlowRequestFilter(properties, recorder, publisher, actorProvider, meterRegistry));
        bean.setOrder(Ordered.LOWEST_PRECEDENCE - 10);
        return bean;
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    AuditKitExceptionHandler auditKitExceptionHandler(AuditEventPublisher p, AuditActorProvider a) { return new AuditKitExceptionHandler(p, a); }

    @Bean
    @ConditionalOnClass(Endpoint.class)
    AuditKitEndpoint auditKitEndpoint(AuditEventRepository repository, SlowRequestRecorder recorder) { return new AuditKitEndpoint(repository, recorder); }

    @Bean AuditArchiveWriter auditArchiveWriter(ObjectMapper mapper) { return new AuditArchiveWriter(mapper); }

    @Bean
    @ConditionalOnProperty(prefix = "auditkit.retention", name = "enabled", havingValue = "true", matchIfMissing = true)
    AuditRetentionJob auditRetentionJob(AuditEventRepository repository, AuditArchiveWriter writer,
                                        AuditKitProperties properties, MeterRegistry registry) {
        return new AuditRetentionJob(repository, writer, properties, registry);
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnProperty(prefix = "auditkit.api", name = "enabled", havingValue = "true")
    AuditQueryController auditQueryController(AuditEventRepository repository, AuditKitProperties properties) {
        return new AuditQueryController(repository, properties);
    }
}
