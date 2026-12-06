package model;

import chess.ChessGame;

import java.util.Objects;

public class JoinGameData {
    private String playerColor;
    private int gameID;

    public JoinGameData(String playerColorIn, int gameIDin) {
        playerColor = playerColorIn;
        gameID = gameIDin;
    }

    public String getPlayerColor() {
        return playerColor;
    }

    public int getGameID() {
        return gameID;
    }

    public ChessGame.TeamColor getTeamColor() {
        if (Objects.equals(playerColor, "WHITE")) {
            return ChessGame.TeamColor.WHITE;
        } else if (Objects.equals(playerColor, "BLACK")){
            return ChessGame.TeamColor.BLACK;
        } else {
            return null;
        }
    }

    public boolean validData() {
        return gameID > 0 && (Objects.equals(playerColor, "WHITE") || Objects.equals(playerColor, "BLACK") || Objects.equals(playerColor, null));
    }
}
