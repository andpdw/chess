package model;

import chess.ChessGame;

public class GameData {
    private int gameID;
    private String whiteUsername;
    private String blackUsername;
    private String gameName;
    private ChessGame game;

    public GameData(int id, String name) {
        gameName = name;
        gameID = id;
        game = new ChessGame();
    }

    public GameData(GameData oldGameData, ChessGame newGame) {
        gameID = oldGameData.getID();
        whiteUsername = oldGameData.getWhiteUsername();
        blackUsername = oldGameData.getBlackUsername();
        gameName = oldGameData.getGameName();
        game = newGame;
    }

    public int getID() {
        return gameID;
    }

    public void setID(int id) {
        gameID = id;
    }

    public String getGameName() {
        return gameName;
    }

    public ChessGame getGame() {
        return game;
    }

    public String getWhiteUsername() {
        return whiteUsername;
    }

    public String getBlackUsername() {
        return blackUsername;
    }

    public void setBlackUserName(String userName) {
        blackUsername = userName;
    }

    public void setWhiteUserName(String userName) {
        whiteUsername = userName;
    }

    public void removeBlackUserName() {
        blackUsername = "";
    }

    public void removeWhiteUserName() {
        whiteUsername = "";
    }

    public String nextUsername() {
        if (game.getTeamTurn() == ChessGame.TeamColor.WHITE) {
            return whiteUsername;
        } else {
            return blackUsername;
        }
    }
}
