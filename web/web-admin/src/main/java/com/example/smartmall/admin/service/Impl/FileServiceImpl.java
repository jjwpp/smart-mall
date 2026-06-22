package com.example.smartmall.admin.service.impl;

import com.example.smartmall.admin.service.FileService;
import com.example.smartmall.common.minio.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.errors.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinioProperties minioProperties;

    @Override
    public String upload(MultipartFile file) throws ServerException, InsufficientDataException, ErrorResponseException,
            IOException, NoSuchAlgorithmException, InvalidKeyException, InvalidResponseException, XmlParserException,
            InternalException {

        // 确保 bucket 存在且设置为公共读
        boolean bucketExists = minioClient.bucketExists(BucketExistsArgs.builder()
                .bucket(minioProperties.getBucketName())
                .build());
        if (!bucketExists) {
            minioClient.makeBucket(MakeBucketArgs.builder()
                    .bucket(minioProperties.getBucketName())
                    .build());
        }
        minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                .bucket(minioProperties.getBucketName())
                .config(createBucketPolicyConfig(minioProperties.getBucketName()))
                .build());

        String filename = new SimpleDateFormat("yyyyMMdd").format(new Date()) + "/"
                + UUID.randomUUID() + "-" + file.getOriginalFilename();

        PutObjectArgs.Builder putObjectArgsBuilder = PutObjectArgs.builder()
                .bucket(minioProperties.getBucketName())
                .object(filename)
                .contentType(file.getContentType())
                .stream(file.getInputStream(), file.getSize(), -1);
        if (file.getContentType() != null) {
            putObjectArgsBuilder.contentType(file.getContentType());
        }
        minioClient.putObject(putObjectArgsBuilder.build());

        // 返回 Nginx 代理路径（浏览器可直接访问，不依赖容器内部地址）
        return "/" + minioProperties.getBucketName() + "/" + filename;
    }

    // 创建 bucket 的策略配置
    private String createBucketPolicyConfig(String bucketName) {
        return """
            {
                "Version": "2012-10-17",
                "Statement": [
                    {
                        "Effect": "Allow",
                        "Principal": { "AWS": "*" },
                        "Action": "s3:GetObject",
                        "Resource": "arn:aws:s3:::%s/*"
                    }
                ]
            }
            """.formatted(bucketName);
    }
}
