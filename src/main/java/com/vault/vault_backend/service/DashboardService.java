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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProjectUserRepository projectUserRepository;
    private final SdkSessionRepository sdkSessionRepository;
    private final ProjectRepository projectRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_DATE;

    /* =========================================================
       MAIN STATS
       ========================================================= */
    public DashboardStatsDTO getStats() {

        String email = getCurrentEmail();
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime sixMonthsAgo = now.minusMonths(6);
        LocalDateTime sevenDaysAgo = now.minusDays(7);

        return DashboardStatsDTO.builder()
                .totalUsers(projectUserRepository.countAllByOwnerEmail(email))
                .activeSessions(sdkSessionRepository.countActiveSessions(email))
                .totalLogins(sdkSessionRepository.countTotalLogins(email))
                .totalProjects(projectRepository.countByUserEmail(email))
                .userGrowth(buildUserGrowth(email, sixMonthsAgo))
                .loginActivity(buildLoginActivity(email, sevenDaysAgo))
                .build();
    }


    /* =========================================================
       USER GROWTH (last 6 months)
       ========================================================= */
    private List<UserGrowthDTO> buildUserGrowth(String email, LocalDateTime since) {

        List<Object[]> rows = projectUserRepository.countUsersByMonth(email, since);

        /*
         Expected query result:
         row[0] -> month number (1-12)
         row[1] -> count
         */

        Map<Integer, Long> monthToCount = new HashMap<>();

        for (Object[] row : rows) {
            int month = ((Number) row[0]).intValue();
            long count = ((Number) row[1]).longValue(); // ✅ FIXED (was row[2])
            monthToCount.put(month, count);
        }

        List<UserGrowthDTO> result = new ArrayList<>();

        LocalDate now = LocalDate.now();

        // always return last 6 months even if 0 users
        for (int i = 5; i >= 0; i--) {
            Month month = now.minusMonths(i).getMonth();

            result.add(UserGrowthDTO.builder()
                    .month(month.name().substring(0, 3)) // JAN, FEB...
                    .users(monthToCount.getOrDefault(month.getValue(), 0L))
                    .build());
        }

        return result;
    }


    /* =========================================================
       LOGIN ACTIVITY (last 7 days)
       ========================================================= */
    private List<LoginActivityDTO> buildLoginActivity(String email, LocalDateTime since) {

        List<Object[]> rows = sdkSessionRepository.countLoginsByDay(email, since);

        /*
         Expected query result:
         row[0] -> LocalDate or LocalDateTime
         row[1] -> count
         */

        Map<LocalDate, Long> dayToCount = new HashMap<>();

        for (Object[] row : rows) {

            LocalDate date;

            if (row[0] instanceof LocalDateTime dt) {
                date = dt.toLocalDate();
            } else if (row[0] instanceof LocalDate d) {
                date = d;
            } else {
                date = LocalDate.parse(row[0].toString());
            }

            long count = ((Number) row[1]).longValue();

            dayToCount.put(date, count);
        }

        List<LoginActivityDTO> result = new ArrayList<>();

        LocalDate today = LocalDate.now();

        // always return last 7 days
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);

            result.add(LoginActivityDTO.builder()
                    .date(date.format(DATE_FORMATTER)) // yyyy-MM-dd
                    .logins(dayToCount.getOrDefault(date, 0L))
                    .build());
        }

        return result;
    }


    /* =========================================================
       SECURITY
       ========================================================= */
    private String getCurrentEmail() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();
    }
}