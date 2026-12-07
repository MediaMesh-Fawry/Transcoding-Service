package com.fawry.transcoding.dtos;

public class UploadFileRequest {
    public String savePath;
    public Long size;

    public UploadFileRequest(String savePath, Long size) {
        this.savePath = savePath;
        this.size = size;
    }
}
