package com.fintrack.userservice.service;

import com.fintrack.userservice.dto.UserDtos.*;
import com.fintrack.userservice.model.User;
import com.fintrack.userservice.repository.UserRepository;
import com.fintrack.userservice.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * CONCEPT: Service layer — all business logic lives here.
 * Controllers are thin (only HTTP handling).
 * Repositories are thin (only DB queries).
 * Services are where decisions are made.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final JavaMailSender mailSender;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String OTP_PREFIX = "otp:";
    private static final long OTP_TTL_MINUTES = 10;

    // ── REGISTER ────────────────────────────────────────────────────────

    @Transactional  // if anything fails, DB rolls back
    public UserResponse register(RegisterRequest request) {
        // Validate uniqueness
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered: " + request.email());
        }
        if (request.phone() != null && userRepository.existsByPhone(request.phone())) {
            throw new IllegalArgumentException("Phone already registered");
        }

        // Build user entity — password is BCrypt hashed
        var user = User.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .roles(Set.of(User.Role.ROLE_CUSTOMER))  // default role
                .build();

        var saved = userRepository.save(user);
        log.info("New user registered: {}", saved.getEmail());

        // Send welcome email asynchronously — doesn't block the response
        sendWelcomeEmailAsync(saved);

        return UserResponse.from(saved);
    }

    // ── LOGIN ───────────────────────────────────────────────────────────

    public AuthResponse login(LoginRequest request) {
        // Spring Security handles password verification
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (Exception e) {
            throw new BadCredentialsException("Invalid email or password");
        }

        var user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        // Build JWT claims — roles go into the token payload
        var claims = Map.<String, Object>of(
                "userId", user.getId(),
                "name", user.getFullName(),
                "roles", user.getRoles().stream().map(Enum::name).toList()
        );

        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), claims);
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        log.info("User logged in: {}", user.getEmail());
        return AuthResponse.of(accessToken, refreshToken, 900L, UserResponse.from(user));
    }

    // ── FORGOT PASSWORD (OTP flow) ──────────────────────────────────────

    public void forgotPassword(ForgotPasswordRequest request) {
        var user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Email not found"));

        // Generate 6-digit OTP
        String otp = String.format("%06d", new Random().nextInt(999999));

        // Store OTP in Redis with 10-minute expiry
        // Key: "otp:ajay@email.com" → Value: "123456"
        redisTemplate.opsForValue().set(
                OTP_PREFIX + request.email(),
                otp,
                OTP_TTL_MINUTES,
                TimeUnit.MINUTES
        );

        // Send OTP email asynchronously
        sendOtpEmailAsync(user.getEmail(), user.getFirstName(), otp);
        log.info("OTP sent to: {}", request.email());
    }

    // ── RESET PASSWORD ──────────────────────────────────────────────────

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        // Verify OTP from Redis
        String storedOtp = redisTemplate.opsForValue().get(OTP_PREFIX + request.email());

        if (storedOtp == null) {
            throw new IllegalArgumentException("OTP expired. Please request a new one.");
        }
        if (!storedOtp.equals(request.otp())) {
            throw new IllegalArgumentException("Invalid OTP");
        }

        var user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // Delete OTP from Redis — can only be used once
        redisTemplate.delete(OTP_PREFIX + request.email());
        log.info("Password reset successful for: {}", request.email());
    }

    // ── GET PROFILE ─────────────────────────────────────────────────────

    public UserResponse getProfile(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return UserResponse.from(user);
    }

    // ── ASYNC EMAIL METHODS ─────────────────────────────────────────────

    @Async  // runs in a separate thread — doesn't slow down the API response
    public void sendWelcomeEmailAsync(User user) {
        var message = new SimpleMailMessage();
        message.setTo(user.getEmail());
        message.setSubject("Welcome to FinTrack!");
        message.setText("""
                Hi %s,
                
                Welcome to FinTrack — your smart banking platform!
                
                Your account has been created successfully.
                
                Best regards,
                The FinTrack Team
                """.formatted(user.getFirstName()));
        mailSender.send(message);
        log.info("Welcome email sent to: {}", user.getEmail());
    }

    @Async
    public void sendOtpEmailAsync(String email, String firstName, String otp) {
        var message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("FinTrack — Password Reset OTP");
        message.setText("""
                Hi %s,
                
                Your OTP for password reset is: %s
                
                This OTP expires in 10 minutes.
                If you didn't request this, ignore this email.
                
                Best regards,
                The FinTrack Team
                """.formatted(firstName, otp));
        mailSender.send(message);
    }
}
