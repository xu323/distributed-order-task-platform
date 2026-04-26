package com.xu.taskplatform.mapper;

import com.xu.taskplatform.dto.ReconciliationDto;
import com.xu.taskplatform.entity.ReconciliationJob;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ReconciliationMapper {
    ReconciliationDto toDto(ReconciliationJob entity);
}
