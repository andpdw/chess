package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.ConnectionError;
import dataaccess.DataStorage;
import dataaccess.sql.DatabaseStorage;
import handler.UnauthorizedException;
import model.*;
import org.mindrot.jbcrypt.BCrypt;
import server.websocket.Connection;

import java.util.List;
import java.util.Objects;

public class Service {
    private DataStorage dataBase;

    public Service() {
        try {
            dataBase = new DatabaseStorage();
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        } catch (Exception e) {
            System.out.println("Error setting up DC: " + e);
        }
    }

    public void clear() {
        try {
            dataBase.clearAuthData();
            dataBase.clearUserData();
            dataBase.clearGameData();
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public AuthData registerUser(UserData userData) {
        if (!userData.validData()) {
            throw new BadRequestException("bad request");
        } else if (dataBase.getUserData(userData.getUsername()) != null) {
            throw new AlreadyTakenException("Username is already taken");
        } else {
            try {
                AuthData authData = new AuthData(userData.getUsername());
                dataBase.setUserData(userData);
                dataBase.setAuthData(authData);
                return authData;
            } catch (ConnectionError e) {
                throw new ConnectionError(e.toString());
            }
        }
    }

    public AuthData loginUser(LoginData loginData) {
        if (!loginData.validData()) {
            throw new BadRequestException("bad request");
        } else if (dataBase.getUserData(loginData.getUsername()) == null) {
            throw new UnauthorizedException("Unable to find account matching the username");
        } else if (!BCrypt.checkpw(loginData.getPassword(), dataBase.getUserData(loginData.getUsername()).getPassword())) {
            throw new UnauthorizedException("Incorrect password");
        } else {
            try {
                AuthData authData = new AuthData(loginData.getUsername());
                dataBase.setAuthData(authData);
                return authData;
            } catch (ConnectionError e) {
                throw new ConnectionError(e.toString());
            }
        }
    }

    public void logoutUser(String authToken) {
        try {
            dataBase.removeAuthData(authToken);
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public List<GameData> listGames() {
        try {
            return dataBase.getAllGames();
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public int createGame(String gameName) {
        try {
            int gameID = dataBase.getNextGameID();
            GameData gameData = new GameData(gameID, gameName);
            return dataBase.setGameData(gameData);
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public void joinGame(String authToken, JoinGameData joinGameData) {
        if (!joinGameData.validData()) {
            throw new BadRequestException("bad request");
        }
        GameData gameData = dataBase.getGameData(joinGameData.getGameID());
        if (gameData == null) {
            throw new BadRequestException("Unable to find matching gameID");
        }

        String userName = dataBase.getAuthData(authToken).getUsername();

        if (Objects.equals(joinGameData.getPlayerColor(), "WHITE")) {
            if (gameData.getWhiteUsername() == null || gameData.getWhiteUsername().isEmpty()) {
                gameData.setWhiteUserName(userName);
            } else {
                throw new AlreadyTakenException("Player already taken");
            }
        } else if (Objects.equals(joinGameData.getPlayerColor(), "BLACK")) {
            if (gameData.getBlackUsername() == null || gameData.getBlackUsername().isEmpty()) {
                gameData.setBlackUserName(userName);
            } else {
                throw new AlreadyTakenException("Player already taken");
            }
        }
        try {
            dataBase.setGameData(gameData);
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public void leaveGame(JoinGameData joinGameData) {
        GameData gameData = dataBase.getGameData(joinGameData.getGameID());
        if (Objects.equals(joinGameData.getPlayerColor(), "WHITE")) {
            gameData.setWhiteUserName(null);
        } else {
            gameData.setBlackUserName(null);
        }
        try {
            dataBase.setGameData(gameData);
        } catch (Exception e) {
            throw new ConnectionError(e.toString());
        }
    }

    public boolean authorized(String authToken) {
        try {
            AuthData authData = dataBase.getAuthData(authToken);
            return authData != null && authData.validToken();
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public String getUsername(String authToken) {
        try {
            return dataBase.getAuthData(authToken).getUsername();
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public ChessGame.TeamColor getTeamColor(String username, Integer gameId) {
        try {
            GameData gameData = dataBase.getGameData(gameId);
            if (username.equals(gameData.getWhiteUsername())) {
                return ChessGame.TeamColor.WHITE;
            } else if (username.equals(gameData.getBlackUsername())) {
                return ChessGame.TeamColor.BLACK;
            } else {
                return null;
            }
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public GameData getGame(Integer gameId) {
        try {
            return dataBase.getGameData(gameId);
        } catch (ConnectionError e) {
            throw new ConnectionError(e.toString());
        }
    }

    public ChessGame.TeamColor makeMove(ChessMove chessMove, Integer gameId, String authToken) throws InvalidMoveException {
        try {
            GameData gameData = dataBase.getGameData(gameId);
            ChessGame chessGame = gameData.getGame();
            if (!Objects.equals(gameData.nextUsername(), dataBase.getAuthData(authToken).getUsername())) {
                throw new InvalidMoveException("It is the other teams turn");
            }
            if (chessGame.getBoard().getPiece(chessMove.getStartPosition()) == null) {
                throw new InvalidMoveException("There is no piece at the starting position");
            }

            ChessGame.TeamColor movingTeam = chessGame.getTeamTurn();
            chessGame.makeMove(chessMove);
            dataBase.setGameData(new GameData(gameData, chessGame));
            return movingTeam;
        } catch (InvalidMoveException e) {
            throw new InvalidMoveException(e.getMessage());
        }
    }

    public ChessGame.TeamColor inCheck(Integer gameId) {
        try {
            GameData gameData = dataBase.getGameData(gameId);
            ChessGame chessGame = gameData.getGame();
            if (chessGame.isInCheck(ChessGame.TeamColor.WHITE)) {
                return ChessGame.TeamColor.WHITE;
            }
            if (chessGame.isInCheck(ChessGame.TeamColor.BLACK)) {
                return ChessGame.TeamColor.BLACK;
            }
            return null;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    public String inCheckMate(Integer gameId) {
        try {
            GameData gameData = dataBase.getGameData(gameId);
            ChessGame chessGame = gameData.getGame();
            if (chessGame.isInCheckmate(ChessGame.TeamColor.WHITE)) {
                chessGame.setWinner(ChessGame.TeamColor.BLACK);
                dataBase.setGameData(new GameData(gameData, chessGame));
                return gameData.getBlackUsername();
            }
            if (chessGame.isInCheckmate(ChessGame.TeamColor.BLACK)) {
                chessGame.setWinner(ChessGame.TeamColor.WHITE);
                dataBase.setGameData(new GameData(gameData, chessGame));
                return gameData.getWhiteUsername();
            }
            return null;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    public ChessGame.TeamColor inStalemate(Integer gameId) {
        try {
            GameData gameData = dataBase.getGameData(gameId);
            ChessGame chessGame = gameData.getGame();
            if (chessGame.isInStalemate(ChessGame.TeamColor.WHITE)) {
                return ChessGame.TeamColor.WHITE;
            }
            if (chessGame.isInStalemate(ChessGame.TeamColor.BLACK)) {
                return ChessGame.TeamColor.BLACK;
            }
            return null;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    public String resign(String username, Integer gameId) {
        try {
            GameData gameData = dataBase.getGameData(gameId);
            ChessGame chessGame = gameData.getGame();
            if (username == null) {
                throw new BadRequestException("User not in game");
            }
            if (chessGame.getWinner() != null) {
                throw new BadRequestException("Game is already over");
            }
            if (gameData.getBlackUsername().equals(username)) {
                chessGame.resign(ChessGame.TeamColor.BLACK);
                dataBase.setGameData(new GameData(gameData, chessGame));
                return gameData.getWhiteUsername() + " (White) ";
            } else if (gameData.getWhiteUsername().equals(username)){
                chessGame.resign(ChessGame.TeamColor.WHITE);
                dataBase.setGameData(new GameData(gameData, chessGame));
                return gameData.getBlackUsername() + " (Black) ";
            } else {
                throw new BadRequestException("Username is not in the game");
            }
        } catch (BadRequestException e) {
            throw new BadRequestException(e.getMessage());
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return null;
    }
}
