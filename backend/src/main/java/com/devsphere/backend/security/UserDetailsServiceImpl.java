package com.devsphere.backend.security;

import com.devsphere.backend.repository.UserRepository;
import com.devsphere.backend.config.DatabaseAccessGuard;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository users;
    private final DatabaseAccessGuard databaseGuard;

    public UserDetailsServiceImpl(UserRepository users, DatabaseAccessGuard databaseGuard) {
        this.users = users;
        this.databaseGuard = databaseGuard;
    }

    @Override
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        databaseGuard.requireConfigured();
        return users.findByUsernameOrEmail(usernameOrEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username/email or password."));
    }
}
