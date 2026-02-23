package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.DashboardStatsDTO;
import com.vault.vault_backend.dto.LoginActivityDTO;
import com.vault.vault_backend.dto.UserGrowthDTO;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.ProjectUserRepository;
import com.vault.vault_backend.repository.SdkSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProjectUserRepository projectUserRepository;
    private final SdkSessionRepository sdkSessionRepository;
    private final ProjectRepository projectRepository;

    public DashboardStatsDTO getStats() {
        String email = getCurrentEmail();
        LocalDateTime sixMonthsAgo = LocalDateTime.now().minusMonths(6);
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);

        return DashboardStatsDTO.builder()
                .totalUsers(projectUserRepository.countAllByOwnerEmail(email))
                .activeSessions(sdkSessionRepository.countActiveSessions(email))
                .totalLogins(sdkSessionRepository.countTotalLogins(email))
                .totalProjects(projectRepository.countByUserEmail(email))
                .userGrowth(buildUserGrowth(email, sixMonthsAgo))
                .loginActivity(buildLoginActivity(email, sevenDaysAgo))
                .build();
    }

    private List<UserGrowthDTO> buildUserGrowth(String email, LocalDateTime since) {
        List<Object[]> rows = projectUserRepository.countUsersByMonth(email, since);
        List<UserGrowthDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            int month = ((Number) row[0]).intValue();
            long count = ((Number) row[2]).longValue();
            result.add(UserGrowthDTO.builder()
                    .month(Month.of(month).name().substring(0, 3))
                    .users(count)
                    .build());
        }
        return result;
    }

    private List<LoginActivityDTO> buildLoginActivity(String email, LocalDateTime since) {
        List<Object[]> rows = sdkSessionRepository.countLoginsByDay(email, since);
        List<LoginActivityDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(LoginActivityDTO.builder()
                    .date(row[0].toString())
                    .logins(((Number) row[1]).longValue())
                    .build());
        }
        return result;
    }

    private String getCurrentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}