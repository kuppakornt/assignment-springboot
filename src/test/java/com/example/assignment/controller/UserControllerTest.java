package com.example.assignment.controller;

import com.example.assignment.dto.UserRequest;
import com.example.assignment.dto.UserResponse;
import com.example.assignment.exception.UserNotFoundException;
import com.example.assignment.exception.UserStoreCapacityExceededException;
import com.example.assignment.service.UserService;
import com.example.assignment.testutil.UserTestModels;
import org.instancio.Instancio;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@ExtendWith(InstancioExtension.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    void getAllUsers_returns200WithUserList() throws Exception {
        List<UserResponse> users = Instancio.ofList(UserTestModels.validUserResponseModel())
                .size(2)
                .create();
        when(userService.getAllUsers()).thenReturn(users);

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(users.get(0).id()))
                .andExpect(jsonPath("$[1].username").value(users.get(1).username()));
    }

    @Test
    void getUserById_whenFound_returns200() throws Exception {
        UserResponse user = Instancio.create(UserTestModels.validUserResponseModel());
        when(userService.getUserById(user.id())).thenReturn(user);

        mockMvc.perform(get("/users/{userId}", user.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.id()))
                .andExpect(jsonPath("$.email").value(user.email()));
    }

    @Test
    void getUserById_whenNotFound_returns404ProblemDetail() throws Exception {
        long missingId = 99L;
        when(userService.getUserById(missingId)).thenThrow(new UserNotFoundException(missingId));

        mockMvc.perform(get("/users/{userId}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.detail").value("User not found with id: 99"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.userId").value(99));
    }

    @Test
    void getUserById_whenNonNumericPath_returns404() throws Exception {
        mockMvc.perform(get("/users/abc"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/users/-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_whenValid_returns201WithLocationHeader() throws Exception {
        UserRequest request = Instancio.create(UserTestModels.validUserRequestModel());
        UserResponse created = Instancio.of(UserTestModels.validUserResponseModel())
                .set(field(UserResponse::name), request.name())
                .set(field(UserResponse::username), request.username())
                .set(field(UserResponse::email), request.email())
                .set(field(UserResponse::phone), request.phone())
                .set(field(UserResponse::website), request.website())
                .create();
        when(userService.createUser(any(UserRequest.class))).thenReturn(created);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/users/" + created.id())))
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.name").value(created.name()));
    }

    @Test
    void createUser_whenValidWithThaiNameAndDatasetFormats_returns201() throws Exception {
        UserRequest request = Instancio.of(UserTestModels.validUserRequestModel())
                .set(field(UserRequest::name), "สมชาย ใจดี")
                .set(field(UserRequest::username), "Leopoldo_Corkery.01")
                .set(field(UserRequest::phone), "1-770-736-8031 x56442")
                .set(field(UserRequest::website), "hildegard.org")
                .create();
        UserResponse created = Instancio.of(UserTestModels.validUserResponseModel())
                .set(field(UserResponse::name), request.name())
                .set(field(UserResponse::username), request.username())
                .set(field(UserResponse::email), request.email())
                .set(field(UserResponse::phone), request.phone())
                .set(field(UserResponse::website), request.website())
                .create();
        when(userService.createUser(any(UserRequest.class))).thenReturn(created);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/users/" + created.id())))
                .andExpect(jsonPath("$.id").value(created.id()))
                .andExpect(jsonPath("$.name").value("สมชาย ใจดี"))
                .andExpect(jsonPath("$.website").value("hildegard.org"));
    }

    @Test
    void createUser_whenInvalid_returns400ProblemDetailWithFieldErrors() throws Exception {
        UserRequest invalidRequest = Instancio.of(UserTestModels.validUserRequestModel())
                .set(field(UserRequest::name), "")
                .set(field(UserRequest::username), " ")
                .set(field(UserRequest::email), "not-an-email")
                .ignore(field(UserRequest::phone))
                .ignore(field(UserRequest::website))
                .create();

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.name").value("Name must not be blank"))
                .andExpect(jsonPath("$.validationErrors.username").value("Username must not be blank"))
                .andExpect(jsonPath("$.validationErrors.email").value("Email must be a valid email address"));
    }

    @Test
    void createUser_whenInvalidFormats_returns400WithEnglishPatternMessages() throws Exception {
        UserRequest invalidFormats = Instancio.of(UserTestModels.validUserRequestModel())
                .set(field(UserRequest::name), "John123!")
                .set(field(UserRequest::username), "bad user")
                .set(field(UserRequest::phone), "abc-phone")
                .set(field(UserRequest::website), "not_a_valid_url")
                .create();

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidFormats)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.name").value(
                        "Name must contain only letters (Thai or English), spaces, dots (.), hyphens (-), or apostrophes (')"))
                .andExpect(jsonPath("$.validationErrors.username").value(
                        "Username must contain only alphanumeric characters, dots (.), underscores (_), or hyphens (-) without spaces"))
                .andExpect(jsonPath("$.validationErrors.phone").value(
                        "Phone number format is invalid (e.g., 1-770-736-8031 x56442, (254)954-1289, or 024-648-3804)"))
                .andExpect(jsonPath("$.validationErrors.website").value(
                        "Website must be a valid domain or URL (e.g., hildegard.org or https://example.com)"));
    }

    @Test
    void updateUser_whenValid_returns200() throws Exception {
        UserRequest request = Instancio.create(UserTestModels.validUserRequestModel());
        UserResponse updated = Instancio.of(UserTestModels.validUserResponseModel())
                .set(field(UserResponse::name), request.name())
                .set(field(UserResponse::username), request.username())
                .set(field(UserResponse::email), request.email())
                .set(field(UserResponse::phone), request.phone())
                .set(field(UserResponse::website), request.website())
                .create();
        when(userService.updateUser(eq(updated.id()), any(UserRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/users/{userId}", updated.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(updated.id()))
                .andExpect(jsonPath("$.name").value(updated.name()));
    }

    @Test
    void updateUser_whenNotFound_returns404ProblemDetail() throws Exception {
        long missingId = 99L;
        UserRequest request = Instancio.of(UserTestModels.validUserRequestModel())
                .ignore(field(UserRequest::phone))
                .ignore(field(UserRequest::website))
                .create();
        when(userService.updateUser(eq(missingId), any(UserRequest.class)))
                .thenThrow(new UserNotFoundException(missingId));

        mockMvc.perform(put("/users/{userId}", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteUser_whenFound_returns204() throws Exception {
        long userId = Instancio.gen().longs().range(1L, 100L).get();
        doNothing().when(userService).deleteUser(userId);

        mockMvc.perform(delete("/users/{userId}", userId))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUser_whenNotFound_returns404ProblemDetail() throws Exception {
        long missingId = 99L;
        doThrow(new UserNotFoundException(missingId)).when(userService).deleteUser(missingId);

        mockMvc.perform(delete("/users/{userId}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void createUser_whenCapacityExceeded_returns507ProblemDetail() throws Exception {
        UserRequest request = Instancio.create(UserTestModels.validUserRequestModel());
        when(userService.createUser(any(UserRequest.class)))
                .thenThrow(new UserStoreCapacityExceededException(10000));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInsufficientStorage())
                .andExpect(jsonPath("$.title").value("Insufficient Storage"))
                .andExpect(jsonPath("$.status").value(507))
                .andExpect(jsonPath("$.maxCapacity").value(10000));
    }
}
