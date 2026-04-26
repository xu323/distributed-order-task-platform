package com.xu.taskplatform.mapper;

import com.xu.taskplatform.dto.TaskDto;
import com.xu.taskplatform.entity.TaskJob;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TaskMapper {
    TaskDto toDto(TaskJob entity);
}
