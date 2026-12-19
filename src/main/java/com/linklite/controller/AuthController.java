package com.linklite.controller;

import com.linklite.dto.AuthDtos.*;
import com.linklite.model.User;
import com.linklite.repository.UserRepository;
import com.linklite.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final JwtService jwt;

  public AuthController(UserRepository u, PasswordEncoder e, JwtService j) {
    users = u;
    encoder = e;
    jwt = j;
  }

  @PostMapping("/register")
  public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
    String email = r.email().trim().toLowerCase();
    if (users.existsByEmail(email))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
    User u = new User();
    u.setName(r.name().trim());
    u.setEmail(email);
    u.setPassword(encoder.encode(r.password()));
    u = users.save(u);
    return new AuthResponse(jwt.generate(u.getId()), u.getName(), u.getEmail());
  }

  @PostMapping("/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest r) {
    User u =
        users
            .findByEmail(r.email().trim().toLowerCase())
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid email or password"));
    if (!encoder.matches(r.password(), u.getPassword()))
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    return new AuthResponse(jwt.generate(u.getId()), u.getName(), u.getEmail());
  }
}
