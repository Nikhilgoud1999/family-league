package com.familyleague.service;

import com.familyleague.dto.request.CreateTeamRequest;
import com.familyleague.dto.response.TeamResponse;
import com.familyleague.entity.Team;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.TeamRepository;
import com.familyleague.service.impl.TeamServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeamServiceTest {

    @Mock
    private TeamRepository teamRepository;

    @InjectMocks
    private TeamServiceImpl teamService;

    @Test
    void createTeam_success() {
        CreateTeamRequest req = new CreateTeamRequest();
        req.setName("Mumbai Indians");
        req.setShortName("MI");

        when(teamRepository.existsByNameAndDeletedFalse("Mumbai Indians")).thenReturn(false);
        Team saved = Team.builder().name("Mumbai Indians").shortName("MI").build();
        when(teamRepository.save(any(Team.class))).thenReturn(saved);

        TeamResponse resp = teamService.createTeam(req);
        assertThat(resp.getName()).isEqualTo("Mumbai Indians");
    }

    @Test
    void createTeam_duplicateName_throws409() {
        CreateTeamRequest req = new CreateTeamRequest();
        req.setName("Mumbai Indians");
        req.setShortName("MI");

        when(teamRepository.existsByNameAndDeletedFalse("Mumbai Indians")).thenReturn(true);

        assertThatThrownBy(() -> teamService.createTeam(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void deleteTeam_softDelete() {
        UUID id = UUID.randomUUID();
        Team team = Team.builder().name("MI").shortName("MI").build();
        when(teamRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(team));
        when(teamRepository.save(any(Team.class))).thenReturn(team);

        teamService.deleteTeam(id);

        assertThat(team.isDeleted()).isTrue();
    }

    @Test
    void getTeamById_notFound_throws404() {
        UUID id = UUID.randomUUID();
        when(teamRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.getTeamById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
