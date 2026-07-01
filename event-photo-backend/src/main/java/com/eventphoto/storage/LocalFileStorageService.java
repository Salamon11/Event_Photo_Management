package com.eventphoto.storage;

import com.eventphoto.exception.FileStorageException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp"
    );
    private static final int THUMBNAIL_WIDTH = 400;
    private static final int THUMBNAIL_HEIGHT = 400;

    private final Path rootLocation;

    public LocalFileStorageService(@Value("${app.photo.storage-path:./uploads}") String storagePath) {
        this.rootLocation = Paths.get(storagePath).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
            log.info("Photo storage initialized at {}", rootLocation);
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize photo storage directory", ex);
        }
    }

    @Override
    public StoredFile store(MultipartFile file, String relativeDirectory) {
        validateFile(file);

        String extension = extractExtension(file.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + extension;
        Path targetDirectory = rootLocation.resolve(relativeDirectory).normalize();
        Path targetFile = targetDirectory.resolve(storedFileName).normalize();

        if (!targetFile.startsWith(rootLocation)) {
            throw new FileStorageException("Invalid storage path");
        }

        try {
            Files.createDirectories(targetDirectory);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            String storagePath = relativeDirectory + "/" + storedFileName;
            return new StoredFile(storagePath, storedFileName, file.getSize());
        } catch (IOException ex) {
            throw new FileStorageException("Failed to store file: " + file.getOriginalFilename(), ex);
        }
    }

    @Override
    public StoredFile storeThumbnail(InputStream imageStream, String relativeDirectory, String baseFileName) {
        try {
            BufferedImage original = ImageIO.read(imageStream);
            if (original == null) {
                throw new FileStorageException("Unsupported image format for thumbnail generation");
            }

            BufferedImage thumbnail = resizeImage(original, THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT);
            String thumbFileName = "thumb_" + baseFileName;
            Path targetDirectory = rootLocation.resolve(relativeDirectory).normalize();
            Path targetFile = targetDirectory.resolve(thumbFileName).normalize();

            if (!targetFile.startsWith(rootLocation)) {
                throw new FileStorageException("Invalid thumbnail storage path");
            }

            Files.createDirectories(targetDirectory);
            String format = baseFileName.toLowerCase().endsWith(".png") ? "png" : "jpg";
            ImageIO.write(thumbnail, format, targetFile.toFile());

            return new StoredFile(relativeDirectory + "/" + thumbFileName, thumbFileName, Files.size(targetFile));
        } catch (IOException ex) {
            throw new FileStorageException("Failed to generate thumbnail", ex);
        }
    }

    @Override
    public Path resolvePath(String storagePath) {
        Path resolved = rootLocation.resolve(storagePath).normalize();
        if (!resolved.startsWith(rootLocation)) {
            throw new FileStorageException("Invalid file path");
        }
        if (!Files.exists(resolved)) {
            throw new FileStorageException("File not found: " + storagePath);
        }
        return resolved;
    }

    @Override
    public void delete(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            return;
        }
        try {
            Path path = resolvePath(storagePath);
            Files.deleteIfExists(path);
        } catch (FileStorageException ex) {
            log.warn("Could not delete file {}: {}", storagePath, ex.getMessage());
        } catch (IOException ex) {
            throw new FileStorageException("Failed to delete file: " + storagePath, ex);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("File is empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new FileStorageException("Unsupported file type. Allowed: JPEG, PNG, GIF, WEBP");
        }
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return ".jpg";
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.'));
    }

    private BufferedImage resizeImage(BufferedImage original, int maxWidth, int maxHeight) {
        int width = original.getWidth();
        int height = original.getHeight();
        double scale = Math.min((double) maxWidth / width, (double) maxHeight / height);
        if (scale >= 1.0) {
            return original;
        }

        int targetWidth = (int) (width * scale);
        int targetHeight = (int) (height * scale);

        Image scaled = original.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
        BufferedImage thumbnail = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = thumbnail.createGraphics();
        graphics.drawImage(scaled, 0, 0, null);
        graphics.dispose();
        return thumbnail;
    }
}
