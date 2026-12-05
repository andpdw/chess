package websocket;

import client.ChessClient;
import websocket.messages.ServerMessage;

public class NotificationReceiver {
    ChessClient chessClient;

    public NotificationReceiver(ChessClient chessClient) {
        this.chessClient = chessClient;
    }

    public void notify(ServerMessage serverMessage) {
        if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION && serverMessage.gameOver()) {
            System.out.println(serverMessage.getMsgData());
            chessClient.setGameOver(serverMessage.getMsgData());
        } else if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION) {
            System.out.println(serverMessage.getMsgData());
        } else if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {
            chessClient.printGame(serverMessage.getGame());
            if (serverMessage.getMsgData() != null) {
                System.out.println(serverMessage.getMsgData());
                chessClient.setGameOver(serverMessage.getMsgData());
            }
        } else {
            System.out.println(serverMessage.getMsgData());
        }
    }
}
