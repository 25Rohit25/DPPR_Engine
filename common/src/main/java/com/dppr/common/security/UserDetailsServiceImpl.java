package com.dppr.common.security;

import com.dppr.common.enums.Role;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    // Simple in-memory user store mapping username to UserDetails
    private final Map<String, UserDetails> users = new HashMap<>();

    public UserDetailsServiceImpl() {
        // Hardcoded ADMIN user
        users.put("admin", new User(
                "admin",
                "{noop}admin123", // {noop} disables password encoding for this hardcoded demo
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + Role.ADMIN.name()))));

        // Hardcoded OPERATOR user
        users.put("operator", new User(
                "operator",
                "{noop}operator123",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + Role.OPERATOR.name()))));

        // Hardcoded USER
        users.put("user", new User(
                "user",
                "{noop}user123",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + Role.USER.name()))));
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserDetails user = users.get(username);
        if (user == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }
        return user;
    }

    // Helper to get consistent UUID per username for payload injection
    public UUID getUserId(String username) {
        return UUID.nameUUIDFromBytes(username.getBytes());
    }

    // Helper to get internal Role from username map
    public Role getUserRole(String username) {
        if (users.get(username).getAuthorities().toString().contains("ADMIN"))
            return Role.ADMIN;
        if (users.get(username).getAuthorities().toString().contains("OPERATOR"))
            return Role.OPERATOR;
        return Role.USER;
    }

    // Dynamic Register Method
    public void register(String username, String password, Role role) {
        if (users.containsKey(username)) {
            throw new RuntimeException("Username already exists");
        }
        users.put(username, new User(
                username,
                "{noop}" + password,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }
}
