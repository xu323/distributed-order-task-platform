package com.xu.taskplatform.mapper;

import com.xu.taskplatform.dto.DeadLetterDto;
import com.xu.taskplatform.entity.DeadLetterMessage;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DeadLetterMapper {
    DeadLetterDto toDto(DeadLetterMessage entity);
}
