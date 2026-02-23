package com.vault.vault_backend.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class DashboardStatsDTO {
    private long totalUsers;
    private long activeSessions;
    private long totalLogins;
    private long totalProjects;
    private List<UserGrowthDTO> userGrowth;
    private List<LoginActivityDTO> loginActivity;
}