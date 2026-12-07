package org.se.lab;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class DatabaseUserDetailsService implements UserDetailsService
{
    @Autowired
    private UserAccountRepository repository;

    @Override
    public UserDetails loadUserByUsername(String username)
        throws UsernameNotFoundException
    {
        Optional<UserAccount> optionalUser =
                repository.findByUsername(username);
        if(optionalUser.isPresent())
        {
            UserAccount user = optionalUser.get();
            return User.withUsername(user.getUsername())
                    .password(user.getPassword())
                    .roles(user.getRole())
                    .build();
        }
        else
        {
            throw new UsernameNotFoundException("Unknown user: " + username);
        }
    }
}
