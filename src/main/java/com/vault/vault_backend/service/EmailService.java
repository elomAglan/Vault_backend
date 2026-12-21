package com.vault.vault_backend.service;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    // ===================== RESET MOT DE PASSE (DEV SECUREVAULT) =====================

    @Async
    public void sendPasswordReset(String toEmail, String token) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(String.format("SecureVault <%s>", fromEmail));
            helper.setTo(toEmail);
            helper.setSubject("Réinitialisation de votre mot de passe — SecureVault");

            String resetLink = frontendUrl + "/auth/reset-password?token=" + token;

            String html = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
                    <div style="background: #0F172A; padding: 32px; text-align: center; border-radius: 12px 12px 0 0;">
                        <h1 style="color: white; margin: 0; font-size: 24px;">SecureVault</h1>
                    </div>
                    <div style="background: #F8FAFC; padding: 32px; border-radius: 0 0 12px 12px;">
                        <h2 style="color: #1E293B;">Réinitialisation du mot de passe</h2>
                        <p style="color: #64748B; line-height: 1.6;">
                            Vous avez demandé à réinitialiser votre mot de passe.
                            Cliquez sur le bouton ci-dessous pour continuer.
                        </p>
                        <p style="color: #64748B; line-height: 1.6;">
                            Ce lien est valable <strong>30 minutes</strong>.
                        </p>
                        <div style="text-align: center; margin: 32px 0;">
                            <a href="%s"
                               style="background: #2563EB; color: white; padding: 14px 32px;
                                      border-radius: 8px; text-decoration: none; font-weight: bold;
                                      display: inline-block;">
                                Réinitialiser mon mot de passe
                            </a>
                        </div>
                        <p style="color: #94A3B8; font-size: 12px;">
                            Si vous n'avez pas demandé cette réinitialisation, ignorez cet email.
                        </p>
                    </div>
                </div>
            """.formatted(resetLink);

            helper.setText(html, true);
            mailSender.send(message);

            log.info("Email de reset envoyé à {}", toEmail);
        } catch (Exception e) {
            log.error("Erreur envoi email reset à {} : {}", toEmail, e.getMessage());
        }
    }

    // ===================== INVITATION ÉQUIPE (DEV SECUREVAULT) =====================

    @Async
    public void sendTeamInvitation(String toEmail, String projectName, String token) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(String.format("SecureVault <%s>", fromEmail));
            helper.setTo(toEmail);
            helper.setSubject("Invitation à rejoindre " + projectName);

            String acceptLink = frontendUrl + "/invite/accept?token=" + token;

            String html = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
                    <div style="background: #0F172A; padding: 32px; text-align: center; border-radius: 12px 12px 0 0;">
                        <h1 style="color: white; margin: 0; font-size: 24px;">SecureVault</h1>
                    </div>
                    <div style="background: #F8FAFC; padding: 32px; border-radius: 0 0 12px 12px;">
                        <h2 style="color: #1E293B;">Vous êtes invité !</h2>
                        <p style="color: #64748B; line-height: 1.6;">
                            Vous avez été invité à rejoindre le projet <strong>%s</strong>.
                        </p>
                        <div style="text-align: center; margin: 32px 0;">
                            <a href="%s"
                               style="background: #2563EB; color: white; padding: 14px 32px;
                                      border-radius: 8px; text-decoration: none; font-weight: bold;
                                      display: inline-block;">
                                Accepter l'invitation
                            </a>
                        </div>
                        <p style="color: #94A3B8; font-size: 12px;">
                            Ce lien expire dans 7 jours.
                        </p>
                    </div>
                </div>
            """.formatted(HtmlUtils.htmlEscape(projectName), HtmlUtils.htmlEscape(acceptLink));

            helper.setText(html, true);
            mailSender.send(message);

            log.info("Email d'invitation envoyé à {}", toEmail);
        } catch (Exception e) {
            log.error("Erreur envoi invitation à {} : {}", toEmail, e.getMessage());
        }
    }

    // ===================== RESET MOT DE PASSE SDK (UTILISATEURS DU DEV) =====================

    @Async
    public void sendSdkPasswordReset(String toEmail, String projectName, String token, String redirectUrl) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // Nom du projet en « nom d'affichage » encodé : il ne peut pas injecter une autre adresse
            helper.setFrom(new InternetAddress(fromEmail, projectName, "UTF-8"));
            helper.setTo(toEmail);
            helper.setSubject("Réinitialisation de votre mot de passe — " + projectName);

            String resetLink = redirectUrl + "/reset-password?token=" + token;

            String html = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
                    <div style="background: #0F172A; padding: 32px; text-align: center; border-radius: 12px 12px 0 0;">
                        <h1 style="color: white; margin: 0; font-size: 24px;">%s</h1>
                    </div>
                    <div style="background: #F8FAFC; padding: 32px; border-radius: 0 0 12px 12px;">
                        <h2 style="color: #1E293B;">Réinitialisation du mot de passe</h2>
                        <p style="color: #64748B; line-height: 1.6;">
                            Cliquez sur le bouton ci-dessous pour réinitialiser votre mot de passe.
                            Ce lien est valable <strong>30 minutes</strong>.
                        </p>
                        <div style="text-align: center; margin: 32px 0;">
                            <a href="%s"
                               style="background: #2563EB; color: white; padding: 14px 32px;
                                      border-radius: 8px; text-decoration: none; font-weight: bold;
                                      display: inline-block;">
                                Réinitialiser mon mot de passe
                            </a>
                        </div>
                        <p style="color: #94A3B8; font-size: 12px;">
                            Si vous n'avez pas demandé cette réinitialisation, ignorez cet email.
                        </p>
                    </div>
                </div>
            """.formatted(HtmlUtils.htmlEscape(projectName), HtmlUtils.htmlEscape(resetLink));

            helper.setText(html, true);
            mailSender.send(message);

            log.info("Email SDK reset envoyé à {}", toEmail);
        } catch (Exception e) {
            log.error("Erreur envoi SDK reset à {} : {}", toEmail, e.getMessage());
        }
    }
}