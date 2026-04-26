package com.xu.taskplatform.mapper;

import com.xu.taskplatform.dto.EventDto;
import com.xu.taskplatform.entity.EventInbox;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EventMapper {
    EventDto toDto(EventInbox entity);
}
