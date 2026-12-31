package com.foodiehub.security;

import com.foodiehub.model.UserAccount;
import com.foodiehub.repository.UserAccountRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.Collections;

@Service
public class FoodieUserDetailsService implements UserDetailsService {
    private final UserAccountRepository users;
    public FoodieUserDetailsService(UserAccountRepository users) { this.users = users; }

    @Override public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserAccount user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return new org.springframework.security.core.userdetails.User(user.getEmail(), user.getPasswordHash(),
            Collections.singletonList(new SimpleGrantedAuthority(user.getRole())));
    }
}