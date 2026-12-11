package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.TeamMember;
import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.repository.TeamMemberRepository;
import com.egalaber.buildbruh.auth.repository.TeamMemberSpecs;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class MembershipService {
    private final TeamMemberRepository teamMemberRepository;
    private final TeamService teamService;

    public MembershipService(TeamMemberRepository teamMemberRepository, TeamService teamService) {
        this.teamMemberRepository = teamMemberRepository;
        this.teamService = teamService;
    }

    /**
     * Records the organisation's Team (see {@link TeamService#seen}) and the user as its member. A user already a
     * member stays one, with the first join time.
     */
    public Team join(User user, String provider, long organisationId, String login, String avatarUrl) {
        Team team = teamService.seen(provider, organisationId, login, avatarUrl);
        if (!isMember(user, team)) {
            TeamMember member = new TeamMember();
            member.setTeam(team);
            member.setUser(user);
            // The column is timestamp(6): truncate to its precision so the value kept equals the value read back
            member.setJoinedAt(Instant.now().truncatedTo(ChronoUnit.MICROS));
            teamMemberRepository.save(member);
        }
        return team;
    }

    // Stub of the task: the provider ids become text; replaces the numeric signature
    public Team join(User user, String provider, String organisationId, String login, String avatarUrl) {
        throw new UnsupportedOperationException("not implemented");
    }

    public boolean isMember(User user, Team team) {
        return teamMemberRepository.exists(TeamMemberSpecs.byUser(user).and(TeamMemberSpecs.byTeam(team)));
    }

    /**
     * Removes the user's memberships of the provider's Teams whose organisation is not in the set. Other users'
     * memberships stay.
     */
    public void keepOnly(User user, String provider, Set<Long> organisationIds) {
        List<TeamMember> left = teamMemberRepository.findAll(TeamMemberSpecs.byUser(user)
                .and(TeamMemberSpecs.ofProvider(provider))
                .and(TeamMemberSpecs.providerIdNotIn(organisationIds)));
        teamMemberRepository.deleteAll(left);
    }
}
