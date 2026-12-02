package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.model.IBranch;
import com.egalaber.buildbruh.api.model.IProject;
import com.egalaber.buildbruh.core.domain.Branch;
import com.egalaber.buildbruh.core.domain.Project;
import com.egalaber.buildbruh.core.mapping.BranchMapper;
import com.egalaber.buildbruh.core.mapping.ProjectMapper;
import com.egalaber.buildbruh.core.repository.BranchRepository;
import com.egalaber.buildbruh.core.repository.ProjectRepository;
import com.egalaber.buildbruh.core.repository.ProjectSpecs;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final BranchRepository branchRepository;

    public ProjectService(ProjectRepository projectRepository, BranchRepository branchRepository) {
        this.projectRepository = projectRepository;
        this.branchRepository = branchRepository;
    }

    public List<IProject> projectData(boolean includeInactive) {
        return projectRepository.findAll(ProjectSpecs.allProjects(includeInactive), Sort.by("id")).stream()
                .map(ProjectMapper::toApi)
                .toList();
    }

    public IProject setProjectActive(Long projectId, boolean active) {
        Project project = projectRepository
                .findById(projectId)
                .orElseThrow(() -> new DataNotFoundException("No Project found with id='" + projectId + "'"));
        project.setActive(active);
        return ProjectMapper.toApi(projectRepository.save(project));
    }

    public IBranch setBranchActive(Long branchId, boolean active) {
        Branch branch = branchRepository
                .findById(branchId)
                .orElseThrow(() -> new DataNotFoundException("No Branch found with id='" + branchId + "'"));
        branch.setActive(active);
        return BranchMapper.toApi(branchRepository.save(branch));
    }
}
