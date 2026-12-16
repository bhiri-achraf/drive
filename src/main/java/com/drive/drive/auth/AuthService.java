package com.drive.drive.auth;

import com.drive.drive.common.config.AppProperties;
import com.drive.drive.common.exception.ConflictException;
import com.drive.drive.common.exception.ForbiddenException;
import com.drive.drive.common.exception.UnauthorizedException;
import com.drive.drive.security.JwtService;
import com.drive.drive.user.UserEntity;
import com.drive.drive.user.UserRepository;
import com.drive.drive.user.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    // false on the public demo server (app.registration-open)
    private final boolean registrationOpen;
    private final String fakeHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService,
                       AppProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.fakeHash = passwordEncoder.encode("nobody has this password");
        this.registrationOpen = properties.registrationOpen();
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (!registrationOpen) {
            throw new ForbiddenException("Registration is closed");
        }
        String email = request.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already exists");
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setFullName(request.fullName());
        user.setAvatarUrl(request.avatarUrl());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        // role, active, quota and used bytes keep their defaults from UserEntity
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public TokenResponse login(LoginRequest request, String userAgent, String ip) {
        UserEntity user = userRepository.findByEmail(request.email().toLowerCase(Locale.ROOT)).orElse(null);

        // unknown email: check a fake hash, so the answer takes the same time
        String hash = user == null ? fakeHash : user.getPasswordHash();
        boolean passwordOk = passwordEncoder.matches(request.password(), hash);

        // same message for every case, so a stranger can't learn who has an account
        if (user == null || !passwordOk || !user.isActive()) {
            throw new UnauthorizedException("Wrong email or password");
        }
        String refreshToken = refreshTokenService.open(user, userAgent, ip);
        return new TokenResponse(jwtService.createAccessToken(user), refreshToken);
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        RefreshTokenService.Renewed renewed = refreshTokenService.renew(request.refreshToken());
        return new TokenResponse(jwtService.createAccessToken(renewed.user()), renewed.refreshToken());
    }

    @Transactional
    public void logout(RefreshRequest request) {
        refreshTokenService.close(request.refreshToken());
    }
}
