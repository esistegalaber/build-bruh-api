package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.model.IBuild;
import com.egalaber.buildbruh.auth.service.CurrentTeam;
import com.egalaber.buildbruh.core.domain.Branch;
import com.egalaber.buildbruh.core.domain.Project;
import com.egalaber.buildbruh.core.repository.BranchRepository;
import com.egalaber.buildbruh.core.repository.BranchSpecs;
import com.egalaber.buildbruh.core.repository.ProjectRepository;
import com.egalaber.buildbruh.core.repository.ProjectSpecs;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Makes sure the project and branch of a build exist, each once per Team, however many builds arrive at once. The
 * unique indexes on {@code project} and {@code branch} decide the race: the insert does nothing when the row exists
 * (a concurrent insert waits for the other transaction), and the read that follows finds the row that won.
 */
@Service
@Transactional
@Slf4j
public class TrackingService {
    private final ProjectRepository projectRepository;
    private final BranchRepository branchRepository;
    private final EntityManager entityManager;
    private final CurrentTeam currentTeam;

    public TrackingService(
            ProjectRepository projectRepository,
            BranchRepository branchRepository,
            EntityManager entityManager,
            CurrentTeam currentTeam) {
        this.projectRepository = projectRepository;
        this.branchRepository = branchRepository;
        this.entityManager = entityManager;
        this.currentTeam = currentTeam;
    }

    public void handleBuildCreated(IBuild build) {
        Long teamId = currentTeam.get().getId();
        insertProjectIfAbsent(teamId, build.project());
        Project theProject = projectRepository
                .findOne(ProjectSpecs.projectNamed(build.project()))
                .orElseThrow();
        insertBranchIfAbsent(teamId, theProject, build.branch());
        Branch theBranch = branchRepository
                .findOne(BranchSpecs.branchOfProjectNamed(theProject, build.branch()))
                .orElseThrow();
        log.info(
                "handleBuildCreated(build={}) - theProject.id={}, theBranch.id={}",
                build,
                theProject.getId(),
                theBranch.getId());
    }

    // Native SQL bypasses the tenant of Hibernate, so team_id is set here; active and version take their defaults.
    private void insertProjectIfAbsent(Long teamId, String projectName) {
        entityManager
                .createNativeQuery("insert into project (name, team_id) values (:name, :teamId) on conflict do nothing")
                .setParameter("name", projectName)
                .setParameter("teamId", teamId)
                .executeUpdate();
    }

    private void insertBranchIfAbsent(Long teamId, Project project, String branchName) {
        entityManager
                .createNativeQuery(
                        "insert into branch (name, project_id, team_id) values (:name, :projectId, :teamId) on conflict do nothing")
                .setParameter("name", branchName)
                .setParameter("projectId", project.getId())
                .setParameter("teamId", teamId)
                .executeUpdate();
    }
}
