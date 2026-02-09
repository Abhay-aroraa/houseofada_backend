package com.example.houseofada.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

@Service
@Slf4j
public class EmailService {

    @Value("${BREVO_API_KEY}")
    private String brevoApiKey;

    private static final String BREVO_URL =
            "https://api.brevo.com/v3/smtp/email";

    private static final String SENDER_NAME = "House of Ada";
    private static final String SENDER_EMAIL = "abhayarora071@gmail.com";


    // ================= REGISTRATION OTP =================

    @Async
    public void sendOtpEmail(String to, String otp) {

        sendEmail(
                to,
                "House of Ada - Email Verification OTP",
                "<h2>Your OTP is: " + otp + "</h2>" +
                        "<p>This OTP is valid for 5 minutes.</p>"
        );
    }


    // ================= FORGOT PASSWORD OTP =================

    @Async
    public void sendForgotPasswordOtp(String to, String otp, String unused) {

        sendEmail(
                to,
                "House of Ada - Password Reset OTP",
                "<h2>Password Reset OTP: " + otp + "</h2>" +
                        "<p>This OTP is valid for 10 minutes.</p>"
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

            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            conn.setDoOutput(true);

            String body = String.format("""
            {
              "sender": {
                "name": "%s",
                "email": "%s"
              },
              "to": [
                {
                  "email": "%s"
                }
              ],
              "subject": "%s",
              "htmlContent": "%s"
            }
            """,
                    SENDER_NAME,
                    SENDER_EMAIL,
                    to,
                    subject,
                    htmlContent
            );

            try (OutputStream os = conn.getOutputStream()) {

                byte[] input =
                        body.getBytes(StandardCharsets.UTF_8);

                os.write(input, 0, input.length);

            }

            int responseCode = conn.getResponseCode();

            if (responseCode == 201) {

                log.info("Email sent successfully to {}", to);

            } else {

                log.error("Brevo failed. HTTP code: {}", responseCode);

            }

        } catch (Exception e) {

            log.error("Brevo email failed for {}", to, e);

        }
    }
}
