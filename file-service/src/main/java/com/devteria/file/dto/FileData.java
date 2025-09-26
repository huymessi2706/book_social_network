package com.devteria.file.dto;

import org.springframework.core.io.Resource;

public record FileData(String contentType, Resource file) {
}
