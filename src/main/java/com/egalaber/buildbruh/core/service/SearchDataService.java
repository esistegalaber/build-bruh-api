package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.model.ISearchData;
import com.egalaber.buildbruh.core.domain.Branch;
import com.egalaber.buildbruh.core.domain.Project;
import com.egalaber.buildbruh.core.repository.BuildLabelRepository;
import com.egalaber.buildbruh.core.repository.ProjectRepository;
import com.egalaber.buildbruh.core.repository.ProjectSpecs;
import jakarta.transaction.Transactional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class SearchDataService {
    private final ProjectRepository projectRepository;
    private final BuildLabelRepository buildLabelRepository;
    private final LabelDefinitionService labelDefinitionService;

    public SearchDataService(
            ProjectRepository projectRepository,
            BuildLabelRepository buildLabelRepository,
            LabelDefinitionService labelDefinitionService) {
        this.projectRepository = projectRepository;
        this.buildLabelRepository = buildLabelRepository;
        this.labelDefinitionService = labelDefinitionService;
    }

    public ISearchData searchData() {
        List<Project> allProjects = projectRepository.findAll(ProjectSpecs.allProjects(false));
        Map<String, List<String>> projectBranches = new LinkedHashMap<>();
        allProjects.forEach(project -> projectBranches.put(
                project.getName(),
                project.getBranches().stream().map(Branch::getName).toList()));
        return new ISearchData(
                allProjects.stream().map(Project::getName).toList(),
                projectBranches,
                List.copyOf(buildLabelRepository.distinctLabelKeys()),
                labelDefinitionService.all());
    }
}
