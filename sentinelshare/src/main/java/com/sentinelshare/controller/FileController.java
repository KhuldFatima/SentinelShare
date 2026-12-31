package com.sentinelshare.controller;

import com.sentinelshare.auth.AuthService;
import com.sentinelshare.links.FileRecord;
import com.sentinelshare.links.LinkService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final LinkService linkService;

    private final AuthService authService;

    public FileController(LinkService linkService, AuthService authService) {
        this.linkService = linkService;
        this.authService = authService;
    }

    @PostMapping("/upload")
    public Map<String, Object> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "expiryHours", defaultValue = "2") int expiryHours,
            @RequestParam(value = "maxDownloads", defaultValue = "1") int maxDownloads,
            HttpSession session) throws Exception {

        Long ownerId = authService.requireUserId(session);
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is empty");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(413), "File is larger than 10 MB");
        }
        if (expiryHours < 1 || expiryHours > 168 || maxDownloads < 1 || maxDownloads > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid expiry or download limit");
        }
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            name = "download.bin";
        }

        FileRecord record = linkService.create(name, file.getBytes(), password, expiryHours, maxDownloads, ownerId);

        return Map.of(
                "token", record.getClaimToken(),
                "claimUrl", "/?token=" + record.getClaimToken(),
                "expiresAt", record.getExpiresAt().toString(),
                "maxDownloads", record.getMaxDownloads());
    }

    // Use POST when sending a password, so it never appears in the URL
    @RequestMapping(value = "/download/{token}", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<byte[]> download(
            @PathVariable("token") String token,
            @RequestParam(value = "password", required = false) String password) throws Exception {

        LinkService.Download result = linkService.download(token, password);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(result.fileName(), StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(result.data());
    }

    @GetMapping("/mine")
    public List<LinkService.Summary> mine(HttpSession session) {
        return linkService.listFor(authService.requireUserId(session));
    }

    @DeleteMapping("/{token}/destroy")
    public Map<String, String> destroy(@PathVariable("token") String token,
                                       HttpSession session) {
        boolean removed = linkService.destroy(token, authService.requireUserId(session));
        return Map.of("status", "DESTROYED", "fileRemoval", removed ? "COMPLETE" : "PENDING");
    }
}