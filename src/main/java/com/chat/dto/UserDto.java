package com.chat.dto;

public class UserDto {

    private Long id;
    private String username;
    private String displayName;
    private String avatarColor;
    private boolean online;
    private String lastSeen;

    public UserDto() {}

    public UserDto(Long id, String username, String displayName, String avatarColor, boolean online, String lastSeen) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.avatarColor = avatarColor;
        this.online = online;
        this.lastSeen = lastSeen;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getAvatarColor() { return avatarColor; }
    public void setAvatarColor(String avatarColor) { this.avatarColor = avatarColor; }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    public String getLastSeen() { return lastSeen; }
    public void setLastSeen(String lastSeen) { this.lastSeen = lastSeen; }
}
