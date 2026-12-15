package com.example.assignment.service;

import com.example.assignment.dto.UserRequest;
import com.example.assignment.dto.UserResponse;
import com.example.assignment.exception.UserNotFoundException;
import com.example.assignment.mapper.UserMapper;
import com.example.assignment.model.User;
import com.example.assignment.repository.InMemoryUserRepository;
import com.example.assignment.testutil.UserTestModels;
import org.instancio.Instancio;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, InstancioExtension.class})
class UserServiceTest {

    @Mock
    private InMemoryUserRepository userRepository;

    @Spy
    private UserMapper userMapper = Mappers.getMapper(UserMapper.class);

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void getAllUsers_returnsMappedUserResponses() {
        List<User> users = Instancio.ofList(UserTestModels.validUserModel())
                .size(3)
                .create();
        when(userRepository.findAll()).thenReturn(users);

        List<UserResponse> result = userService.getAllUsers();

        assertThat(result).hasSize(3);
        assertThat(result.get(0).id()).isEqualTo(users.get(0).getId());
        assertThat(result.get(1).username()).isEqualTo(users.get(1).getUsername());
    }

    @Test
    void getUserById_whenFound_returnsUserResponse() {
        User user = Instancio.create(UserTestModels.validUserModel());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        UserResponse response = userService.getUserById(user.getId());

        assertThat(response.id()).isEqualTo(user.getId());
        assertThat(response.email()).isEqualTo(user.getEmail());
        assertThat(response.name()).isEqualTo(user.getName());
    }

    @Test
    void getUserById_whenNotFound_throwsUserNotFoundException() {
        long missingId = Instancio.gen().longs().range(100L, 999L).get();
        when(userRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(missingId))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(String.valueOf(missingId));
    }

    @Test
    void createUser_savesAndReturnsMappedUserResponse() {
        UserRequest request = Instancio.create(UserTestModels.validUserRequestModel());
        User saved = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getName), request.name())
                .set(field(User::getUsername), request.username())
                .set(field(User::getEmail), request.email())
                .set(field(User::getPhone), request.phone())
                .set(field(User::getWebsite), request.website())
                .create();
        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserResponse response = userService.createUser(request);

        assertThat(response.id()).isEqualTo(saved.getId());
        assertThat(response.name()).isEqualTo(request.name());
        assertThat(response.email()).isEqualTo(request.email());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void updateUser_whenFound_returnsUpdatedUserResponse() {
        long userId = Instancio.gen().longs().range(1L, 100L).get();
        UserRequest request = Instancio.create(UserTestModels.validUserRequestModel());
        User updated = Instancio.of(UserTestModels.validUserModel())
                .set(field(User::getId), userId)
                .set(field(User::getName), request.name())
                .set(field(User::getUsername), request.username())
                .set(field(User::getEmail), request.email())
                .set(field(User::getPhone), request.phone())
                .set(field(User::getWebsite), request.website())
                .create();
        when(userRepository.update(eq(userId), any(User.class))).thenReturn(Optional.of(updated));

        UserResponse response = userService.updateUser(userId, request);

        assertThat(response.id()).isEqualTo(userId);
        assertThat(response.name()).isEqualTo(request.name());
    }

    @Test
    void updateUser_whenNotFound_throwsUserNotFoundException() {
        long missingId = Instancio.gen().longs().range(100L, 999L).get();
        UserRequest request = Instancio.of(UserTestModels.validUserRequestModel())
                .ignore(field(UserRequest::phone))
                .ignore(field(UserRequest::website))
                .create();
        when(userRepository.update(eq(missingId), any(User.class))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser(missingId, request))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(String.valueOf(missingId));
    }

    @Test
    void deleteUser_whenFound_deletesSuccessfully() {
        long userId = Instancio.gen().longs().range(1L, 100L).get();
        when(userRepository.deleteById(userId)).thenReturn(true);

        userService.deleteUser(userId);

        verify(userRepository).deleteById(userId);
    }

    @Test
    void deleteUser_whenNotFound_throwsUserNotFoundException() {
        long missingId = Instancio.gen().longs().range(100L, 999L).get();
        when(userRepository.deleteById(missingId)).thenReturn(false);

        assertThatThrownBy(() -> userService.deleteUser(missingId))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(String.valueOf(missingId));
    }
}
