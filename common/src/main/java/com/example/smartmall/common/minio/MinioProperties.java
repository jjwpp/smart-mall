package com.example.smartmall.common.minio;

import lombok.Data;

@Data
public class MinioProperties {
    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucketName;
}
