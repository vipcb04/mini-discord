package com.collab.engagement.api;

import com.collab.engagement.application.AttachmentService;
import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.shared.kernel.ApiResponse;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;

@RestController
@RequestMapping("/api/engagement/attachments")
public class AttachmentController {
    private final AttachmentService attachments;
    private final PermissionQueryPort permissions;

    @Autowired(required = false)
    private DmRepositoryPort dmRepository;

    public AttachmentController(AttachmentService attachments, PermissionQueryPort permissions) {
        this.attachments = attachments;
        this.permissions = permissions;
    }

    @PostMapping("/avatar")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AttachmentService.UploadedAttachment> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            Principal principal
    ) {
        Long userId = userId(principal);
        return ApiResponse.ok(attachments.uploadAvatar(userId, file));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AttachmentService.UploadedAttachment> upload(
            @RequestParam @NotNull Long channelId,
            @RequestParam("file") MultipartFile file,
            Principal principal
    ) {
        Long userId = userId(principal);
        boolean isDmParticipant = dmRepository != null
                && dmRepository.findById(channelId).map(dm -> dm.hasParticipant(userId)).orElse(false);
        if (!isDmParticipant && !permissions.hasPermission(userId, channelId, PermissionBit.SEND_MESSAGE)) {
            throw new AccessDeniedException("Bạn không có quyền gửi tệp trong kênh này.");
        }
        return ApiResponse.ok(attachments.upload(userId, channelId, file));
    }

    @PostMapping("/{attachmentId}/link/{messageId}")
    public ApiResponse<Void> link(
            @PathVariable Long attachmentId,
            @PathVariable Long messageId,
            Principal principal
    ) {
        attachments.linkToMessage(attachmentId, messageId, userId(principal));
        return ApiResponse.ok("Đã gắn ảnh vào tin nhắn.", null);
    }

    private Long userId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập.");
        }
        return Long.valueOf(principal.getName());
    }
}
