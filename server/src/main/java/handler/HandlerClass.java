package handler;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.ConnectionError;
import model.AuthData;
import model.GameData;
import model.UserData;
import model.JoinGameData;
import model.LoginData;
import server.websocket.Connection;
import service.BadRequestException;
import service.Service;

import java.util.List;
import java.util.Objects;

public class HandlerClass {
    private Service service;

    public HandlerClass() {
        try {
            service = new Service();
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public void clear() {
        try {
            service.clear();
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public AuthData registerUser(UserData userData) {
        try {
            return service.registerUser(userData);
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public AuthData loginUser(LoginData loginData) {
        try {
            return service.loginUser(loginData);
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public void logoutUser(String authToken) {
        try {
            checkIfAuthorized(authToken);
            service.logoutUser(authToken);
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public List<GameData> listGames(String authToken) {
        try {
            checkIfAuthorized(authToken);
            return service.listGames();
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public int createGame(String authToken, String gameName) {
        try {
            checkIfAuthorized(authToken);
            return service.createGame(gameName);
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public void joinGame(String authToken, JoinGameData joinGameData) {
        try {
            checkIfAuthorized(authToken);
            service.joinGame(authToken, joinGameData);
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public void leaveGame(String authToken, Integer gameId) {
        try {
            checkIfAuthorized(authToken);
            String username = getUsername(authToken);
            ChessGame.TeamColor teamColor = service.getTeamColor(username, gameId);
            String team = null;
            if (teamColor == ChessGame.TeamColor.WHITE) {
                team = "WHITE";
            } else if (teamColor == ChessGame.TeamColor.BLACK) {
                team = "BLACK";
            }
            JoinGameData leaveGameData = new JoinGameData(team, gameId);
            service.leaveGame(leaveGameData);
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        };
    }

    public ChessGame.TeamColor getTeamColor(String authToken, Integer gameId) {
        try {
            String username = getUsername(authToken);
            return service.getTeamColor(username, gameId);
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public ChessGame.TeamColor inCheck(Integer gameId) {
        return service.inCheck(gameId);
    }

    public String inCheckMate(Integer gameId) {
        return service.inCheckMate(gameId);
    }

    public ChessGame.TeamColor inStalemate(Integer gameId) {
        return service.inStalemate(gameId);
    }

    public void checkIfAuthorized(String authToken) {
        try {
            if (!service.authorized(authToken)) {
                throw new UnauthorizedException("unauthorized");
            }
        } catch (ConnectionError e) {
            throw new ConnectionError(toString());
        }
    }

    public ChessGame.TeamColor makeMove(String authToken, ChessMove chessMove, Integer gameId) throws InvalidMoveException {
        try {
            checkIfAuthorized(authToken);
            return service.makeMove(chessMove, gameId, authToken);
        } catch (InvalidMoveException e) {
            throw new InvalidMoveException(e.getMessage());
        }
    }

    public String getUsername(String authToken) {
        try {
            return service.getUsername(authToken);
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    public String resign(String authToken, Integer gameId) {
        try {
            checkIfAuthorized(authToken);
            return service.resign(service.getUsername(authToken), gameId);
        } catch (BadRequestException e) {
            throw new BadRequestException(e.getMessage());
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    public String getTeamUsername(Integer gameId, ChessGame.TeamColor color) {
        if (color == ChessGame.TeamColor.BLACK) {
            return service.getGame(gameId).getBlackUsername();
        } else {
            return service.getGame(gameId).getWhiteUsername();
        }
    }

    public Boolean userInGame(String authToken, Integer gameId) {
        try {
            String username = service.getUsername(authToken);
            GameData game = service.getGame(gameId);
            if ((Objects.equals(game.getBlackUsername(), username) || Objects.equals(game.getWhiteUsername(), username)) && username != null) {
                return true;
            } else {
                return false;
            }
        } catch (BadRequestException e) {
            throw new BadRequestException(e.getMessage());
        }
    }
}
