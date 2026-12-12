package com.egalaber.buildbruh.api.v1.impl;

import static com.egalaber.buildbruh.core.mapping.SearchResultMapper.buildSearchResultToApi;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.api.model.IBuildSearch;
import com.egalaber.buildbruh.api.model.IBuildSearchResult;
import com.egalaber.buildbruh.api.v1.BuildsApi;
import com.egalaber.buildbruh.core.domain.Build;
import com.egalaber.buildbruh.core.service.BuildService;
import jakarta.transaction.Transactional;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link BuildsApi}, which is generated from build-bruh-contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class BuildEndpointImpl implements BuildsApi {
    private final BuildService buildService;

    public BuildEndpointImpl(BuildService buildService) {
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
        return buildService.create(build);
    }

    @Override
    public IBuild mergeBuildData(Long buildId, Map<String, Object> data) {
        return buildService.mergeData(buildId, data);
    }
}
