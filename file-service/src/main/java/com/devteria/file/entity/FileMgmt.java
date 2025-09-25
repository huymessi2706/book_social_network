package com.devteria.file.entity;

import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Document("file_mgmt")
public class FileMgmt {
    @Id
    String id;

    String contentType;
    String ownerId;
    long size;
    String md5Checksum;
    String path;
}
