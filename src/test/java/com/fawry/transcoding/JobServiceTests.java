package com.fawry.transcoding;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fawry.transcoding.events.ProcessEvent;
import com.fawry.transcoding.models.TranscodingJob;
import com.fawry.transcoding.repositories.TranscodingJobRepository;
import com.fawry.transcoding.services.JobService;
import com.fawry.transcoding.shared.exceptions.BadRequestException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith (MockitoExtension.class)
public class JobServiceTests {
    @Mock private TranscodingJobRepository repository;
    @InjectMocks private JobService jobService;

    @Test
    void handleWhenSingleEventThenSaveJob() {
        ProcessEvent mockEvent = new ProcessEvent();
        mockEvent.eventId = UUID.randomUUID();
        mockEvent.mediaId = UUID.randomUUID();
        mockEvent.location = "s3://bucket/video.mp4";
        jobService.handle(mockEvent);

        var captor = org.mockito.ArgumentCaptor.forClass(TranscodingJob.class);
        verify(repository).save(captor.capture());

        TranscodingJob saved = captor.getValue();
        assertEquals(mockEvent.eventId, saved.getEventId());
        assertEquals(mockEvent.mediaId, saved.getMediaId());
        assertEquals(mockEvent.location, saved.getLocation());
        assertEquals(TranscodingJob.Status.PENDING, saved.getStatus());
    }

    @Test
    void handleWhenEventDuplicatedThenThrowException() {
        ProcessEvent mockEvent = new ProcessEvent();
        mockEvent.eventId = UUID.randomUUID();
        mockEvent.mediaId = UUID.randomUUID();
        mockEvent.location = "s3://bucket/video.mp4";

        when(repository.existsByEventId(mockEvent.eventId)).thenReturn(true);

        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> jobService.handle(mockEvent)
        );

        assertEquals("Job " + mockEvent.eventId + " already exists", exception.getMessage());
        verify(repository, never()).save(any());
    }
}
