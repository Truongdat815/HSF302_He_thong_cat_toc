package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.service.CloudinaryImageService;

import com.cloudinary.Cloudinary;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@Service
public class CloudinaryImageServiceImpl implements CloudinaryImageService {

    private final Cloudinary cloudinary;

    public CloudinaryImageServiceImpl(@Lazy Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    @Override
    public String uploadImage(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Select an image to upload.");
        }

        try (InputStream input = file.getInputStream()) {
            Map<?, ?> result = cloudinary.uploader().upload(input, Map.of(
                    "resource_type", "image",
                    "allowed_formats", List.of("jpg", "jpeg", "png", "webp")
            ));
            if (result.get("secure_url") instanceof String secureUrl && !secureUrl.isBlank()) {
                return secureUrl;
            }
            throw new IOException("Cloudinary did not return a URL for the uploaded image.");
        }
    }
}
