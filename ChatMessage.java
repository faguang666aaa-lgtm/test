package com.lovecat.game;

/**
 * 聊天消息数据模型（支持 Gson 序列化/反序列化以实现聊天记忆）
 */
public class ChatMessage {

    /** 消息发送者类型 */
    public enum Sender {
        USER,
        AI
    }

    private String content;
    private Sender sender;
    private long timestamp;

    /** Gson 反序列化需要 */
    public ChatMessage() {}

    public ChatMessage(String content, Sender sender) {
        this.content = content;
        this.sender = sender;
        this.timestamp = System.currentTimeMillis();
    }

    public String getContent() { return content; }
    public Sender getSender() { return sender; }
    public long getTimestamp() { return timestamp; }
    public boolean isFromUser() { return sender == Sender.USER; }
    public boolean isFromAi() { return sender == Sender.AI; }
}
