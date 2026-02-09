package com.example.houseofada.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

@Service
@Slf4j
public class EmailService {

    @Value("${BREVO_API_KEY}")
    private String brevoApiKey;

    private static final String BREVO_URL =
            "https://api.brevo.com/v3/smtp/email";

    // ================= SEND REGISTRATION OTP =================

    @Async
    public void sendOtpEmail(String to, String otp) {
        sendEmail(
                to,
                "Your OTP Code - House of Ada",
                "<h2>Your OTP is: " + otp + "</h2><p>This OTP is valid for 5 minutes.</p>"
        );
    }

    // ================= SEND FORGOT PASSWORD OTP =================

    @Async
    public void sendForgotPasswordOtp(String to, String otp, String unused) {
        sendEmail(
                to,
                "Reset Your Password - House of Ada",
                "<h2>Password Reset OTP: " + otp + "</h2><p>This OTP is valid for 10 minutes.</p>"
        );
    }

    // ================= COMMON EMAIL METHOD =================

    private void sendEmail(String to, String subject, String htmlContent) {

        try {

            log.info("Sending email via Brevo API to {}", to);

            URL url = new URL(BREVO_URL);

            HttpURLConnection conn =
                    (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setRequestProperty("accept", "application/json");
            conn.setRequestProperty("api-key", brevoApiKey);
            conn.setRequestProperty("content-type", "application/json");

            conn.setDoOutput(true);

            String body = """
                {
                  "sender": {
                    "name": "House of Ada",
                    "email": "abhayarora071@gmail.com"
                  },
                  "to": [
                    {
                      "email": "%s"
                    }
                  ],
                  "subject": "%s",
                  "htmlContent": "%s"
                }
                """.formatted(to, subject, htmlContent);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes());
                os.flush();
            }

            int responseCode = conn.getResponseCode();

            if (responseCode == 201) {
                log.info("Email sent successfully to {}", to);
            } else {
                log.error("Brevo failed with HTTP code {}", responseCode);
            }

        } catch (Exception e) {
            log.error("Brevo email failed for {}", to, e);
        }
    }
}
