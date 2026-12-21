package com.vault.vault_backend;

import com.vault.vault_backend.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class VaultBackendApplicationTests {

    @MockitoBean
    EmailService emailService;

    @Test
    void contextLoads() {
    }
}
