package com.collab.engagement.api;

import com.collab.engagement.application.AttachmentService;
import com.collab.engagement.application.port.FileAttachmentPort;
import com.collab.shared.kernel.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {
    private final AttachmentService attachmentService;

    public record AttachmentResponse(String fileId, String fileName, String contentType, String publicUrl) {
        public static AttachmentResponse from(FileAttachmentPort.AttachmentMeta attachment) {
            return new AttachmentResponse(
                    attachment.fileId().toString(),
                    attachment.fileName(),
                    attachment.contentType(),
                    attachment.publicUrl());
        }
    }

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<AttachmentResponse> upload(
            @RequestParam("file") MultipartFile file, Principal principal) throws IOException {
        if (file.isEmpty() || file.getOriginalFilename() == null || file.getContentType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tệp tải lên không hợp lệ.");
        }
        Long userId = requireUserId(principal);
        try (var content = file.getInputStream()) {
            var meta = attachmentService.store(userId, file.getOriginalFilename(), file.getContentType(), content);
            return ApiResponse.ok(AttachmentResponse.from(meta));
        }
    }

    @PostMapping("/validate")
    public ApiResponse<List<AttachmentResponse>> validate(
            @RequestBody List<Long> fileIds, Principal principal) {
        return ApiResponse.ok(attachmentService.validateOwnedAttachments(requireUserId(principal), fileIds)
                .stream()
                .map(AttachmentResponse::from)
                .toList());
    }

    private Long requireUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            return Long.parseLong(principal.getName());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Danh tính người dùng không hợp lệ.");
        }
    }
}
