package com.fawry.transcoding.models;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity 
@Table (
    name = "transcoding_jobs",
    uniqueConstraints = @UniqueConstraint(columnNames = {"event_id"})
)
public class TranscodingJob {

    public enum Status { PENDING, PROCESSING, COMPLETED, FAILED }

    @Id 
    @GeneratedValue (strategy = GenerationType.UUID)
    private UUID id;

    @Column (name = "event_id", nullable = false)
    private UUID eventId;

    @Column (name = "media_id", nullable = false)
    private UUID mediaId;

    @Column (nullable = false)
    private String location;

    @Enumerated (EnumType.STRING)
    @Column (nullable = false)
    private Status status = Status.PENDING;

    @Column (name = "created_at", nullable = false)
    private Instant createdAt;

    @Column (name = "updated_at", nullable = false)
    private Instant updatedAt;
    
    protected TranscodingJob() {}

    public TranscodingJob(UUID eventId, UUID mediaId, String location) {
        this.eventId = eventId;
        this.mediaId = mediaId;
        this.location = location;
    }

    @PrePersist 
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate 
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void markProcessing() { transition(Status.PENDING, Status.PROCESSING); }
    public void markCompleted() { transition(Status.PROCESSING, Status.COMPLETED); }
    public void markFailed() { transition(Status.PROCESSING, Status.FAILED); }

    private void transition(Status from, Status to) {
        if (this.status != from) {
            throw new IllegalStateException("Can't transition from " + this.status + " to " + to);
        }
        this.status = to;
    }

    public UUID getEventId() { return eventId; }
    public UUID getMediaId() { return mediaId; }
    public String getLocation() { return location; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
