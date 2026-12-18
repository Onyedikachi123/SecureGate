package com.javapratice.securegate.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserSeeder implements ApplicationRunner {

    private final JdbcClient jdbc;
    private final PasswordEncoder encoder;
    private final String servicePassword;
    private final String analystPassword;
    private final String adminPassword;

    public UserSeeder(JdbcClient jdbc,
                      PasswordEncoder encoder,
                      @Value("${securegate.users.service-password}") String servicePassword,
                      @Value("${securegate.users.analyst-password}") String analystPassword,
                      @Value("${securegate.users.admin-password}") String adminPassword) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.servicePassword = servicePassword;
        this.analystPassword = analystPassword;
        this.adminPassword = adminPassword;
    }

    // Adds the starting users only when nobody exists yet. Later changes are made in the database.
    @Override
    public void run(ApplicationArguments args) {
        Long existing = jdbc.sql("select count(*) from users").query(Long.class).single();
        if (existing > 0) {
            return;
        }
        add("service", servicePassword, "SERVICE");
        add("analyst", analystPassword, "ANALYST");
        add("admin", adminPassword, "ADMIN");
    }

    private void add(String username, String password, String role) {
        jdbc.sql("insert into users (username, password_hash, role) values (:u, :p, :r)")
                .param("u", username)
                .param("p", encoder.encode(password))
                .param("r", role)
                .update();
    }
}