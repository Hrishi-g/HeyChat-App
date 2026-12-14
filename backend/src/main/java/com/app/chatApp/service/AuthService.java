package com.app.chatApp.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import java.util.concurrent.CompletableFuture;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.app.chatApp.dto.LoginDto;
import com.app.chatApp.dto.SignupDto;
import com.app.chatApp.repository.RegisteredUsersRepo;
import com.app.chatApp.security.JwtUtil;
import com.app.chatApp.security.OtpTokenUtil;
import com.app.chatApp.vo.RegisteredUsers;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

@Service
@SuppressWarnings("null")
public class AuthService {

    private final RegisteredUsersRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final OtpTokenUtil otpTokenUtil;
    private final EmailService emailService;
    private final ObjectMapper objectMapper = new ObjectMapper();


    public AuthService(RegisteredUsersRepo userRepo, PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager, JwtUtil jwtUtil,
            OtpTokenUtil otpTokenUtil, EmailService emailService) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.otpTokenUtil = otpTokenUtil;
        this.emailService = emailService;
    }

    public ResponseEntity<String> signUp(SignupDto userDto) {
        RegisteredUsers user = userRepo.findByMblNoOrEmail(userDto.getMblNo(), userDto.getEmail()).orElse(null);
        if (user != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already registered");
        }

        if (!userDto.getPass().equals(userDto.getConfirmPass())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password does not match");
        }

        // Generate new OTP
        Random random = new Random();
        int otp = random.nextInt(900000) + 100000;
        String otpStr = String.valueOf(otp);

        // Pre-encode password so raw password is never stored in the signed token
        String encodedPassword = passwordEncoder.encode(userDto.getPass());

        // Generate stateless signed cryptographic token containing registration claims
        String verificationToken = otpTokenUtil.generateSignupOtpToken(userDto, encodedPassword, otpStr);

        // Send OTP directly via EmailService asynchronously
        CompletableFuture.runAsync(() -> {
            try {
                emailService.sendSignupOTP(userDto.getEmail(), otpStr, userDto.getName());
            } catch (Exception e) {
                // System.err.println("Failed to send signup email: " + e.getMessage());
                e.printStackTrace();
            }
        });

        // System.out.println("Signup OTP: " + otpStr);

        try {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "OTP sent successfully");
            response.put("email", userDto.getEmail());
            response.put("verificationToken", verificationToken);
            response.put("ttl", 300);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(response));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize response", e);
        }
    }

    public ResponseEntity<String> verifySignup(String mblNo, String otp, String verificationToken) {
        RegisteredUsers newUser = otpTokenUtil.verifySignupOtpToken(verificationToken, mblNo, otp);

        // Ensure user was not registered in the interim
        if (userRepo.findByMblNoOrEmail(newUser.getMblNo(), newUser.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already registered");
        }

        userRepo.save(newUser);
        return ResponseEntity.ok("User Registered Successfully");
    }

    public ResponseEntity<String> login(LoginDto userDto, String clientType, HttpServletResponse httpResponse) {
        try {
            Authentication auth = authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(userDto.getMblNo(), userDto.getPass()));

            RegisteredUsers user = (RegisteredUsers) auth.getPrincipal();
            // System.out.println("User Details: " + user.toString());

            Random random = new Random();
            int otp = random.nextInt(900000) + 100000;
            String otpStr = String.valueOf(otp);

            // Generate stateless signed cryptographic token using dedicated otp.secret
            String verificationToken = otpTokenUtil.generateLoginOtpToken(user.getMblNo(), user.getEmail(), otpStr);

            // Send OTP directly via EmailService asynchronously
            CompletableFuture.runAsync(() -> {
                try {
                    emailService.sendLoginOTP(user.getEmail(), otpStr, user.getName());
                } catch (Exception e) {
                    // System.err.println("Failed to send login email: " + e.getMessage());
                    e.printStackTrace();
                }
            });

            // System.out.println("Login OTP: " + otpStr);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "OTP sent successfully");
            response.put("email", user.getEmail());
            response.put("verificationToken", verificationToken);
            response.put("ttl", 300);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(response));
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Credentials");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to process login", e);
        }
    }

    public ResponseEntity<String> verifyOtpAndLogin(String mblNo, String otp, String verificationToken,
            String clientType, HttpServletResponse httpResponse) {
        otpTokenUtil.verifyLoginOtpToken(verificationToken, mblNo, otp);

        RegisteredUsers user = userRepo.findUserByMblNo(mblNo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String jwtToken = jwtUtil.generateJwtToken(user);

        return ResponseEntity.ok("Token: " + jwtToken);
    }

    public ResponseEntity<String> logout(HttpServletResponse httpResponse) {
        return ResponseEntity.ok("Logout Success");
    }
}
