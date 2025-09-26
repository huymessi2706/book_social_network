package com.devteria.file.service;

import com.devteria.file.dto.FileData;
import com.devteria.file.dto.response.FileResponse;
import com.devteria.file.exception.AppException;
import com.devteria.file.exception.ErrorCode;
import com.devteria.file.mapper.FileMapper;
import com.devteria.file.repository.FileMgmtRepository;
import com.devteria.file.repository.FileRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FileService {
    FileRepository fileRepository;
    FileMgmtRepository fileMgmtRepository;
    FileMapper  fileMapper;

    public FileResponse uploadFile (MultipartFile file) throws IOException {
        var fileInfo = fileRepository.store(file);

        var fileMgmt = fileMapper.fileInfoToFileMgmt(fileInfo);

        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        fileMgmt.setOwnerId(userId);

        fileMgmt = fileMgmtRepository.save(fileMgmt);

        return FileResponse.builder()
                .originalFilename(fileMgmt.getId())
                .url(fileInfo.getUrl())
                .build();
    }

    public FileData downloadFile (String fileId) throws IOException {
        var fileMgmt = fileMgmtRepository.findById(fileId).orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));

        return new FileData(fileMgmt.getContentType(), fileRepository.readFile(fileMgmt));
    }
}
