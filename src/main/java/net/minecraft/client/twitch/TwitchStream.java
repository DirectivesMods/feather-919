package net.minecraft.client.twitch;

import tv.twitch.ErrorCode;
import tv.twitch.broadcast.IngestServer;
import tv.twitch.chat.ChatUserInfo;

public interface TwitchStream {
    void shutdown();

    void update();

    void submit();

    boolean canBroadcast();

    boolean isReadyToBroadcast();

    boolean isBroadcasting();

    void sendActionMetadata(StreamMetadata metadata, long time);

    void sendSpanMetadata(StreamMetadata metadata, long start, long end);

    boolean isPaused();

    void runCommercial();

    void pause();

    void resume();

    void updateVolume();

    void start();

    void stop();

    IngestServer[] getServers();

    void startIngestTesting();

    IngestTester getIngestTester();

    boolean isIngestTesting();

    int getViewerCount();

    boolean m_78750311();

    String getChannel();

    ChatUserInfo getUserInfo(String string);

    void sendMessage(String message);

    boolean m_47846141();

    ErrorCode m_95287937();

    boolean isLoggedIn();

    void m_81426620(boolean bl);

    boolean isMicMuted();

    TwitchStream.ErrorReason getErrorReason();

    enum ErrorReason {
        ERROR,
        INVALID_TOKEN;
    }
}
