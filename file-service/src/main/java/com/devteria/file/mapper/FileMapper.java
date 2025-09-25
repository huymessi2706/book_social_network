package com.devteria.file.mapper;

import com.devteria.file.dto.FileInfo;
import com.devteria.file.entity.FileMgmt;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FileMapper {
    @Mapping(target = "id", source = "name")
    FileMgmt fileInfoToFileMgmt(FileInfo fileInfo);
}
