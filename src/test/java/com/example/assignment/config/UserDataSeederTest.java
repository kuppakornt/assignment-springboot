package com.example.assignment.config;

import com.example.assignment.model.User;
import com.example.assignment.repository.InMemoryUserRepository;
import com.example.assignment.testutil.UserTestModels;
import org.instancio.Instancio;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(InstancioExtension.class)
class UserDataSeederTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private InMemoryUserRepository userRepository;
    private MockRestServiceServer mockServer;
    private UserDataSeeder seeder;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        seeder = new UserDataSeeder(userRepository, builder.build());
    }

    @Test
    void run_whenApiReturns200WithUsers_seedsRemoteUsersAndAdvancesIdSequence() {
        User first = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getId), 1L)
                .create();
        User second = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getId), 10L)
                .create();
        String json = objectMapper.writeValueAsString(List.of(first, second));

        mockServer.expect(requestTo(UserDataSeeder.USERS_API_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        seeder.run(new DefaultApplicationArguments());

        mockServer.verify();
        List<User> seeded = userRepository.findAll();
        assertThat(seeded).hasSize(2);
        assertThat(seeded.get(0).getId()).isEqualTo(1L);
        assertThat(seeded.get(0).getName()).isEqualTo(first.getName());
        assertThat(seeded.get(1).getId()).isEqualTo(10L);

        User newlyCreated = userRepository.save(Instancio.create(UserTestModels.newUserModel()));
        assertThat(newlyCreated.getId()).isEqualTo(11L);
    }

    @Test
    void run_whenApiReturnsEmptyList_fallsBackToLocalUsers() {
        mockServer.expect(requestTo(UserDataSeeder.USERS_API_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        seeder.run(new DefaultApplicationArguments());

        mockServer.verify();
        assertFallbackSeeded();
    }

    @Test
    void run_whenApiReturnsNon200Status_fallsBackToLocalUsers() {
        mockServer.expect(requestTo(UserDataSeeder.USERS_API_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        seeder.run(new DefaultApplicationArguments());

        mockServer.verify();
        assertFallbackSeeded();
    }

    @Test
    void run_whenApiReturnsServerError_fallsBackToLocalUsers() {
        mockServer.expect(requestTo(UserDataSeeder.USERS_API_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        seeder.run(new DefaultApplicationArguments());

        mockServer.verify();
        assertFallbackSeeded();
    }

    @Test
    void run_whenNetworkErrorOccurs_fallsBackToLocalUsers() {
        mockServer.expect(requestTo(UserDataSeeder.USERS_API_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(request -> {
                    throw new ResourceAccessException("Read timed out");
                });

        seeder.run(new DefaultApplicationArguments());

        mockServer.verify();
        assertFallbackSeeded();
    }

    private void assertFallbackSeeded() {
        List<User> seeded = userRepository.findAll();
        assertThat(seeded).hasSize(3);
        assertThat(seeded).extracting(User::getName)
                .containsExactly("Nadia Lindholm", "Kenji Takahashi", "Camila Orozco");

        User next = userRepository.save(Instancio.create(UserTestModels.newUserModel()));
        assertThat(next.getId()).isEqualTo(4L);
    }
}
