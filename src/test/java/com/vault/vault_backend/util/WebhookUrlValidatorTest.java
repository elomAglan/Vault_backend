package com.vault.vault_backend.util;

import com.vault.vault_backend.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookUrlValidatorTest {

    private final WebhookUrlValidator strict = new WebhookUrlValidator(false);

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:8080/hook",
            "http://127.0.0.1/hook",
            "http://10.0.0.5/hook",
            "http://192.168.1.10/hook",
            "http://172.16.0.1/hook",
            "http://169.254.169.254/latest/meta-data",
            "http://[::1]/hook",
            "http://0.0.0.0/hook"
    })
    void rejectsInternalAddresses(String url) {
        assertThatThrownBy(() -> strict.validate(url)).isInstanceOf(ApiException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://8.8.8.8/hook", "file:///etc/passwd", "not a url", "https:///nohost"})
    void rejectsInvalidUrls(String url) {
        assertThatThrownBy(() -> strict.validate(url)).isInstanceOf(ApiException.class);
    }

    @Test
    void acceptsPublicAddress() {
        assertThatCode(() -> strict.validate("https://8.8.8.8/hook")).doesNotThrowAnyException();
    }

    @Test
    void allowsPrivateHostsWhenExplicitlyEnabled() {
        WebhookUrlValidator permissive = new WebhookUrlValidator(true);
        assertThatCode(() -> permissive.validate("http://localhost:8080/hook")).doesNotThrowAnyException();
    }
}
