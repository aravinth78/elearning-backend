package com.elearning.service;

import com.elearning.model.Module;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.youtube.YouTube;
import com.google.api.services.youtube.model.PlaylistItem;
import com.google.api.services.youtube.model.PlaylistItemListResponse;
import com.google.api.services.youtube.model.Video;
import com.google.api.services.youtube.model.VideoListResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class YoutubeService {
    
    @Value("${google.api.key:}")
    private String apiKey;
    
    public List<Module> getPlaylistModules(String playlistId) {
        List<Module> modules = new ArrayList<>();
        
        try {
            YouTube youtube = new YouTube.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    null
            ).setApplicationName("elearning-platform").build();
            
            YouTube.PlaylistItems.List request = youtube.playlistItems()
                    .list(java.util.Arrays.asList("snippet", "contentDetails"));
            
            PlaylistItemListResponse response = request
                    .setPlaylistId(playlistId)
                    .setMaxResults(50L)
                    .setKey(apiKey)
                    .execute();
            
            int index = 1;
            for (PlaylistItem item : response.getItems()) {
                Module module = new Module();
                module.setId(UUID.randomUUID().toString());
                module.setTitle(item.getSnippet().getTitle());
                
                // Truncate description to 150 characters
                String description = item.getSnippet().getDescription();
                if (description != null && description.length() > 150) {
                    description = description.substring(0, 150) + "...";
                }
                module.setDescription(description);
                
                module.setOrderIndex(index++);
                module.setType(Module.ModuleType.VIDEO);
                String videoId = item.getContentDetails().getVideoId();
                module.setYoutubeVideoId(videoId);
                module.setVideoUrl("https://www.youtube.com/watch?v=" + videoId);
                
                // Fetch and set video duration
                int durationMinutes = getVideoDuration(youtube, videoId);
                module.setDurationMinutes(durationMinutes);
                
                modules.add(module);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return modules;
    }
    
    public int getVideoDuration(String videoId) {
        try {
            YouTube youtube = new YouTube.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    null
            ).setApplicationName("elearning-platform").build();
            
            return getVideoDuration(youtube, videoId);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }
    
    private int getVideoDuration(YouTube youtube, String videoId) {
        try {
            YouTube.Videos.List videoRequest = youtube.videos()
                    .list(java.util.Arrays.asList("contentDetails"));
            
            VideoListResponse videoResponse = videoRequest
                    .setId(java.util.Arrays.asList(videoId))
                    .setKey(apiKey)
                    .execute();
            
            if (videoResponse.getItems() != null && !videoResponse.getItems().isEmpty()) {
                Video video = videoResponse.getItems().get(0);
                String iso8601Duration = video.getContentDetails().getDuration();
                
                // Parse ISO 8601 duration (e.g., "PT15M33S" or "PT1H2M10S")
                Duration duration = Duration.parse(iso8601Duration);
                long totalSeconds = duration.getSeconds();
                int minutes = (int) Math.ceil(totalSeconds / 60.0);
                
                return minutes;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return 0;
    }
    
    public String getVideoEmbedUrl(String videoId) {
        return "https://www.youtube.com/embed/" + videoId;
    }
}
