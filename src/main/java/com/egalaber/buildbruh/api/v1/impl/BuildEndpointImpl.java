package com.egalaber.buildbruh.api.v1.impl;

import static com.egalaber.buildbruh.core.mapping.SearchResultMapper.buildSearchResultToApi;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.api.model.IBuildSearch;
import com.egalaber.buildbruh.api.model.IBuildSearchResult;
import com.egalaber.buildbruh.api.v1.BuildsApi;
import com.egalaber.buildbruh.core.domain.Build;
import com.egalaber.buildbruh.core.events.BuildCreatedEvent;
import com.egalaber.buildbruh.core.service.BuildService;
import jakarta.transaction.Transactional;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link BuildsApi}, which is generated from the contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class BuildEndpointImpl implements BuildsApi {
    protected final ApplicationEventPublisher applicationEventPublisher;
    private final BuildService buildService;

    public BuildEndpointImpl(ApplicationEventPublisher applicationEventPublisher, BuildService buildService) {
        this.applicationEventPublisher = applicationEventPublisher;
        this.buildService = buildService;
    }

    @Override
    public IBuildSearchResult searchBuilds(IBuildSearch search) {
        Page<Build> found = buildService.search(search);
        return buildSearchResultToApi(found);
    }

    @Override
    public IBuild getBuild(Long buildId) {
        return buildService
                .byId(buildId)
                .orElseThrow(() -> new DataNotFoundException("No Build found for buildId='" + buildId + "'"));
    }

    @Override
    public IBuild createBuild(IBuild build) {
        IBuild created = buildService.create(build);
        applicationEventPublisher.publishEvent(new BuildCreatedEvent(build));
        return created;
    }

    @Override
    public IBuild mergeBuildData(Long buildId, Map<String, Object> data) {
        // interim: the data sent is ignored, the build comes back unchanged (404 for an unknown id)
        return getBuild(buildId);
    }
}
