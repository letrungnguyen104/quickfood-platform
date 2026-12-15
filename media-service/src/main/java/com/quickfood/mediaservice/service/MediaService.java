package com.quickfood.mediaservice.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.quickfood.mediaservice.exception.BusinessException;
import com.quickfood.mediaservice.exception.ErrorCode;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MediaService {

    private final Cloudinary cloudinary;

    public String uploadImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_IS_EMPTY);
        }

        Map<?, ?> uploadResult;
        try {
            uploadResult = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
                            "public_id", UUID.randomUUID().toString(),
                            "resource_type", "image"
                    ));
        } catch (IOException | RuntimeException ex) {
            throw new BusinessException(ErrorCode.MEDIA_UPLOAD_FAILED, ex);
        }
        if (uploadResult == null || !(uploadResult.get("secure_url") instanceof String url) || url.isBlank()) {
            throw new BusinessException(ErrorCode.MEDIA_UPLOAD_FAILED);
        }
        return url;
    }
}
