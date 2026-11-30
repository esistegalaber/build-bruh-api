package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.model.IBuildNumber;
import com.egalaber.buildbruh.core.domain.BuildNumber;
import com.egalaber.buildbruh.core.mapping.BuildNumberMapper;
import com.egalaber.buildbruh.core.repository.BuildNumberRepository;
import com.egalaber.buildbruh.core.repository.BuildNumberSpecs;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class BuildNumberService {
    private final BuildNumberRepository buildNumberRepository;

    public BuildNumberService(BuildNumberRepository buildNumberRepository) {
        this.buildNumberRepository = buildNumberRepository;
    }

    public IBuildNumber next(String project, String branch) {
        BuildNumber theCount = of(project, branch)
                .orElse(new BuildNumber(project, branch));
        theCount.increment();
        return BuildNumberMapper.toApi(buildNumberRepository.save(theCount));
    }

    public IBuildNumber current(String project, String branch) {
        return of(project, branch)
                .map(BuildNumberMapper::toApi)
                .orElse(
                        new IBuildNumber(project, branch, 0L)
                );
    }

    public IBuildNumber set(String project, String branch, Long buildCount) {
        BuildNumber theCount = of(project, branch).orElse(
                new BuildNumber(project, branch)
        );
        theCount.setNumber(buildCount);
        return BuildNumberMapper.toApi(buildNumberRepository.save(theCount));
    }

    private Optional<BuildNumber> of(@NonNull String project, @NonNull String branch) {
        return buildNumberRepository.findOne(
                BuildNumberSpecs.buildNumberOf(project, branch)
        );
    }
}
