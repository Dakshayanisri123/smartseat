package com.smartseat.security;

import com.smartseat.entity.User;
import com.smartseat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String trimmed = identifier == null ? "" : identifier.trim();
        User user = userRepository.findByEmailIgnoreCase(trimmed)
            .or(() -> userRepository.findByRollNumber(trimmed))
            .orElseThrow(() -> new UsernameNotFoundException("User not found for identifier: " + trimmed));
        return new UserPrincipal(user);
    }
}
