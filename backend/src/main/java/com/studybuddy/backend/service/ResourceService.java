package com.studybuddy.backend.service;

import com.studybuddy.backend.dto.ResourceResponse;
import com.studybuddy.backend.entity.StudyResource;
import com.studybuddy.backend.entity.User;
import com.studybuddy.backend.exception.ApiException;
import com.studybuddy.backend.repository.StudyResourceRepository;
import com.studybuddy.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ResourceService {

    public record DownloadFile(String fileName, Path path) {}

    private static final Set<String> ALLOWED_TYPES =
            Set.of("pdf", "doc", "docx", "ppt", "pptx", "png", "jpg", "jpeg");

    @Value("${app.upload-dir}")
    private String uploadDir;

    @Autowired
    private StudyResourceRepository resourceRepository;

    @Autowired
    private UserRepository userRepository;

    private Path baseDir() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    private User getUser(String phoneNumber) {
        return userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private StudyResource getOwned(User user, Long id) {
        StudyResource r = resourceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource not found"));
        if (!r.getUser().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This resource does not belong to you");
        }
        return r;
    }

    private ResourceResponse toResponse(StudyResource r) {
        return new ResourceResponse(r.getId(), r.getFileName(), r.getFileType(),
                r.getFileSize(), r.getSubject(), r.getUploadedAt());
    }

    public ResourceResponse upload(String phoneNumber, MultipartFile file, String subject) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please choose a file to upload");
        }

        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File has no name");
        }
        // keep only the file name, never a path sent by the client
        original = original.replace("\\", "/");
        original = original.substring(original.lastIndexOf('/') + 1).trim();

        int dot = original.lastIndexOf('.');
        if (dot < 0 || dot == original.length() - 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File must have an extension");
        }
        if (original.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File name is too long");
        }
        String ext = original.substring(dot + 1).toLowerCase();
        if (!ALLOWED_TYPES.contains(ext)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Allowed types: PDF, DOC, DOCX, PPT, PPTX, PNG, JPG, JPEG");
        }

        String cleanSubject = (subject == null || subject.isBlank()) ? null : subject.trim();
        if (cleanSubject != null && cleanSubject.length() > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Subject is too long (max 50 characters)");
        }

        User user = getUser(phoneNumber);

        // saved under a random name, so the original name can never overwrite or hit another file
        String storedName = UUID.randomUUID() + "." + ext;
        Path userDir = baseDir().resolve(String.valueOf(user.getId()));
        Path target = userDir.resolve(storedName).normalize();
        if (!target.startsWith(baseDir())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try {
            Files.createDirectories(userDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target);
            }
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the file");
        }

        StudyResource r = new StudyResource();
        r.setUser(user);
        r.setFileName(original);
        r.setFileType(ext);
        r.setFilePath(user.getId() + "/" + storedName);
        r.setFileSize(file.getSize());
        r.setSubject(cleanSubject);

        try {
            return toResponse(resourceRepository.save(r));
        } catch (RuntimeException e) {
            // database save failed, so do not leave an orphan file on disk
            try { Files.deleteIfExists(target); } catch (IOException ignored) { }
            throw e;
        }
    }

    public List<ResourceResponse> list(String phoneNumber) {
        return resourceRepository.findByUserOrderByUploadedAtDesc(getUser(phoneNumber))
                .stream().map(this::toResponse).toList();
    }

    public List<ResourceResponse> search(String phoneNumber, String query) {
        if (query == null || query.isBlank()) {
            return list(phoneNumber);
        }
        return resourceRepository.search(getUser(phoneNumber), query.trim())
                .stream().map(this::toResponse).toList();
    }

    public DownloadFile download(String phoneNumber, Long id) {
        StudyResource r = getOwned(getUser(phoneNumber), id);
        Path path = baseDir().resolve(r.getFilePath()).normalize();
        if (!path.startsWith(baseDir()) || !Files.exists(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found on the server");
        }
        return new DownloadFile(r.getFileName(), path);
    }

    public void delete(String phoneNumber, Long id) {
        StudyResource r = getOwned(getUser(phoneNumber), id);
        resourceRepository.delete(r);
        try {
            Files.deleteIfExists(baseDir().resolve(r.getFilePath()).normalize());
        } catch (IOException ignored) {
            // the database row is already gone, a leftover file is harmless
        }
    }
}