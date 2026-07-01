package com.eventphoto.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Path;

/**
 * Abstraction for file storage. Swap the implementation to support AWS S3 or Cloudinary.
 */
public interface FileStorageService {

    StoredFile store(MultipartFile file, String relativeDirectory);

    StoredFile storeThumbnail(InputStream imageStream, String relativeDirectory, String baseFileName);

    Path resolvePath(String storagePath);

    void delete(String storagePath);

    record StoredFile(String storagePath, String fileName, long fileSize) {}
}
