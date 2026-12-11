package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.repository.TeamRepository;
import com.egalaber.buildbruh.auth.repository.TeamSpecs;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class TeamService {
    private final TeamRepository teamRepository;

    public TeamService(TeamRepository teamRepository) {
        this.teamRepository = teamRepository;
    }

    public Optional<Team> byId(long id) {
        return teamRepository.findById(id);
    }

    public Optional<Team> byProviderId(String provider, String providerId) {
        return teamRepository.findOne(TeamSpecs.byProvider(provider).and(TeamSpecs.byProviderId(providerId)));
    }

    /**
     * Records an organisation: creates its Team the first time, and every time overwrites login and avatar. The id and
     * the first-seen time stay.
     */
    public Team seen(String provider, String providerId, String login, String avatarUrl) {
        // The column is timestamp(6): truncate to its precision so the value kept equals the value read back
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        Team team = byProviderId(provider, providerId).orElseGet(() -> newTeam(provider, providerId, now));
        team.setLogin(login);
        team.setAvatarUrl(avatarUrl);
        return teamRepository.save(team);
    }

    private static Team newTeam(String provider, String providerId, Instant now) {
        Team team = new Team();
        team.setProvider(provider);
        team.setProviderId(providerId);
        team.setCreatedAt(now);
        return team;
    }
}
