package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import model.GameData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class BoardOutput {
    String defaultColors = "\u001b[32;40m";

    public enum BoardSpace {LIGHT, DARK}

    public String setSpace(String val) {
        return " " + val + " ";
    }

    public String setBoardSpace(ChessPiece piece, BoardSpace space, boolean validMove) {
        String escapeSeq = "\u001b[";
        String blackForeground = "32;";
        String whiteForeground = "34;";
        String darkBackground = "40";
        String lightBackground = "100";

        if (validMove) {
            darkBackground = "41";
            lightBackground = "43";
        }

        String output = escapeSeq;

        if (piece == null || piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
            output += whiteForeground;
        } else {
            output += blackForeground;
        }

        if (space == BoardSpace.LIGHT) {
            output += lightBackground + "m";
        } else {
            output += darkBackground + "m";
        }

        if (piece == null) {
            output += "   ";
        } else {
            output += " " + piece + " ";
        }
        return output;
    }

    public BoardSpace swapSpace(BoardSpace current) {
        if (current == BoardSpace.LIGHT) {
            return BoardSpace.DARK;
        } else {
            return BoardSpace.LIGHT;
        }
    }

    public String displayBoard(String playerColor, GameData gameData) {
        return displayBoard(playerColor, gameData, null);
    }

    public String displayBoard(String playerColor, GameData gameData, Collection<ChessMove> validMoves) {
        boolean showValidMoves = false;
        if (validMoves != null) {
            showValidMoves = true;
        }

        StringBuilder output = new StringBuilder();
        Integer count = 1;
        Integer countDir = 1;
        int rowCount = 9;
        int rowDir = -1;
        List<String> colVal = new ArrayList<>(List.of("h", "g", "f", "e", "d", "c", "b", "a"));
        String boardColor = "\u001b[30;47;1m";
        String endColorCode = "\u001b[0m";
        BoardSpace currentSpace = BoardSpace.LIGHT;

        if (playerColor == null || playerColor.equals("WHITE")) {
            count = 8;
            countDir = -1;
            Collections.reverse(colVal);
            rowCount = 0;
            rowDir = 1;
        }

        //Top row
        output.append(boardColor);
        output.append(setSpace(" "));
        for (String col : colVal) {
            output.append(setSpace(col));
        }
        output.append(setSpace(" "));
        output.append(endColorCode);
        output.append("\n");

        for (int y = count; (y > 0 && y < 9); y += countDir) {
            for (int x = rowCount; (x < 10 && x > -1); x+=rowDir) {
                if (x == 0 || x == 9) {
                    output.append(boardColor);
                    output.append(setSpace(String.valueOf(y)));
                    output.append(endColorCode);
                } else {
                    ChessPosition pos = new ChessPosition(y, x);
                    ChessPiece piece = gameData.getGame().getBoard().getPiece(pos);
                    boolean valid = false;
                    if (showValidMoves) {
                        valid = isValid(validMoves, pos);
                    }
                    output.append(setBoardSpace(piece, currentSpace, valid));
                    currentSpace = swapSpace(currentSpace);
                }
            }
            output.append("\n");
            currentSpace = swapSpace(currentSpace);
        }

        //Bottom Row
        output.append(boardColor);
        output.append(setSpace(" "));
        for (String col : colVal) {
            output.append(setSpace(col));
        }
        output.append(setSpace(" "));
        output.append(defaultColors);
        output.append("\n");

        return output.toString();
    }

    public Boolean isValid(Collection<ChessMove> validMoves, ChessPosition startPos) {
        for (ChessMove move : validMoves) {
            if (move.getEndPosition().equals(startPos)) {
                return true;
            }
        }
        return false;
    }
}
