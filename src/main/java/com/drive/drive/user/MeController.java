package com.drive.drive.user;

import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;

    // the id comes from the token, never from the URL: nobody can ask for someone else
    @GetMapping
    public UserResponse me(@CurrentUserId Long userId) {
        return userService.findById(userId);
    }
}
