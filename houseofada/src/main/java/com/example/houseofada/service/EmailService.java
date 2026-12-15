
package com.example.houseofada.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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

    public boolean sendOtpEmail(String to, String otp) {

        return sendEmail(
                to,
                "House of Ada - Email Verification OTP",
                "<h2>Your OTP is: " + otp + "</h2>" +
                "<p>This OTP is valid for 5 minutes.</p>"
        );
    }

    public boolean sendForgotPasswordOtp(
            String to,
            String otp,
            String unused
    ) {

        return sendEmail(
                to,
                "House of Ada - Password Reset OTP",
                "<h2>Password Reset OTP: " + otp + "</h2>" +
                        "<p>This OTP is valid for 5 minutes.</p>" +
                        "<p>If you did not request a password reset, " +
                        "please ignore this email.</p>"
        );
    }

    private boolean sendEmail(
            String to,
            String subject,
            String htmlContent
    ) {

        HttpURLConnection conn = null;

        try {

            log.info("Sending email via Brevo to {}", to);

            URL url = new URL(BREVO_URL);

            conn = (HttpURLConnection) url.openConnection();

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
                byte[] input = body.getBytes(StandardCharsets.UTF_8);
                os.write(input);
            }

            int responseCode = conn.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_CREATED) {

                log.info("Email accepted by Brevo for {}", to);
                return true;

            } else {

                log.error(
                        "Brevo failed for {}. HTTP code: {}",
                        to,
                        responseCode
                );

                return false;
            }

        } catch (Exception e) {

            log.error("Brevo email failed for {}", to, e);
            return false;

        } finally {

            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
