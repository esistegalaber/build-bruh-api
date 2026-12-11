package com.egalaber.buildbruh.api.v1.impl;

import com.egalaber.buildbruh.api.model.ISearchData;
import com.egalaber.buildbruh.api.v1.SearchDataApi;
import com.egalaber.buildbruh.core.service.SearchDataService;
import jakarta.transaction.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link SearchDataApi}, which is generated from build-bruh-contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class SearchDataEndpointImpl implements SearchDataApi {
    private final SearchDataService searchDataService;

    public SearchDataEndpointImpl(SearchDataService searchDataService) {
        this.searchDataService = searchDataService;
    }

    @Override
    public ISearchData getSearchData() {
        return searchDataService.searchData();
    }
}
