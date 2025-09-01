package nvi.server.swcmessenger.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nvi.server.swcmessenger.models.Client;
import nvi.server.swcmessenger.services.ClientService;
import nvi.server.swcmessenger.services.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final ClientService clientService;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody Client client, @RequestParam String password) {
        try {
            Client savedClient = clientService.createClient(client, password);
            String token = jwtService.generateToken(savedClient.getEmail());
            log.info("User registered successfully: {}", savedClient.getEmail());
            return ResponseEntity.ok(Map.of("token", token, "email", savedClient.getEmail()));
        } catch (IllegalArgumentException e) {
            log.warn("Registration failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Registration error: ", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Внутренняя ошибка сервера"));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestParam String email, @RequestParam String password) {
        try {
            Client client = clientService.authenticateClient(email, password);
            if (client != null) {
                String token = jwtService.generateToken(client.getEmail());
                log.info("User logged in successfully: {}", email);
                return ResponseEntity.ok(Map.of("token", token, "email", client.getEmail()));
            }
            log.warn("Login failed for email: {}", email);
            return ResponseEntity.badRequest().body(Map.of("error", "Неверный логин или пароль"));
        } catch (Exception e) {
            log.error("Login error: ", e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Внутренняя ошибка сервера"));
        }
    }
}
