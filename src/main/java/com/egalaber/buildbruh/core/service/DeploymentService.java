package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.api.model.IDeployment;
import com.egalaber.buildbruh.api.model.IDeploymentSearch;
import com.egalaber.buildbruh.api.model.IDeploymentSearchResult;
import com.egalaber.buildbruh.core.domain.Deployment;
import com.egalaber.buildbruh.core.domain.Server;
import com.egalaber.buildbruh.core.mapping.DeploymentMapper;
import com.egalaber.buildbruh.core.mapping.SearchResultMapper;
import com.egalaber.buildbruh.core.repository.BuildRepository;
import com.egalaber.buildbruh.core.repository.DeploymentRepository;
import com.egalaber.buildbruh.core.repository.DeploymentSpecs;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

@Service
@Transactional
@Slf4j
public class DeploymentService {
    private final DeploymentRepository deploymentRepository;
    private final ServerService serverService;
    private final BuildRepository buildRepository;

    public DeploymentService(
            DeploymentRepository deploymentRepository, ServerService serverService, BuildRepository buildRepository) {
        this.deploymentRepository = deploymentRepository;
        this.serverService = serverService;
        this.buildRepository = buildRepository;
    }

    public IDeployment create(IDeployment deployment) {
        DataLimit.check(deployment.data(), "deployment");
        Server theServer = serverService.findOrCreate(deployment.serverName());
        Deployment toCreate = new Deployment();
        toCreate.setServer(theServer);
        toCreate.setData(new HashMap<>(deployment.data()));
        List<Long> buildIds = deployment.builds().stream().map(IBuild::id).toList();
        buildRepository.findAllById(buildIds).forEach(toCreate.getBuilds()::add);
        return DeploymentMapper.toApi(deploymentRepository.save(toCreate));
    }

    public IDeployment current(String serverName) {
        return search(latestOn(serverName)).data().stream()
                .findFirst()
                .orElseThrow(
                        () -> new DataNotFoundException("No Deployment found for serverName='" + serverName + "'"));
    }

    public IDeploymentSearchResult search(IDeploymentSearch search) {
        return SearchResultMapper.deploymentSearchResultToApi(
                deploymentRepository.findAll(toSpecification(search), Paging.of(search)));
    }

    /** The latest deployment on one server: first page of one, default sorting (newest first). */
    private static IDeploymentSearch latestOn(String serverName) {
        return new IDeploymentSearch(1, 0, null, null, serverName, null);
    }

    private Specification<Deployment> toSpecification(IDeploymentSearch search) {
        Specification<Deployment> theSpec = DeploymentSpecs.allDeployments();
        if (!ObjectUtils.isEmpty(search.serverName())) {
            return DeploymentSpecs.onServer(search.serverName());
        }
        return theSpec;
    }

    public IDeployment byId(Long deploymentId) {
        return deploymentRepository
                .findById(deploymentId)
                .map(DeploymentMapper::toApi)
                .orElseThrow(() -> new DataNotFoundException("No Deployment found with id='" + deploymentId + "'"));
    }
}
