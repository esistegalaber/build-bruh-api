package com.egalaber.buildbruh.auth

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.classic.spi.ThrowableProxyUtil
import ch.qos.logback.core.AppenderBase
import java.util.concurrent.CopyOnWriteArrayList
import org.slf4j.LoggerFactory

/** Captures what the API logs while a spec runs (attach in setup, detach in cleanup). */
class CapturedLog extends AppenderBase<ILoggingEvent> {
    static final String AUTH_LOGGER = 'com.egalaber.buildbruh.auth'

    private final List<ILoggingEvent> events = new CopyOnWriteArrayList<>()

    static CapturedLog attach() {
        CapturedLog log = new CapturedLog()
        log.start()
        ((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(log)
        log
    }

    void detach() {
        ((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).detachAppender(this)
        stop()
    }

    @Override
    protected void append(ILoggingEvent event) {
        events.add(event)
    }

    /** The lines of the dedicated auth logger at exactly this level. */
    List<ILoggingEvent> authLines(Level level) {
        events.findAll { it.loggerName == AUTH_LOGGER && it.level == level }
    }

    /** The messages of every line of the API, whatever its logger, at exactly this level (the mock GitHub's left out). */
    List<String> messages(Level level) {
        events.findAll { it.level == level && !isMockLogger(it.loggerName) }*.formattedMessage
    }

    /**
     * Everything the API logged, message and stack trace of every line, as one text. The mock GitHub's own logging
     * is left out: it is not the API's log.
     */
    String everything() {
        events.findAll { !isMockLogger(it.loggerName) }.collect {
            it.formattedMessage + (it.throwableProxy ? '\n' + ThrowableProxyUtil.asString(it.throwableProxy) : '')
        }.join('\n')
    }

    private static boolean isMockLogger(String name) {
        name.startsWith('wiremock') || name.startsWith('org.wiremock') || name.startsWith('com.github.tomakehurst')
    }
}
