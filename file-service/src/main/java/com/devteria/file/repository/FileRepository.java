package com.devteria.file.repository;

import com.devteria.file.dto.FileInfo;
import com.devteria.file.entity.FileMgmt;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Repository;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

@Repository
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FileRepository {
    @Value("${app.file.storage-dir}")
    String folderName;

    @Value("${app.file.download-prefix}")
    String prefix;
    public FileInfo store (MultipartFile file) throws IOException {
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());

        String fileName = (Objects.isNull(extension)) ?
                UUID.randomUUID().toString() :
                UUID.randomUUID().toString() + "." + extension;

        Path folder = Paths.get(folderName);

        Path filePath = folder.resolve(fileName).normalize().toAbsolutePath();

        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        return FileInfo.builder()
                .name(fileName)
                .contentType(file.getContentType())
                .size(file.getSize())
                .path(filePath.toString())
                .md5Checksum(DigestUtils.md5DigestAsHex(file.getInputStream()))
                .url(prefix + fileName)
                .build();
    }

    public Resource readFile (FileMgmt fileMgmt) throws IOException {
        var pathFile = Path.of(fileMgmt.getPath());

        var bytes = Files.readAllBytes(pathFile);

        return  new ByteArrayResource(bytes);
    }
}
