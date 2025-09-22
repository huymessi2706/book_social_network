package com.devteria.file.service;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.Objects;
import java.util.UUID;

@Service
public class FileService {
    public Object uploadFile (MultipartFile file) throws IOException {
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());

        String fileName = (Objects.isNull(extension)) ?
                UUID.randomUUID().toString() :
                UUID.randomUUID().toString() + "." + extension;

        Path folder = Paths.get("D:/Back-end_jva/upload");

        Path filePath = folder.resolve(fileName).normalize().toAbsolutePath();

        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        return null;
    }
}
