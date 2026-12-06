package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.model.IBuildBruhStats;
import com.egalaber.buildbruh.core.repository.BranchRepository;
import com.egalaber.buildbruh.core.repository.BuildRepository;
import com.egalaber.buildbruh.core.repository.ProjectRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class StatsService {
    private final BuildRepository buildRepository;
    private final ProjectRepository projectRepository;
    private final BranchRepository branchRepository;

    public StatsService(
            BuildRepository buildRepository, ProjectRepository projectRepository, BranchRepository branchRepository) {
        this.buildRepository = buildRepository;
        this.projectRepository = projectRepository;
        this.branchRepository = branchRepository;
    }

    public IBuildBruhStats stats() {
        return new IBuildBruhStats(
                projectRepository.count(),
                branchRepository.count(),
                buildRepository.count(),
                0L // numberOfDeploys: not counted yet
                );
    }
}
