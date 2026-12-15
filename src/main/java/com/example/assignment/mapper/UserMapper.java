package com.example.assignment.mapper;

import com.example.assignment.dto.UserRequest;
import com.example.assignment.dto.UserResponse;
import com.example.assignment.model.User;
import org.apache.commons.lang3.StringUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "name", qualifiedByName = "trim")
    @Mapping(target = "username", qualifiedByName = "trim")
    @Mapping(target = "email", qualifiedByName = "trim")
    @Mapping(target = "phone", qualifiedByName = "trimToNull")
    @Mapping(target = "website", qualifiedByName = "trimToNull")
    User toEntity(UserRequest request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "request.name", qualifiedByName = "trim")
    @Mapping(target = "username", source = "request.username", qualifiedByName = "trim")
    @Mapping(target = "email", source = "request.email", qualifiedByName = "trim")
    @Mapping(target = "phone", source = "request.phone", qualifiedByName = "trimToNull")
    @Mapping(target = "website", source = "request.website", qualifiedByName = "trimToNull")
    User toEntity(Long id, UserRequest request);

    UserResponse toResponse(User user);

    @Named("trim")
    default String trim(String value) {
        return StringUtils.trim(value);
    }

    @Named("trimToNull")
    default String trimToNull(String value) {
        return StringUtils.trimToNull(value);
    }
}
