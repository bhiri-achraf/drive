package com.drive.drive.auth;

import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final RefreshTokenService refreshTokenService;

    @GetMapping
    public List<SessionResponse> findAll(@CurrentUserId Long userId) {
        return refreshTokenService.findActive(userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(@CurrentUserId Long userId, @PathVariable Long id) {
        refreshTokenService.closeOne(userId, id);
    }
}
