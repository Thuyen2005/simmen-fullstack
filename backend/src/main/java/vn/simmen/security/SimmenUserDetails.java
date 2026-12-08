package vn.simmen.security;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import vn.simmen.entity.User;

public class SimmenUserDetails implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Integer userId;
    private final String username;
    private volatile String fullName;
    private final String password;
    private final Integer role;
    private final boolean enabled;

    public SimmenUserDetails(User user) {
        this.userId = user.getUserId();
        this.username = user.getUsername();
        this.fullName = user.getFullName();
        this.password = user.getPassword();
        this.role = user.getRole() != null ? user.getRole() : 0;
        this.enabled = Boolean.TRUE.equals(user.getActive());
    }

    public Integer getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Integer getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String authority = (role == 1) ? "ROLE_ADMIN" : "ROLE_USER";
        return List.of(new SimpleGrantedAuthority(authority));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SimmenUserDetails other)) {
            return false;
        }
        String left = username != null ? username.toLowerCase(Locale.ROOT) : null;
        String right = other.username != null ? other.username.toLowerCase(Locale.ROOT) : null;
        return Objects.equals(left, right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username != null ? username.toLowerCase(Locale.ROOT) : null);
    }
}
