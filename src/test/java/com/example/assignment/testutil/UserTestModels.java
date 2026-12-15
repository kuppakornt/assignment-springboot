package com.example.assignment.testutil;

import com.example.assignment.dto.UserRequest;
import com.example.assignment.dto.UserResponse;
import com.example.assignment.model.User;
import org.instancio.Instancio;
import org.instancio.Model;

import static org.instancio.Select.field;

public final class UserTestModels {

    private UserTestModels() {
    }

    public static Model<User> validUserModel() {
        return Instancio.of(User.class)
                .lenient()
                .generate(field(User::getId), gen -> gen.longs().range(1L, 10_000L))
                .generate(field(User::getName), gen -> gen.text().pattern("#C#c#c#c#c #C#c#c#c#c"))
                .generate(field(User::getUsername), gen -> gen.string().alphaNumeric().length(5, 15))
                .generate(field(User::getEmail), gen -> gen.net().email())
                .generate(field(User::getPhone), gen -> gen.text().pattern("#d#d#d-#d#d#d-#d#d#d#d"))
                .generate(field(User::getWebsite), gen -> gen.text().pattern("https://#c#c#c#c#c#c.example.com"))
                .toModel();
    }

    public static Model<User> newUserModel() {
        return Instancio.of(validUserModel())
                .lenient()
                .ignore(field(User::getId))
                .toModel();
    }

    public static Model<UserRequest> validUserRequestModel() {
        return Instancio.of(UserRequest.class)
                .lenient()
                .generate(field(UserRequest::name), gen -> gen.text().pattern("#C#c#c#c#c #C#c#c#c#c"))
                .generate(field(UserRequest::username), gen -> gen.string().alphaNumeric().length(5, 15))
                .generate(field(UserRequest::email), gen -> gen.net().email())
                .generate(field(UserRequest::phone), gen -> gen.text().pattern("#d#d#d-#d#d#d-#d#d#d#d"))
                .generate(field(UserRequest::website), gen -> gen.text().pattern("https://#c#c#c#c#c#c.example.com"))
                .toModel();
    }

    public static Model<UserResponse> validUserResponseModel() {
        return Instancio.of(UserResponse.class)
                .lenient()
                .generate(field(UserResponse::id), gen -> gen.longs().range(1L, 10_000L))
                .generate(field(UserResponse::name), gen -> gen.text().pattern("#C#c#c#c#c #C#c#c#c#c"))
                .generate(field(UserResponse::username), gen -> gen.string().alphaNumeric().length(5, 15))
                .generate(field(UserResponse::email), gen -> gen.net().email())
                .generate(field(UserResponse::phone), gen -> gen.text().pattern("#d#d#d-#d#d#d-#d#d#d#d"))
                .generate(field(UserResponse::website), gen -> gen.text().pattern("https://#c#c#c#c#c#c.example.com"))
                .toModel();
    }
}
