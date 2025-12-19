package cm.authenticationmicroservice.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final WebClient.Builder webClientBuilder;
    private static final String RESEND_API_URL = "https://api.resend.com";

    @Value("${resend.api.key}")
    private String resendApiKey;

    @Value("${resend.from.email}")
    private String resendFromEmail;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    /**
     * Sends a password reset email to the specified recipient.
     *
     * @param to    the recipient's email address
     * @param token the password reset token
     */
    public void sendPasswordResetEmail(String to, String token) {

        String resetLink = frontendUrl + "/password-reset?token=" + token;

        WebClient webClient = webClientBuilder
                .baseUrl(RESEND_API_URL)
                .defaultHeader("Authorization", "Bearer " + resendApiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();

        Map<String, Object> emailRequest = Map.of(
                "from", resendFromEmail,
                "to", new String[] { to },
                "subject", "Reset your password",
                "html", buildHtmlContent(resetLink));

        webClient.post()
                .uri("/emails")
                .bodyValue(emailRequest)
                .retrieve()
                .bodyToMono(Map.class)
                .doOnSuccess(response -> log.info("Email successfully sent to: {}", to))
                .doOnError(error -> log.error("Error sending email to {}: {}", to, error.getMessage()))
                .onErrorResume(error -> {
                    log.error("Complete failure to send email", error);
                    return Mono.empty();
                })
                .subscribe();
    }

    private String buildHtmlContent(String resetLink) {
        return """
                 <!DOCTYPE html>
                 <html>
                 <head>
                     <meta charset="UTF-8">
                     <style>
                         body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                         .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                         .header { background-color: #4F46E5; color: white; padding: 20px; text-align: center; }
                         .content { background-color: #f9fafb; padding: 30px; border-radius: 8px; margin-top: 20px; }
                         .button {\s
                             display: inline-block;\s
                             padding: 12px 24px;\s
                             background-color: #4F46E5;\s
                             color: white;\s
                             text-decoration: none;\s
                             border-radius: 6px;\s
                             margin: 20px 0;
                         }
                         .footer { margin-top: 20px; text-align: center; color: #6b7280; font-size: 12px; }
                     </style>
                 </head>
                 <body>
                     <div class="container">
                         <div class="header">
                             <h1>Password Reset</h1>
                         </div>
                         <div class="content">
                             <p>Hello,</p>
                             <p>We received a request to reset your account password.</p>
                             <p>Click the button below to create a new password:</p>
                             <div style="text-align: center;">
                                 <a href="%s" class="button">Reset Password</a>
                             </div>
                             <p><strong>This link will expire in 1 hour for security reasons.</strong></p>
                             <p>If you did not request a password reset, you can safely ignore this email..</p>
                             <p>If you're having trouble with the button, copy and paste this link into your browser.:</p>
                             <p style="word-break: break-all; color: #4F46E5;">%s</p>
                         </div>
                         <div class="footer">
                             <p>This is an automated email, please do not reply to this message.</p>
                             <p>&copy; 2024 Your Company. All rights reserved.</p>
                         </div>
                     </div>
                 </body>
                 </html>
                \s"""
                .formatted(resetLink, resetLink);
    }

}
