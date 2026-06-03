package com.example.smartmall.common.minio;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {
    public String endpoint;
    public String accessKey;
    public String secretKey;
    public String bucketName;
}
