package com.github.powfyy.investo.profile.internal.mapper;

import com.github.powfyy.investo.common.api.JsonNullableUtils;
import com.github.powfyy.investo.profile.api.rest.UserController;
import com.github.powfyy.investo.profile.api.rest.dto.UserPatchDto;
import com.github.powfyy.investo.profile.internal.entity.UserEntity;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", uses = JsonNullableUtils.class)
public interface UserMapper {

    public UserController.Profile toProfile(UserEntity user);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "firstName")
    @Mapping(target = "lastName")
    @Mapping(target = "defaultCurrency")
    @Mapping(target = "timezone")
    public void patch(UserPatchDto patch, @MappingTarget UserEntity user);
}
