package com.example.houseofada.repository;

import com.example.houseofada.model.ForgotPasswordOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ForgotPasswordOtpRepository
        extends JpaRepository<ForgotPasswordOtp, Long> {

    Optional<ForgotPasswordOtp> findByEmail(String email);

    void deleteByEmail(String email);
}
