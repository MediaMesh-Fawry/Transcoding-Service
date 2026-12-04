package com.fawry.transcoding.dtos;

import java.time.Instant;

public class ObjectAccessResponse {
    public String presignedUrl;
    public String checksum;
    public Instant expiresAt;
}
