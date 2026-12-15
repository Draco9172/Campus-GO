
package com.campusgo.service;

import com.campusgo.config.JwtUtil;
import com.campusgo.dto.*;
import com.campusgo.entity.*;
import com.campusgo.repository.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Logger logger =
            LoggerFactory.getLogger(AuthService.class);

    private static final Pattern USN_PATTERN =
            Pattern.compile("^1MJ\\d{2}[A-Z]{2}(?!000)\\d{3}$");

    private static final int COOLDOWN_SECONDS = 60;

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final OtpRepository otpRepository;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final JwtUtil jwtUtil;

    public AuthService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            OtpRepository otpRepository,
            OtpService otpService,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            JwtUtil jwtUtil) {

        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.otpRepository = otpRepository;
        this.otpService = otpService;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public ApiResponse sendOtp(SendOtpRequest req) {

        String email = req.getEmail().trim().toLowerCase();

        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email address");
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered");
        }

        return generateAndSendOtp(
                email, "CampusGo Verification Code");
    }

    @Transactional
    public ApiResponse sendForgotPasswordOtp(SendOtpRequest req) {

        String email = req.getEmail().trim().toLowerCase();

        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email address");
        }

        if (!userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "No account found with this email");
        }

        return generateAndSendOtp(
                email, "CampusGo Password Reset Code");
    }

    private ApiResponse generateAndSendOtp(
            String email, String subject) {

        Optional<Otp> existingOtp =
                otpRepository.findByEmail(email);

        if (existingOtp.isPresent()) {

            Otp otpObj = existingOtp.get();

            long secondsPassed = Duration.between(
                    otpObj.getLastSentAt(),
                    OffsetDateTime.now()
            ).getSeconds();

            if (secondsPassed < COOLDOWN_SECONDS) {

                long waitTime =
                        COOLDOWN_SECONDS - secondsPassed;

                throw new IllegalArgumentException(
                        "Please wait " + waitTime
                                + " seconds before requesting another OTP.");
            }
        }

        String otpCode = String.format(
                "%06d",
                new SecureRandom().nextInt(1000000)
        );

        OffsetDateTime expiresAt =
                OffsetDateTime.now().plusMinutes(5);

        if (existingOtp.isPresent()) {

            Otp otpObj = existingOtp.get();

            otpObj.setOtpCode(otpCode);
            otpObj.setExpiresAt(expiresAt);
            otpObj.setAttempts(0);
            otpObj.setLastSentAt(OffsetDateTime.now());
            otpObj.setVerified(false);

            otpRepository.save(otpObj);

        } else {

            otpRepository.save(
                    new Otp(email, otpCode, expiresAt));
        }

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(System.getenv("GMAIL_USERNAME"));
        message.setTo(email);
        message.setSubject(subject);
        message.setText(
                "Your CampusGo OTP verification code is: "
                        + otpCode
                        + "\n\nThis code expires in 5 minutes."
        );

        // Temporary SMTP diagnostics. Never print the password.
        logger.info("SMTP Username: {}",
                System.getenv("GMAIL_USERNAME"));

        String smtpPassword =
                System.getenv("GMAIL_APP_PASSWORD");

        logger.info("SMTP Password Loaded: {}",
                smtpPassword != null && !smtpPassword.isBlank());

        try {

            mailSender.send(message);

            logger.info("OTP email sent successfully to {}", email);

        } catch (Exception e) {

            logger.error("SMTP Error while sending OTP", e);

            throw new RuntimeException(
                    "Failed to send verification email. Please try again later.");
        }

        return new ApiResponse(
                true,
                "OTP sent successfully to " + email);
    }

    private boolean isValidEmail(String email) {
        return email != null
                && Pattern.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                email);
    }


    @Transactional
    public ApiResponse registerStudent(StudentRegisterRequest req) {

        String name = req.getName().trim();
        String email = req.getEmail().trim().toLowerCase();
        String usn = req.getUsn().trim().toUpperCase();
        String password = req.getPassword();

        // Validate email
        if (!isValidEmail(email)) {
            throw new IllegalArgumentException(
                    "Invalid email address"
            );
        }

        // Validate USN
        if (usn.isBlank()) {
            throw new IllegalArgumentException(
                    "USN is required"
            );
        }

        // Validate password
        if (password.length() < 6) {
            throw new IllegalArgumentException(
                    "Password must be at least 6 characters"
            );
        }

        // Check OTP verification
        Otp otpRecord = otpRepository
                .findByEmailAndVerifiedTrue(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Please verify your email before registering"
                ));

        // Check OTP expiration
        if (OffsetDateTime.now().isAfter(otpRecord.getExpiresAt())) {

            otpRepository.deleteByEmail(email);

            throw new IllegalArgumentException(
                    "OTP verification has expired. Please verify your email again."
            );
        }

        // Check duplicate email
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }

        // Check duplicate USN
        if (studentRepository.existsByUsn(usn)) {
            throw new IllegalArgumentException(
                    "USN " + usn + " is already registered"
            );
        }

        // Create user
        User user = new User(
                name,
                email,
                passwordEncoder.encode(password),
                Role.STUDENT
        );

        // Save user
        User savedUser = userRepository.save(user);

        // Create student with entered USN
        Student student = new Student(usn, savedUser);

        // Save student
        studentRepository.save(student);

        // Delete OTP after successful registration
        otpRepository.deleteByEmail(email);

        return new ApiResponse(
                true,
                "Student registered successfully with USN: " + usn
        );
    }


    @Transactional
    public ApiResponse resetPassword(ResetPasswordRequest req) {

        String email = req.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No account found with this email"));

        Otp otpRecord = otpRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No OTP requested for this email"));

        validateOtpCode(otpRecord, req.getOtp());

        user.setPasswordHash(
                passwordEncoder.encode(req.getNewPassword()));

        userRepository.save(user);

        otpRepository.deleteByEmail(email);

        return new ApiResponse(
                true,
                "Password reset successfully. You can now log in with your new password.");
    }

    private void validateOtpCode(
            Otp otpRecord, String submittedOtp) {

        if (OffsetDateTime.now().isAfter(
                otpRecord.getExpiresAt())) {

            throw new IllegalArgumentException(
                    "OTP code has expired. Please request a new one.");
        }

        if (!otpRecord.getOtpCode().equals(submittedOtp)) {

            int remaining =
                    otpService.recordFailedAttemptAndGetRemaining(
                            otpRecord.getEmail());

            if (remaining <= 0) {

                throw new IllegalArgumentException(
                        "Too many failed attempts. OTP has been invalidated. Please request a new one.");

            } else {

                throw new IllegalArgumentException(
                        "Invalid OTP code. "
                                + remaining + " attempt(s) remaining.");
            }
        }
    }

    public LoginResponse login(LoginRequest req) {

        String identifier = req.getIdentifier().trim();

        User user;

        if (identifier.contains("@")) {

            user = userRepository.findByEmail(
                    identifier.toLowerCase()
            ).orElseThrow(() -> new IllegalArgumentException(
                    "Invalid email/USN or password"
            ));

        } else {

            Student student = studentRepository.findByUsn(
                    identifier.toUpperCase()
            ).orElseThrow(() -> new IllegalArgumentException(
                    "Invalid email/USN or password"
            ));

            user = student.getUser();
        }

        if (!passwordEncoder.matches(
                req.getPassword(),
                user.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Invalid email/USN or password"
            );
        }

        String token = jwtUtil.generateToken(user);

        return new LoginResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name()
        );
    }
    @Transactional
    public ApiResponse verifyOtp(VerifyOtpRequest req) {

        String email = req.getEmail().trim().toLowerCase();

        if (!isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email address");
        }

        Otp otpRecord = otpRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No OTP requested for this email"));

        validateOtpCode(otpRecord, req.getOtp());

        otpRecord.setVerified(true);
        otpRepository.save(otpRecord);

        return new ApiResponse(
                true,
                "OTP verified successfully"
        );
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getStudentProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"
                ));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Student profile not found"
                ));

        return new StudentProfileResponse(
                student.getUsn(),
                user.getName(),
                user.getEmail()
        );
    }

}
