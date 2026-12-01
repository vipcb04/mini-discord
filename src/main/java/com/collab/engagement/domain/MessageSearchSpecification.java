package com.collab.engagement.domain;

public record MessageSearchSpecification(
        String query,
        Long senderId,
        Long channelId,
        Boolean hasAttachments
) {
    public MessageSearchSpecification {
        query = query == null ? "" : query.trim();
        if (query.length() > 200) {
            throw new IllegalArgumentException("Từ khóa tìm kiếm tối đa 200 ký tự.");
        }
        if (senderId != null && senderId <= 0) {
            throw new IllegalArgumentException("Người gửi không hợp lệ.");
        }
        if (channelId == null || channelId <= 0) {
            throw new IllegalArgumentException("Kênh tìm kiếm không hợp lệ.");
        }
    }

    public boolean matches(SearchCandidate candidate) {
        return (senderId == null || senderId.equals(candidate.senderId()))
                && channelId.equals(candidate.channelId())
                && (hasAttachments == null || hasAttachments == candidate.hasAttachments())
                && (query.isBlank() || candidate.content().toLowerCase().contains(query.toLowerCase()));
    }

    public record SearchCandidate(Long channelId, Long senderId, String content, boolean hasAttachments) {}
}
