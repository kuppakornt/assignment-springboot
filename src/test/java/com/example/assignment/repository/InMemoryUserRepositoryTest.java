package com.example.assignment.repository;

import com.example.assignment.exception.UserStoreCapacityExceededException;
import com.example.assignment.model.User;
import com.example.assignment.testutil.UserTestModels;
import org.instancio.Instancio;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;

@ExtendWith(InstancioExtension.class)
class InMemoryUserRepositoryTest {

    @Test
    void save_whenMaxCapacityReached_throwsUserStoreCapacityExceededException() {
        InMemoryUserRepository repository = new InMemoryUserRepository(2);

        User first = repository.save(Instancio.create(UserTestModels.newUserModel()));
        User second = repository.save(Instancio.create(UserTestModels.newUserModel()));
        User overflowCandidate = Instancio.create(UserTestModels.newUserModel());

        assertThatThrownBy(() -> repository.save(overflowCandidate))
                .isInstanceOf(UserStoreCapacityExceededException.class)
                .hasMessageContaining("2");

        // Overwriting an existing ID is still allowed at capacity
        User replacement = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getId), first.getId())
                .create();
        User overwritten = repository.save(replacement);
        assertThat(overwritten.getName()).isEqualTo(replacement.getName());

        // Deleting frees capacity for a new record
        assertThat(repository.deleteById(second.getId())).isTrue();
        User third = repository.save(Instancio.create(UserTestModels.newUserModel()));
        assertThat(third.getId()).isEqualTo(3L);
    }

    @Test
    void saveAll_advancesAtomicIdSequencePastMaxSeededId() {
        InMemoryUserRepository repository = new InMemoryUserRepository(10);

        User seededLow = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getId), 2L)
                .create();
        User seededHigh = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getId), 15L)
                .create();

        repository.saveAll(List.of(seededLow, seededHigh));

        User next = repository.save(Instancio.create(UserTestModels.newUserModel()));
        assertThat(next.getId()).isEqualTo(16L);
    }

    @Test
    void repositoryMethods_returnDefensiveCopiesToPreventInternalStateMutation() {
        InMemoryUserRepository repository = new InMemoryUserRepository(10);

        User input = Instancio.create(UserTestModels.newUserModel());
        String originalName = input.getName();

        User saved = repository.save(input);
        saved.setName("Mutated After Save");

        User fetched = repository.findById(saved.getId()).orElseThrow();
        assertThat(fetched.getName()).isEqualTo(originalName);
        fetched.setName("Mutated After FindById");

        List<User> all = repository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.get(0).getName()).isEqualTo(originalName);
        all.get(0).setName("Mutated After FindAll");

        assertThat(repository.findById(saved.getId()).orElseThrow().getName())
                .isEqualTo(originalName);
    }
}
