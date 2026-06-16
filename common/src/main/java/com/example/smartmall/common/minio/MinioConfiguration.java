package com.example.smartmall.common.minio;

import io.minio.MinioClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class MinioConfiguration {

    @Bean
    public MinioClient minioClient(Environment env) {
        return MinioClient.builder()
                .endpoint(env.getProperty("minio.endpoint"))
                .credentials(env.getProperty("minio.access-key"), env.getProperty("minio.secret-key"))
                .build();
    }

    @Bean
    public MinioProperties minioProperties(Environment env) {
        MinioProperties props = new MinioProperties();
        props.setEndpoint(env.getProperty("minio.endpoint"));
        props.setAccessKey(env.getProperty("minio.access-key"));
        props.setSecretKey(env.getProperty("minio.secret-key"));
        props.setBucketName(env.getProperty("minio.bucket-name"));
        return props;
    }
}
