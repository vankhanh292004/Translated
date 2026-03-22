package com.translatedoc.controller;

import com.translatedoc.dto.AuthResponse;
import com.translatedoc.dto.LoginRequest;
import com.translatedoc.dto.RegisterRequest;
import com.translatedoc.entity.User;
import com.translatedoc.repository.UserRepository;
import com.translatedoc.security.JwtTokenProvider;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthController(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            return ResponseEntity.badRequest().body(
                    new AuthResponse(null, null, null, null, "Tên đăng nhập đã tồn tại")
            );
        }
        if (userRepository.existsByEmail(request.email())) {
            return ResponseEntity.badRequest().body(
                    new AuthResponse(null, null, null, null, "Email đã được sử dụng")
            );
        }

        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        userRepository.save(user);

        String token = jwtTokenProvider.generateToken(user.getUsername());

        return ResponseEntity.ok(new AuthResponse(
                token,
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                "Đăng ký thành công"
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password())
            );
        } catch (BadCredentialsException e) {
            return ResponseEntity.badRequest().body(
                    new AuthResponse(null, null, null, null, "Sai tên đăng nhập hoặc mật khẩu")
            );
        }

        User user = userRepository.findByUsername(request.username()).orElseThrow();
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtTokenProvider.generateToken(user.getUsername());

        return ResponseEntity.ok(new AuthResponse(
                token,
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                "Đăng nhập thành công"
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.ok(new AuthResponse(null, null, null, null, "Chưa đăng nhập"));
        }

        String token = authHeader.substring(7);
        if (!jwtTokenProvider.validateToken(token)) {
            return ResponseEntity.ok(new AuthResponse(null, null, null, null, "Token không hợp lệ"));
        }

        String username = jwtTokenProvider.getUsernameFromToken(token);
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.ok(new AuthResponse(null, null, null, null, "Người dùng không tồn tại"));
        }

        return ResponseEntity.ok(new AuthResponse(
                token,
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                "OK"
        ));
    }
}
