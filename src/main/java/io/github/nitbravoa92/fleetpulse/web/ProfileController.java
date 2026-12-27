package io.github.nitbravoa92.fleetpulse.web;

import io.github.nitbravoa92.fleetpulse.security.DeskRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
class ProfileController {

    @GetMapping
    ProfileResponse me(Authentication authentication) {
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElse("");
        return new ProfileResponse(authentication.getName(), role, DeskRole.labelFor(role));
    }

    record ProfileResponse(String username, String role, String roleLabel) {
    }
}
