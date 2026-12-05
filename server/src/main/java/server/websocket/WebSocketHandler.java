package server.websocket;


import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import handler.HandlerClass;
import io.javalin.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private ConnectionManager connections;
    private HandlerClass handler;

    public WebSocketHandler(ConnectionManager connections, HandlerClass handler) {
        this.connections = connections;
        this.handler = handler;
    }

    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand userGameCommand = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        if (userGameCommand.getCommandType() == UserGameCommand.CommandType.CONNECT) {
            join(connection, userGameCommand.getGameID(), userGameCommand.getMsg());
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.OBSERVE) {
            observe(connection, userGameCommand.getGameID(), userGameCommand.getMsg());
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
            makeMove(connection, userGameCommand);
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.LEAVE) {
            leave(connection, userGameCommand.getGameID(), userGameCommand.getMsg());
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.RESIGN) {
            resign(connection, userGameCommand);
        }
    }

    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket Server Closed");
        leave(new SessionConnection(ctx.session), null, null);
    }

    private void join(Connection connection, Integer gameId, String msg) {
        connections.add(connection, gameId);
        System.out.println(msg);
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
        connections.broadcastGame(gameId, serverMessage, connection);
    }

    private void observe(Connection connection, Integer gameId, String msg) {
        connections.add(connection, gameId);
        System.out.println(msg);
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
        connections.broadcastGame(gameId, serverMessage, connection);
    }

    private void leave(Connection connection, Integer gameId, String msg) {
        connections.remove(connection);
        System.out.println(msg);
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
        connections.broadcastGame(gameId, serverMessage, connection);
    }

    private void makeMove(Connection connection, UserGameCommand userGameCommand) {
        try {
            ChessMove chessMove = userGameCommand.getMove();
            handler.makeMove(userGameCommand.getAuthToken(), chessMove, userGameCommand.getGameID());
            ChessGame.TeamColor teamInCheck = handler.inCheck(userGameCommand.getGameID());
            String winningTeam = handler.inCheckMate(userGameCommand.getGameID());
            ChessGame.TeamColor teamInStalemate = handler.inStalemate(userGameCommand.getGameID());
            if (winningTeam != null) {
                String msg = "Checkmate! " + winningTeam + " has won!";
                ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID(), msg);
                connections.broadcastGame(userGameCommand.getGameID(), serverMessage, null);
            } else if (teamInCheck != null) {
                String msg;
                if (teamInCheck == ChessGame.TeamColor.WHITE) {
                    msg = "WHITE";
                } else {
                    msg = "BLACK";
                }
                msg += " is in check.";
                ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID(), msg);
                connections.broadcastGame(userGameCommand.getGameID(), serverMessage, null);
            } else if (teamInStalemate != null) {
                String msg = teamInStalemate + " is in stalemate";
                ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID(), msg);
                connections.broadcastGame(userGameCommand.getGameID(), serverMessage, null);
            } else {
                ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID());
                connections.broadcastGame(userGameCommand.getGameID(), serverMessage, connection);
            }
        } catch (InvalidMoveException e) {
            String msg = e.getMessage();
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.ERROR, msg);
            connections.sendToConnection(connection, serverMessage);
        }
    }

    private void resign(Connection connection, UserGameCommand userGameCommand) {
        try {
            String winner = handler.resign(userGameCommand.getAuthToken(), userGameCommand.getUsername(), userGameCommand.getGameID());
            String msg = userGameCommand.getUsername() + " has resigned. " + winner + "has won!";
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg, true);
            connections.broadcastGame(userGameCommand.getGameID(), serverMessage, null);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }
}
