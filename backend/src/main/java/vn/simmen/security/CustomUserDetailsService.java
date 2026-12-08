package vn.simmen.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService, UserDetailsPasswordService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String clean = (username != null) ? username.trim() : "";
        User user = userRepository.findByUsername(clean)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + clean));
        return new SimmenUserDetails(user);
    }

    @Override
    @Transactional
    public UserDetails updatePassword(UserDetails userDetails, String newPassword) {
        String clean = userDetails.getUsername() != null ? userDetails.getUsername().trim() : "";
        User user = userRepository.findByUsername(clean)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + clean));
        user.setPassword(newPassword);
        User saved = userRepository.save(user);
        log.info("Upgraded legacy password encoding to BCrypt for username={}", clean);
        return new SimmenUserDetails(saved);
    }
}
