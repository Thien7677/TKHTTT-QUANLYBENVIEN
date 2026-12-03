package com.saigonhealthcare.config;

import com.saigonhealthcare.common.model.Role;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

/**
 * Configures Spring Security with 7 system roles matching SaiGon HealthCare specifications.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/login", "/access-denied", "/css/**", "/js/**", "/images/**", "/h2-console/**", "/error/**").permitAll()
                        .requestMatchers("/portal").authenticated()
                        .requestMatchers("/paraclinical/attachments/**").authenticated()
                        .requestMatchers("/paraclinical/services/**")
                        .hasAnyRole(Role.TECHNICIAN.name(), Role.ADMIN.name())
                        .requestMatchers("/paraclinical/**")
                        .hasAnyRole(Role.TECHNICIAN.name(), Role.ADMIN.name())
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"))
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(roleAwareSuccessHandler())
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"));
        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler roleAwareSuccessHandler() {
        return (request, response, authentication) -> {
            boolean isClsStaff = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch(auth -> "ROLE_TECHNICIAN".equals(auth) || "ROLE_ADMIN".equals(auth));
            response.sendRedirect(request.getContextPath() + (isClsStaff ? "/paraclinical" : "/portal"));
        };
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        String encoded = encoder.encode("123456");
        UserDetails technician = User.withUsername("tech_thien").password(encoded).roles(Role.TECHNICIAN.name()).build();
        UserDetails admin = User.withUsername("admin_linh").password(encoded).roles(Role.ADMIN.name()).build();
        UserDetails doctor = User.withUsername("doctor_thuan").password(encoded).roles(Role.DOCTOR.name()).build();
        UserDetails receptionist = User.withUsername("reception_tu").password(encoded).roles(Role.RECEPTIONIST.name()).build();
        UserDetails cashier = User.withUsername("cashier_linh").password(encoded).roles(Role.CASHIER.name()).build();
        UserDetails pharmacist = User.withUsername("pharm_hai").password(encoded).roles(Role.PHARMACIST.name()).build();
        UserDetails patientA = User.withUsername("patient_a").password(encoded).roles(Role.PATIENT.name()).build();
        UserDetails patientB = User.withUsername("patient_b").password(encoded).roles(Role.PATIENT.name()).build();
        return new InMemoryUserDetailsManager(
                technician, admin, doctor, receptionist, cashier, pharmacist, patientA, patientB);
    }
}
