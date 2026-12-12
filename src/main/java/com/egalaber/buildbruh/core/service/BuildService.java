package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.fault.InvalidRequestException;
import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.api.model.IBuildSearch;
import com.egalaber.buildbruh.api.model.IBuildSet;
import com.egalaber.buildbruh.api.model.IBuildTemplate;
import com.egalaber.buildbruh.core.domain.Build;
import com.egalaber.buildbruh.core.domain.BuildSetTemplate;
import com.egalaber.buildbruh.core.domain.BuildTemplate;
import com.egalaber.buildbruh.core.mapping.BuildMapper;
import com.egalaber.buildbruh.core.mapping.BuildTemplateMapper;
import com.egalaber.buildbruh.core.repository.BuildRepository;
import com.egalaber.buildbruh.core.repository.BuildSetTemplateRepository;
import com.egalaber.buildbruh.core.repository.BuildSetTemplateSpecs;
import com.egalaber.buildbruh.core.repository.BuildSpecs;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

@Service
public class BuildService {
    private final BuildRepository buildRepository;
    private final BuildSetTemplateRepository buildSetTemplateRepository;
    private final TrackingService trackingService;

    public BuildService(
            BuildRepository buildRepository,
            BuildSetTemplateRepository buildSetTemplateRepository,
            TrackingService trackingService) {
        this.buildRepository = buildRepository;
        this.buildSetTemplateRepository = buildSetTemplateRepository;
        this.trackingService = trackingService;
    }

    public Optional<IBuild> byId(Long id) {
        return buildRepository.findById(id).map(BuildMapper::toApi);
    }

    @Transactional
    public IBuild create(IBuild toCreate) {
        DataLimit.check(toCreate.data(), "build");
        Optional<Build> alreadyExisting = of(toCreate.project(), toCreate.branch(), toCreate.buildNumber());
        if (alreadyExisting.isPresent()) {
            throw new InvalidRequestException("Build with project='" + toCreate.project() + "' branch='"
                    + toCreate.branch() + "' buildNumber='" + toCreate.buildNumber() + "' already exists.");
        }
        Build newBuild = new Build(toCreate.project(), toCreate.branch(), toCreate.buildNumber());
        newBuild.setData(new HashMap<>(toCreate.data()));
        Build saved = buildRepository.save(newBuild);
        trackingService.handleBuildCreated(toCreate);
        return BuildMapper.toApi(saved);
    }

    /**
     * Deep-merges {@code data} into the data of a build, see {@link DataMerge}. The merged data is checked against
     * {@link DataLimit} before anything is saved.
     */
    @Transactional
    public IBuild mergeData(Long id, Map<String, Object> data) {
        Build build = buildRepository
                .findById(id)
                .orElseThrow(() -> new DataNotFoundException("No Build found for buildId='" + id + "'"));
        Map<String, Object> merged = DataMerge.merge(build.getData(), data);
        DataLimit.check(merged, "build");
        build.setData(merged);
        return BuildMapper.toApi(buildRepository.save(build));
    }

    private Optional<Build> of(String project, String branch, Long buildNumber) {
        return buildRepository.findOne(BuildSpecs.findSpecificBuild(project, branch, buildNumber));
    }

    public Page<Build> search(IBuildSearch search) {
        return buildRepository.findAll(toSpecification(search), Paging.of(search));
    }

    private Specification<Build> toSpecification(IBuildSearch search) {
        Specification<Build> theQuerySpecification = BuildSpecs.allBuilds();
        if (!ObjectUtils.isEmpty(search.project())) {
            theQuerySpecification = theQuerySpecification.and(BuildSpecs.ofProject(search.project()));
        }
        if (!ObjectUtils.isEmpty(search.branch())) {
            theQuerySpecification = theQuerySpecification.and(BuildSpecs.onBranch(search.branch()));
        }
        if (search.minBuildNumber() != null) {
            theQuerySpecification = theQuerySpecification.and(BuildSpecs.minBuildNumber(search.minBuildNumber()));
        }
        if (search.maxBuildNumber() != null) {
            theQuerySpecification = theQuerySpecification.and(BuildSpecs.maxBuildNumber(search.maxBuildNumber()));
        }
        if (!ObjectUtils.isEmpty(search.data())) {
            theQuerySpecification = theQuerySpecification.and(BuildSpecs.dataContains(search.data()));
        }
        return theQuerySpecification;
    }

    /**
     * Fetch a {@link Build} based on the provided {@link com.egalaber.buildbruh.core.domain.BuildTemplate}.
     * <p>
     * If the artifact includes a build number attempt to find
     * the build with said build number.
     * <p>
     * If there is no build number set on the artifact, the
     * latest build will be fetched
     *
     * @param template an BuildTemplate that contains info related to
     *                 a specific Build
     * @return the associated Build or "empty" if no Build was found
     */
    Optional<IBuild> withBuildNumberOrLatest(IBuildTemplate template) {
        IBuildSearch theSearch = searchFor(template);
        Page<Build> searchResult = buildRepository.findAll(toSpecification(theSearch), Paging.of(theSearch));
        return searchResult.getContent().stream().findFirst().map(BuildMapper::toApi);
    }

    /**
     * Search for the build a template points at: the given build number if it has one, else the latest build.
     */
    private static IBuildSearch searchFor(IBuildTemplate template) {
        Long minBuildNumber = null;
        Long maxBuildNumber = null;
        if (template.buildNumber() != null && template.buildNumber() > 0) {
            // The bounds are exclusive, so widen by one on each side to match exactly this build number
            minBuildNumber = template.buildNumber() - 1;
            maxBuildNumber = template.buildNumber() + 1;
        }
        // page size 1, first page, default sorting (latest build first)
        return new IBuildSearch(
                1,
                0,
                null,
                null,
                template.project(),
                template.branch(),
                minBuildNumber,
                maxBuildNumber,
                template.data());
    }

    Optional<IBuild> withBuildNumberOrLatest(BuildTemplate template) {
        return withBuildNumberOrLatest(BuildTemplateMapper.toApi(template));
    }

    public IBuildSet buildsOf(Set<IBuildTemplate> buildTemplates) {
        Map<String, IBuild> builds = new TreeMap<>();
        buildTemplates.forEach(template ->
                withBuildNumberOrLatest(template).ifPresent(theBuild -> builds.put(template.project(), theBuild)));
        return new IBuildSet("verification-result", builds);
    }

    public IBuildSet buildsOf(String environmentName) {
        BuildSetTemplate buildSetTemplate = buildSetTemplateRepository
                .findOne(BuildSetTemplateSpecs.byName(environmentName))
                .orElseThrow(
                        () -> new DataNotFoundException("No Environment found with name='" + environmentName + "'"));
        Map<String, IBuild> builds = new TreeMap<>();
        buildSetTemplate
                .getBuildTemplates()
                .forEach(template -> withBuildNumberOrLatest(template)
                        .ifPresent(theBuild -> builds.put(template.getProject(), theBuild)));
        return new IBuildSet(buildSetTemplate.getName(), builds);
    }
}
