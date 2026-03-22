package com.peraxis.product.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    @Value("${cloudinary.folder.products}") private String productsFolder;
    @Value("${cloudinary.folder.reviews}")  private String reviewsFolder;

    /**
     * Upload a product image to Cloudinary.
     * Stored at: peraxis/products/{productId}/image_{filename}
     */
    public UploadResult uploadProductImage(MultipartFile file, String productId) throws IOException {
        String folder    = productsFolder + "/" + productId;
        String publicId  = folder + "/img_" + System.currentTimeMillis();

        Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(),
            ObjectUtils.asMap(
                "public_id",       publicId,
                "resource_type",   "image",
                "folder",          folder,
                "transformation",  "q_auto,f_auto",
                "overwrite",       false
            ));

        return UploadResult.builder()
            .url((String) result.get("secure_url"))
            .publicId((String) result.get("public_id"))
            .width((Integer) result.get("width"))
            .height((Integer) result.get("height"))
            .format((String) result.get("format"))
            .bytes(((Number) result.get("bytes")).longValue())
            .build();
    }

    /**
     * Upload a product video to Cloudinary.
     */
    public UploadResult uploadProductVideo(MultipartFile file, String productId) throws IOException {
        String folder   = productsFolder + "/" + productId + "/videos";
        String publicId = folder + "/vid_" + System.currentTimeMillis();

        Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(),
            ObjectUtils.asMap(
                "public_id",     publicId,
                "resource_type", "video",
                "folder",        folder
            ));

        return UploadResult.builder()
            .url((String) result.get("secure_url"))
            .publicId((String) result.get("public_id"))
            .build();
    }

    /**
     * Soft-delete a Cloudinary asset by public ID.
     */
    public void deleteAsset(String publicId) {
        try {
            cloudinary.uploader().destroy(publicId,
                ObjectUtils.asMap("resource_type", "image"));
        } catch (Exception e) {
            log.error("Failed to delete Cloudinary asset {}: {}", publicId, e.getMessage());
        }
    }

    /**
     * Generate a dynamic transformation URL (resize + format convert).
     * e.g. generateTransformedUrl(publicId, 400, 400, "webp") → optimised thumbnail
     */
    public String generateTransformedUrl(String publicId, int width, int height, String format) {
        return cloudinary.url()
            .transformation(new com.cloudinary.Transformation<>()
                .width(width).height(height).crop("fill").gravity("auto")
                .fetchFormat(format).quality("auto"))
            .generate(publicId);
    }

    // ── Inner result record ───────────────────────────────
    @lombok.Data @lombok.Builder @lombok.NoArgsConstructor @lombok.AllArgsConstructor
    public static class UploadResult {
        private String url;
        private String publicId;
        private Integer width;
        private Integer height;
        private String format;
        private Long bytes;
    }
}
