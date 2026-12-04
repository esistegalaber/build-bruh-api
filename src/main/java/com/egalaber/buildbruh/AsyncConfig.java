package com.egalaber.buildbruh;

import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;

/**
 * Runs {@code @Async} work with the security context of the caller, so that the work acts for the caller's Team (core
 * code has no data without one).
 */
@Configuration(proxyBeanMethods = false)
public class AsyncConfig implements AsyncConfigurer {

    private final AsyncTaskExecutor applicationTaskExecutor;

    public AsyncConfig(@Qualifier("applicationTaskExecutor") AsyncTaskExecutor applicationTaskExecutor) {
        this.applicationTaskExecutor = applicationTaskExecutor;
    }

    @Override
    public Executor getAsyncExecutor() {
        return new DelegatingSecurityContextAsyncTaskExecutor(applicationTaskExecutor);
    }
}
