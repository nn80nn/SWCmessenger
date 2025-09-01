package nvi.server.swcmessenger.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nvi.server.swcmessenger.databases.ClientRepository;
import nvi.server.swcmessenger.models.Client;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClientService {

    private final ClientRepository clientRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);
    private final JwtService jwtService;

    public boolean clientExists(String email) {
        return clientRepository.findByEmail(email).isPresent();
    }

    public Client authenticateClient(String email, String password) {
        Optional<Client> clientOptional = clientRepository.findByEmail(email);
        if (clientOptional.isPresent()) {
            Client client = clientOptional.get();
            if (passwordEncoder.matches(password, client.getPasswordHash())) {
                log.info("Authentication successful for email: {}", email);
                return client;
            }
        }
        log.warn("Authentication failed for email: {}", email);
        return null;
    }

    public Client createClient(Client client, String rawPassword) {
        if (clientExists(client.getEmail())) {
            throw new IllegalArgumentException("Клиент с таким email уже существует");
        }
        client.setPasswordHash(passwordEncoder.encode(rawPassword));
        Client savedClient = clientRepository.save(client);
        log.info("New client created: {}", savedClient.getEmail());
        return savedClient;
    }

    public String getEmailFromToken(String token) {
        return jwtService.extractEmail(token);
    }
}
