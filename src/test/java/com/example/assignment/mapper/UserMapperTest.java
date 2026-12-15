package com.example.assignment.mapper;

import com.example.assignment.dto.UserRequest;
import com.example.assignment.dto.UserResponse;
import com.example.assignment.model.User;
import com.example.assignment.testutil.UserTestModels;
import org.instancio.Instancio;
import org.instancio.junit.InstancioExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

@ExtendWith(InstancioExtension.class)
class UserMapperTest {

    private final UserMapper userMapper = Mappers.getMapper(UserMapper.class);

    @Test
    void toEntity_trimsRequiredFieldsAndNormalizesBlankOptionalFieldsToNull() {
        UserRequest request = Instancio.of(UserTestModels.validUserRequestModel())
                .set(field(UserRequest::name), "  Alice Smith  ")
                .set(field(UserRequest::username), "  alice_s  ")
                .set(field(UserRequest::email), "  alice@example.com  ")
                .set(field(UserRequest::phone), "   ")
                .set(field(UserRequest::website), "")
                .create();

        User entity = userMapper.toEntity(request);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getName()).isEqualTo("Alice Smith");
        assertThat(entity.getUsername()).isEqualTo("alice_s");
        assertThat(entity.getEmail()).isEqualTo("alice@example.com");
        assertThat(entity.getPhone()).isNull();
        assertThat(entity.getWebsite()).isNull();
    }

    @Test
    void toEntityWithId_mapsExplicitIdAndTrimmedFields() {
        long userId = Instancio.gen().longs().range(1L, 1000L).get();
        UserRequest request = Instancio.of(UserTestModels.validUserRequestModel())
                .set(field(UserRequest::phone), "  081-234-5678  ")
                .set(field(UserRequest::website), "  hildegard.org  ")
                .create();

        User entity = userMapper.toEntity(userId, request);

        assertThat(entity.getId()).isEqualTo(userId);
        assertThat(entity.getName()).isEqualTo(request.name());
        assertThat(entity.getPhone()).isEqualTo("081-234-5678");
        assertThat(entity.getWebsite()).isEqualTo("hildegard.org");
    }

    @Test
    void toResponse_mapsAllFieldsToImmutableRecord() {
        User user = Instancio.create(UserTestModels.validUserModel());

        UserResponse response = userMapper.toResponse(user);

        assertThat(response.id()).isEqualTo(user.getId());
        assertThat(response.name()).isEqualTo(user.getName());
        assertThat(response.username()).isEqualTo(user.getUsername());
        assertThat(response.email()).isEqualTo(user.getEmail());
        assertThat(response.phone()).isEqualTo(user.getPhone());
        assertThat(response.website()).isEqualTo(user.getWebsite());
    }
}
