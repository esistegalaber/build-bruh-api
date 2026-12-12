package com.egalaber.buildbruh

import java.util.concurrent.TimeUnit

import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.test.context.TestContext
import org.springframework.test.context.support.AbstractTestExecutionListener

/**
 * Waits after each test until the app's {@code @Async} work has finished (issue #53).
 * <p>
 * Creating a build publishes an event whose listener creates the project and branch rows asynchronously
 * ({@code BuildCreatedEventListener}). Without the wait, those inserts can land in the middle of the next test's
 * reset of the next test's declared state (between its truncate and its inserts), which fails with a
 * foreign-key violation or leaves a row the test's declared state doesn't hold. It showed up on PostgreSQL, where the next test starts a few milliseconds after the insert.
 * Merged into both base specs with {@code @TestExecutionListeners}.
 */
class AsyncWorkListener extends AbstractTestExecutionListener {

    private static final long TIMEOUT_SECONDS = 10

    @Override
    void afterTestMethod(TestContext testContext) {
        Collection<ThreadPoolTaskExecutor> executors = testContext.applicationContext.getBeansOfType(ThreadPoolTaskExecutor).values()
        if (executors.isEmpty()) {
            throw new IllegalStateException('AsyncWorkListener found no ThreadPoolTaskExecutor to wait for '
                    + '(is spring.threads.virtual.enabled set? Boot then uses a SimpleAsyncTaskExecutor): '
                    + 'make it wait for the app\'s @Async work another way')
        }
        executors.each { executor ->
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS)
            def pool = executor.threadPoolExecutor
            while (pool.completedTaskCount < pool.taskCount) {
                if (System.nanoTime() > deadline) {
                    throw new IllegalStateException("Async work still running ${TIMEOUT_SECONDS} s after the test")
                }
                Thread.sleep(5)
            }
        }
    }
}
