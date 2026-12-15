package com.example.assignment.config;

import com.example.assignment.model.User;
import com.example.assignment.repository.InMemoryUserRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

@Slf4j
@Component
public class UserDataSeeder implements ApplicationRunner {

    static final String USERS_API_URL = "https://jsonplaceholder.typicode.com/users";

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

    private final InMemoryUserRepository userRepository;
    private final RestClient restClient;

    @Autowired
    public UserDataSeeder(InMemoryUserRepository userRepository) {
        this(userRepository, createRestClient());
    }

    UserDataSeeder(InMemoryUserRepository userRepository, RestClient restClient) {
        this.userRepository = userRepository;
        this.restClient = restClient;
    }

    private static RestClient createRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            ResponseEntity<List<User>> response = restClient.get()
                    .uri(USERS_API_URL)
                    .retrieve()
                    .toEntity(new ParameterizedTypeReference<>() {});

            List<User> users = response.getBody();
            if (response.getStatusCode() == HttpStatus.OK && ObjectUtils.isNotEmpty(users)) {
                userRepository.saveAll(users);
                log.info("Seeded {} users from {}", users.size(), USERS_API_URL);
                return;
            }

            throw new IllegalStateException(
                    "Unexpected response from users seed API: status=" + response.getStatusCode()
                            + ", count=" + (ObjectUtils.isEmpty(users) ? 0 : users.size())
            );
        } catch (Exception ex) {
            log.warn("Failed to seed users from {}; falling back to local sample data: {}", USERS_API_URL, ex.getMessage());
            List<User> fallbackUsers = fallbackUsers();
            userRepository.saveAll(fallbackUsers);
            log.info("Seeded {} local fallback users", fallbackUsers.size());
        }
    }

    private List<User> fallbackUsers() {
        return List.of(
                User.builder()
                        .id(1L)
                        .name("Nadia Lindholm")
                        .username("nlindholm")
                        .email("nadia.lindholm@nordicfield.example")
                        .phone("+46-8-555-0142")
                        .website("https://nordicfield.example")
                        .build(),
                User.builder()
                        .id(2L)
                        .name("Kenji Takahashi")
                        .username("ktakahashi")
                        .email("kenji.takahashi@kurokawa-labs.example")
                        .phone("+81-3-5550-0198")
                        .website("https://kurokawa-labs.example")
                        .build(),
                User.builder()
                        .id(3L)
                        .name("Camila Orozco")
                        .username("corozco")
                        .email("camila.orozco@solaris-studio.example")
                        .phone("+34-91-555-0175")
                        .website("https://solaris-studio.example")
                        .build()
        );
    }
}
