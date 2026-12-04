package websocket;

import websocket.messages.ServerMessage;

public class NotificationReceiver {
    public void notify(ServerMessage serverMessage) {
        if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION) {
            System.out.println(serverMessage.getMsgData());
        }
    }
}
