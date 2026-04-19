package com.chat.dto;

public class ChatRoomDto {

    private Long id;
    private String name;
    private String description;
    private String type;
    private long memberCount;
    private boolean member;

    public ChatRoomDto() {}

    public ChatRoomDto(Long id, String name, String description, String type, long memberCount, boolean member) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.type = type;
        this.memberCount = memberCount;
        this.member = member;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getMemberCount() { return memberCount; }
    public void setMemberCount(long memberCount) { this.memberCount = memberCount; }

    public boolean isMember() { return member; }
    public void setMember(boolean member) { this.member = member; }
}
