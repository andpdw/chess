package websocket.messages;

import com.google.gson.Gson;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {
    private static Gson GSON = new Gson();
    ServerMessageType serverMessageType;
    String message;
    String errorMessage;
    Integer game;
    Boolean endGame = false;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION
    }

    public ServerMessage(ServerMessageType type, String message) {
        if (type == ServerMessageType.ERROR) {
            this.errorMessage = message;
        } else {
            this.message = message;
        }
        this.serverMessageType = type;
    }

    public ServerMessage(ServerMessageType type, String message, Boolean endGame) {
        if (type == ServerMessageType.ERROR) {
            this.errorMessage = message;
        } else {
            this.message = message;
        }
        this.serverMessageType = type;
        this.message = message;
        this.endGame = true;
    }

    public ServerMessage(ServerMessageType type, Integer game) {
        this.serverMessageType = type;
        this.game = game;
    }

    public ServerMessage(ServerMessageType type, Integer game, String msg) {
        if (type == ServerMessageType.ERROR) {
            this.errorMessage = msg;
        } else {
            this.message = msg;
        }
        this.serverMessageType = type;
        this.game = game;
    }

    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    public String getMsgData() {
        if (serverMessageType == ServerMessageType.ERROR) {
            return errorMessage;
        } else {
            return message;
        }
    }

    public Integer getGame() {
        return game;
    }

    public Boolean gameOver() {
        return endGame;
    }

    @Override
    public String toString() {
        return GSON.toJson(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }
}
