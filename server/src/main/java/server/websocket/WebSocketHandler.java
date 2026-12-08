package server.websocket;


import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import handler.HandlerClass;
import handler.UnauthorizedException;
import io.javalin.websocket.*;
import service.BadRequestException;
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
            join(connection, userGameCommand);
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
            makeMove(connection, userGameCommand);
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.LEAVE) {
            leave(connection, userGameCommand);
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.RESIGN) {
            resign(connection, userGameCommand);
        }
    }

    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket Server Closed");
        leave(new SessionConnection(ctx.session), null);
    }

    private void join(Connection connection, UserGameCommand userGameCommand) {
        try {
            checkAuthorized(userGameCommand.getAuthToken());
            if (!handler.userInGame(userGameCommand.getAuthToken(), userGameCommand.getGameID())) {
                observe(connection, userGameCommand);
            } else {
                connections.add(connection, userGameCommand.getGameID());

                String color = "WHITE";
                if (handler.getTeamColor(userGameCommand.getAuthToken(), userGameCommand.getGameID()) == ChessGame.TeamColor.BLACK) {
                    color = "BLACK";
                }
                String notificationMsg = handler.getUsername(userGameCommand.getAuthToken()) + " joined the game as " + color + ".";
                ServerMessage broadcastServerMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMsg);
                ServerMessage loadGameServerMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID());
                connections.broadcastGame(userGameCommand.getGameID(), broadcastServerMessage, connection);
                connections.sendToConnection(connection, loadGameServerMessage);
            }
        } catch (Exception e) {
            sendError(connection, e.getMessage());
        }
    }

    private void observe(Connection connection, UserGameCommand userGameCommand) {
        connections.add(connection, userGameCommand.getGameID());

        String notificationMsg = handler.getUsername(userGameCommand.getAuthToken()) + " is observing the game.";
        ServerMessage broadcastMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMsg);
        ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID());
        connections.broadcastGame(userGameCommand.getGameID(), broadcastMessage, connection);
        connections.sendToConnection(connection, loadGameMessage);
    }

    private void leave(Connection connection, UserGameCommand userGameCommand) {
        try {
            connections.remove(connection);
            handler.leaveGame(userGameCommand.getAuthToken(), userGameCommand.getGameID());
            String msg = handler.getUsername(userGameCommand.getAuthToken()) + " has left the game";
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
            connections.broadcastGame(userGameCommand.getGameID(), serverMessage);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private void makeMove(Connection connection, UserGameCommand userGameCommand) {
        try {
            checkAuthorized(userGameCommand.getAuthToken());
            ChessMove chessMove = userGameCommand.getMove();
            handler.makeMove(userGameCommand.getAuthToken(), chessMove, userGameCommand.getGameID());
            String notificationMessage = handler.getUsername(userGameCommand.getAuthToken()) + " made a move.";
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMessage);
            connections.broadcastGame(userGameCommand.getGameID(), serverMessage, connection);

            ChessGame.TeamColor teamInCheck = handler.inCheck(userGameCommand.getGameID());
            String winningTeam = handler.inCheckMate(userGameCommand.getGameID());
            ChessGame.TeamColor teamInStalemate = handler.inStalemate(userGameCommand.getGameID());

            if (teamInStalemate != null) {
                String msg = teamInStalemate + " is in stalemate";
                ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID(), msg);
                connections.broadcastGame(userGameCommand.getGameID(), loadGameMessage);
            } else if (winningTeam != null) {
                String team = "WHITE";
                if (handler.getTeamColor(userGameCommand.getAuthToken(), userGameCommand.getGameID()) == ChessGame.TeamColor.BLACK) {
                    team = "BLACK";
                }
                String msg = "Checkmate! " + winningTeam + " (" + team + ")" + " has won!";
                ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID());
                ServerMessage gameWonMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
                connections.broadcastGame(userGameCommand.getGameID(), loadGameMessage);
                connections.broadcastGame(userGameCommand.getGameID(), gameWonMessage);

            } else if (teamInCheck != null) {
                String msg;
                if (teamInCheck == ChessGame.TeamColor.WHITE) {
                    msg = handler.getTeamUsername(userGameCommand.getGameID(), teamInCheck) + " WHITE";
                } else {
                    msg = handler.getTeamUsername(userGameCommand.getGameID(), teamInCheck) + " BLACK";
                }
                msg += " is in check.";
                ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID(), msg);
                connections.broadcastGame(userGameCommand.getGameID(), loadGameMessage);
            } else {
                ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, userGameCommand.getGameID());
                connections.broadcastGame(userGameCommand.getGameID(), loadGameMessage);
            }
        } catch (InvalidMoveException | UnauthorizedException e) {
            String msg = e.getMessage();
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.ERROR, msg);
            connections.sendToConnection(connection, serverMessage);
        }
    }

    private void resign(Connection connection, UserGameCommand userGameCommand) {
        try {
            String winner = handler.resign(userGameCommand.getAuthToken(), userGameCommand.getGameID());
            String msg = userGameCommand.getUsername() + " has resigned. " + winner + "has won!";
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg, true);
            connections.broadcastGame(userGameCommand.getGameID(), serverMessage);
        } catch (BadRequestException e) {
            String msg = e.getMessage();
            ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.ERROR, msg);
            connections.sendToConnection(connection, serverMessage);
        }
    }

    private void sendError(Connection connection, String msg) {
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.ERROR, msg);
        connections.sendToConnection(connection, serverMessage);
    }

    private void checkAuthorized(String authToken) {
        handler.checkIfAuthorized(authToken);
    }
}
