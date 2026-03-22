package com.peraxis.user.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryService {

    private final Cloudinary cloudinary;

    @Value("${cloudinary.folder:peraxis/avatars}")
    private String folder;

    /**
     * Upload avatar image to Cloudinary.
     * Applies automatic face-crop transformation and returns the secure URL.
     */
    @SuppressWarnings("unchecked")
    public String uploadAvatar(String userId, MultipartFile file) throws IOException {
        log.info("Uploading avatar for userId={}, size={}B", userId, file.getSize());

        Map<String, Object> params = ObjectUtils.asMap(
            "folder",           folder,
            "public_id",        "avatar_" + userId,
            "overwrite",        true,
            "resource_type",    "image",
            "transformation",   "c_thumb,g_face,w_300,h_300,r_max,q_auto,f_auto"
        );

        Map<String, Object> result = cloudinary.uploader().upload(file.getBytes(), params);
        String url = (String) result.get("secure_url");
        log.info("Cloudinary upload complete for userId={}: {}", userId, url);
        return url;
    }

    /**
     * Delete avatar from Cloudinary when user is deleted.
     */
    public void deleteAvatar(String userId) {
        try {
            cloudinary.uploader().destroy("avatar_" + userId, ObjectUtils.emptyMap());
        } catch (IOException e) {
            log.warn("Failed to delete Cloudinary avatar for userId={}: {}", userId, e.getMessage());
        }
    }
}
