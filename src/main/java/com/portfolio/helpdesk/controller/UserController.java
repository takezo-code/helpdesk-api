package com.portfolio.helpdesk.controller;

import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {

    /**
     * @AuthenticationPrincipal gives the User that JwtAuthenticationFilter put in the SecurityContext.
     */
    @GetMapping("/me")
    @Operation(summary = "Get the logged-in user")
    public UserResponse me(@AuthenticationPrincipal User user) {
        return UserResponse.from(user);
    }
}
