package com.xu.taskplatform.mapper;

import com.xu.taskplatform.dto.NotificationDto;
import com.xu.taskplatform.entity.Notification;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {
    NotificationDto toDto(Notification entity);
}
