package com.example.chat.controller;

import com.example.chat.dto.UploadResponse;
import com.example.chat.exception.ChatException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class FileController {

    private static final long MAX_BYTES = 20L * 1024 * 1024;

    private static final Map<String, String> AUDIO_EXTENSIONS = Map.of(
        "audio/mp4", ".m4a",
        "audio/aac", ".aac",
        "audio/amr", ".amr",
        "audio/3gpp", ".3gp",
        "audio/webm", ".webm",
        "audio/ogg", ".ogg",
        "audio/wav", ".wav",
        "audio/x-wav", ".wav"
    );

    @Value("${app.upload-dir}")
    private String uploadDir;

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(Path.of(uploadDir));
    }

    @PostMapping("/files")
    public UploadResponse upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ChatException(400, "EMPTY_FILE", "Multipart field \"file\" is required.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ChatException(413, "FILE_TOO_LARGE", "File must be at most 20 MB.");
        }
        String mime = file.getContentType() == null ? "" : file.getContentType();
        if (!mime.startsWith("audio/")) {
            throw new ChatException(415, "NOT_AUDIO", "Only audio files are allowed.");
        }
        String extension = AUDIO_EXTENSIONS.getOrDefault(mime, ".bin");
        String filename = UUID.randomUUID() + extension;
        file.transferTo(Path.of(uploadDir, filename));
        return new UploadResponse("/files/" + filename, file.getSize(), mime);
    }
}
