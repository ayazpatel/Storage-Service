package com.ayaz.storageservice.controller;

import com.ayaz.storageservice.service.FileStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller for file storage operations
 * Handles file upload and delete operations using MinIO
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * Uploads a file to MinIO storage
     * Returns the object name/key and downloadable URL of the uploaded file
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("fileType") String fileType,
            @RequestHeader(value = "X-User-ID", required = false) String userId,
            @RequestHeader(value = "Authorization", required = false) String authToken
    ) {
        try {
            // Use a default user ID if not provided
            if (userId == null || userId.isEmpty()) {
                userId = "anonymous";
            }

            String objectName = fileStorageService.uploadFile(file, userId, fileType);
            
            // Generate downloadable URL
            String downloadUrl = fileStorageService.getPresignedUrl(objectName);

            Map<String, String> response = new HashMap<>();
            response.put("objectName", objectName);
            response.put("downloadUrl", downloadUrl);
            response.put("message", "File uploaded successfully");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to upload file: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * Deletes a file from MinIO storage
     * Returns success or error response
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, String>> deleteFile(
            @RequestBody Map<String, String> payload,
            @RequestHeader(value = "Authorization", required = false) String authToken,
            @RequestHeader(value = "X-User-ID", required = false) String userId
    ) {
        try {
            String objectName = payload.get("objectName");

            if (objectName == null || objectName.isEmpty()) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Object name is required");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Optional: Validate user owns the file (security enhancement)
            if (userId != null && !objectName.startsWith(userId + "/")) {
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Unauthorized: Cannot delete file belonging to another user");
                return ResponseEntity.status(403).body(errorResponse);
            }

            fileStorageService.deleteFile(objectName);

            Map<String, String> response = new HashMap<>();
            response.put("message", "File deleted successfully");
            response.put("deletedObject", objectName);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to delete file: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * Gets a downloadable URL for an existing file
     * Returns a presigned URL that expires in 7 days
     */
    @GetMapping("/url/{objectName}")
    public ResponseEntity<Map<String, String>> getFileUrl(
            @PathVariable String objectName,
            @RequestHeader(value = "Authorization", required = false) String authToken
    ) {
        try {
            String downloadUrl = fileStorageService.getPresignedUrl(objectName);
            
            Map<String, String> response = new HashMap<>();
            response.put("objectName", objectName);
            response.put("downloadUrl", downloadUrl);
            response.put("expiresIn", "7 days");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to generate download URL: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * Gets a downloadable URL with custom expiry time
     */
    @GetMapping("/url/{objectName}/{expiryHours}")
    public ResponseEntity<Map<String, String>> getFileUrlWithExpiry(
            @PathVariable String objectName,
            @PathVariable int expiryHours,
            @RequestHeader(value = "Authorization", required = false) String authToken
    ) {
        try {
            int expirySeconds = expiryHours * 60 * 60; // Convert hours to seconds
            String downloadUrl = fileStorageService.getPresignedUrl(objectName, expirySeconds);
            
            Map<String, String> response = new HashMap<>();
            response.put("objectName", objectName);
            response.put("downloadUrl", downloadUrl);
            response.put("expiresIn", expiryHours + " hours");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Failed to generate download URL: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}