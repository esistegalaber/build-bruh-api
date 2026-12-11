package com.egalaber.buildbruh.api.v1.impl;

import com.egalaber.buildbruh.api.model.IBuildBruhStats;
import com.egalaber.buildbruh.api.v1.StatsApi;
import com.egalaber.buildbruh.core.service.StatsService;
import jakarta.transaction.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link StatsApi}, which is generated from build-bruh-contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class StatsEndpointImpl implements StatsApi {
    private final StatsService statsService;

    public StatsEndpointImpl(StatsService statsService) {
        this.statsService = statsService;
    }

    @Override
    public IBuildBruhStats getStats() {
        return statsService.stats();
    }
}
