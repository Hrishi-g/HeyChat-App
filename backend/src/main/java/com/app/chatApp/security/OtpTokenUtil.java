package com.app.chatApp.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Date;
import javax.crypto.Mac;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.app.chatApp.dto.SignupDto;
import com.app.chatApp.vo.RegisteredUsers;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class OtpTokenUtil {

    @Value("${otp.secret}")
    private String otpSecret;

    private SecretKey getSignKey() {
        return Keys.hmacShaKeyFor(otpSecret.getBytes(StandardCharsets.UTF_8));
    }

    private String hashOtp(String mblNo, String otp) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(getSignKey());
            byte[] hmacBytes = mac.doFinal((mblNo + ":" + otp.trim()).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hmacBytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to hash OTP", e);
        }
    }

    public String generateLoginOtpToken(String mblNo, String email, String otp) {
        String otpHmac = hashOtp(mblNo, otp);
        return Jwts.builder()
                .subject(mblNo)
                .claim("email", email)
                .claim("otpHmac", otpHmac)
                .claim("type", "login_otp")
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 5)) // 5 minutes TTL
                .signWith(getSignKey(), Jwts.SIG.HS256)
                .compact();
    }

    public String generateSignupOtpToken(SignupDto dto, String encodedPassword, String otp) {
        String otpHmac = hashOtp(dto.getMblNo(), otp);
        return Jwts.builder()
                .subject(dto.getMblNo())
                .claim("name", dto.getName())
                .claim("email", dto.getEmail())
                .claim("pass", encodedPassword)
                .claim("dob", dto.getDob())
                .claim("gender", dto.getGender())
                .claim("imgUrl", dto.getImgUrl())
                .claim("otpHmac", otpHmac)
                .claim("type", "signup_otp")
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 5)) // 5 minutes TTL
                .signWith(getSignKey(), Jwts.SIG.HS256)
                .compact();
    }

    public Claims verifyLoginOtpToken(String token, String mblNo, String enteredOtp) {
        if (token == null || token.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Verification token missing");
        }
        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(getSignKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid verification token");
        }

        if (!"login_otp".equals(claims.get("type", String.class))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token type");
        }

        if (!mblNo.equals(claims.getSubject())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Mobile number mismatch");
        }

        String expectedHmac = claims.get("otpHmac", String.class);
        String actualHmac = hashOtp(mblNo, enteredOtp);
        if (expectedHmac == null || !MessageDigest.isEqual(expectedHmac.getBytes(StandardCharsets.UTF_8),
                actualHmac.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        }

        return claims;
    }

    public RegisteredUsers verifySignupOtpToken(String token, String mblNo, String enteredOtp) {
        if (token == null || token.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Verification token missing");
        }
        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(getSignKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid verification token");
        }

        if (!"signup_otp".equals(claims.get("type", String.class))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token type");
        }

        if (!mblNo.equals(claims.getSubject())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Mobile number mismatch");
        }

        String expectedHmac = claims.get("otpHmac", String.class);
        String actualHmac = hashOtp(mblNo, enteredOtp);
        if (expectedHmac == null || !MessageDigest.isEqual(expectedHmac.getBytes(StandardCharsets.UTF_8),
                actualHmac.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        }

        RegisteredUsers newUser = new RegisteredUsers();
        newUser.setMblNo(claims.getSubject());
        newUser.setName(claims.get("name", String.class));
        newUser.setEmail(claims.get("email", String.class));
        newUser.setPass(claims.get("pass", String.class));
        newUser.setDob(claims.get("dob", String.class));
        newUser.setGender(claims.get("gender", String.class));
        newUser.setImgUrl(claims.get("imgUrl", String.class));
        return newUser;
    }
}

