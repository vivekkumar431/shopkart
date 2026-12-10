package com.shopkart.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.Map;
import java.util.Set;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;
    private final CatalogRepository repo;

    public CloudinaryService(
        Cloudinary cloudinary,
        CatalogRepository repo
    ) {
        this.cloudinary = cloudinary;
        this.repo = repo;
    }

    public Map<String, Object> upload(
        long productId,
        MultipartFile file
    ) {

        repo.one(
            "SELECT id FROM products WHERE id = ?",
            productId
        );

        if (file.isEmpty()
            || file.getSize() > 5 * 1024 * 1024) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Image must be between 1 byte and 5 MB"
            );
        }

        try {

            validateImage(file);

            Map<?, ?> result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                    "folder", "shopkart/products/" + productId,
                    "resource_type", "image",
                    "allowed_formats",
                        new String[]{"jpg", "jpeg", "png"},
                    "overwrite", false
                )
            );

            String publicId =
                result.get("public_id").toString();

            String imageUrl =
                result.get("secure_url").toString();

            try {

                long id = repo.insert("""
                    INSERT INTO product_images
                    (product_id, public_id, image_url)
                    VALUES (?, ?, ?)
                """, productId, publicId, imageUrl);

                return Map.of(
                    "id", id,
                    "image_url", imageUrl
                );

            } catch (RuntimeException exception) {

                try {
                    cloudinary.uploader().destroy(
                        publicId,
                        ObjectUtils.emptyMap()
                    );
                } catch (IOException cleanupFailure) {
                    exception.addSuppressed(cleanupFailure);
                }

                throw exception;
            }

        } catch (IOException exception) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Image upload failed"
            );
        }
    }

    private void validateImage(MultipartFile file)
        throws IOException {

        try (
            var input = file.getInputStream();
            var stream = ImageIO.createImageInputStream(input)
        ) {

            if (stream == null) {
                throw invalidImage();
            }

            var readers = ImageIO.getImageReaders(stream);

            if (!readers.hasNext()) {
                throw invalidImage();
            }

            var reader = readers.next();

            try {

                reader.setInput(stream, true, true);

                String format =
                    reader.getFormatName().toLowerCase();

                if (!Set.of("jpeg", "jpg", "png")
                    .contains(format)) {

                    throw invalidImage();
                }

                long pixels =
                    (long) reader.getWidth(0)
                    * reader.getHeight(0);

                if (pixels > 20000000) {
                    throw invalidImage();
                }

            } finally {
                reader.dispose();
            }
        }
    }

    public void delete(long productId, long imageId) {

        var image = repo.one("""
            SELECT public_id FROM product_images
            WHERE id = ? AND product_id = ?
        """, imageId, productId);

        try {

            var result = cloudinary.uploader().destroy(
                image.get("public_id").toString(),
                ObjectUtils.asMap("invalidate", true)
            );

            String status = String.valueOf(
                result.get("result")
            );

            if (!"ok".equals(status)
                && !"not found".equals(status)) {

                throw new IOException("Cloud deletion failed");
            }

            repo.update("""
                DELETE FROM product_images
                WHERE id = ? AND product_id = ?
            """, imageId, productId);

        } catch (IOException exception) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Image deletion failed"
            );
        }
    }

    private ResponseStatusException invalidImage() {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Upload a valid JPEG or PNG image under 20 megapixels"
        );
    }
}