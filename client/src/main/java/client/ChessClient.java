package client;
import chess.*;
import com.google.gson.Gson;
import model.*;
import websocket.NotificationReceiver;
import websocket.WebSocketFacade;
import java.util.*;

public class ChessClient {
    private ServerFacade server;
    private WebSocketFacade ws;
    private String authToken;
    private GameState gameState = GameState.LOGGED_OUT;
    private Map<Integer, Integer> gameIdMapping;
    private Integer clientGameIdCount = 1;
    private Boolean scannedGames;
    private String username;
    private String defaultColors = "\u001b[32;40m";
    private String playerColor = null;
    private Integer currentGameId = null;
    private Boolean checkingResign = false;
    private ArrayList<ChessMove> validMoves;
    private Boolean gettingPromotion = false;
    private ChessPosition startPos = null;
    private ChessPosition endPos = null;
    private String currentGameStatus = null;
    private final Map<Character, Integer> colMappings = new HashMap<>(Map.of('a', 1, 'b', 2, 'c', 3, 'd', 4, 'e', 5, 'f', 6, 'g', 7, 'h', 8));
    public enum GameState {LOGGED_OUT, LOGGED_IN, IN_GAME, OBSERVING}
    public ChessClient(String serverUrl) {
        server = new ServerFacade(serverUrl);
        NotificationReceiver notificationReceiver = new NotificationReceiver(this);
        ws = new WebSocketFacade(serverUrl, notificationReceiver, this);
        gameIdMapping = new HashMap<>();
        scannedGames = false;
        username = null;
    }
    public void run() {
        System.out.print(defaultColors);
        System.out.println("Welcome to my chess game! Sign in or register to start, or type \"help\" for more options.");
        Scanner scanner  = new Scanner(System.in);
        var line = "";
        while (!line.equals("quit")) {
            line = scanner.nextLine();
            String[] input = line.toLowerCase().split(" ");
            String[] params = Arrays.copyOfRange(input, 1, input.length);
            String command = input[0];
            try {
                if (command.equals("clear")) {
                    clear();
                    System.out.println("DB has been cleared");
                } else if (command.equals("register")) {register(params);
                } else if (command.equals("login")) {login(params);
                } else if (command.equals("logout")) {logout();
                } else if (command.equals("create")) {createGame(params);
                } else if (command.equals("list")) {listGames();
                } else if (command.equals("join")) {joinGame(params);
                } else if (command.equals("observe")) {observeGame(params);
                } else if (command.equals("move")) {makeMove(params);
                } else if (command.equals("leave")) {leave();
                } else if (command.equals("redraw")) {redraw();
                } else if (command.equals("resign")) {resign();
                } else if (command.equals("yes")) {resignTrue();
                } else if (command.equals("no")) {resignFalse();
                } else if (command.equals("moves")) {showValidMoves(params);
                } else if (command.equals("help")) {help();
                } else if (command.equals("q") || command.equals("r") ||command.equals("k") || command.equals("b")) {getPromotion(command);
                } else if (command.equals("quit")) {break;
                } else {System.out.println("Unknown command, please try again or type \"help\" for more options");
                }
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }
    public void help() {
        String commandColor = "\u001b[32;40m";
        String descriptionColor = "\u001b[31;40m";
        resigningCheck();
        if (gameState == GameState.LOGGED_IN) {
            System.out.print(
                    commandColor + "\thelp " + descriptionColor + "- list possible commands\n" +
                    commandColor + "\tlogout " + descriptionColor + "- logout of client\n" +
                    commandColor + "\tcreate <NAME> " + descriptionColor + "- create a game\n" +
                    commandColor + "\tlist " + descriptionColor + "- lists current games\n" +
                    commandColor + "\tjoin <ID> <WHITE|BLACK> " + descriptionColor + "- join game with id and color\n" +
                    commandColor + "\tobserve <ID> " + descriptionColor + "- observe game with id\n" +
                    defaultColors);
        } else if (gameState == GameState.IN_GAME) {
            System.out.print(
                    commandColor + "\thelp " + descriptionColor + "- list possible commands\n" +
                    commandColor + "\tredraw " + descriptionColor + "- redraws the chess board\n" +
                    commandColor + "\tleave " + descriptionColor + "- leaves game game\n" +
                    commandColor + "\tmove <STARTING POSITION> <ENDING POSITION> " + descriptionColor + "- makes move on the board\n" +
                    commandColor + "\tresign " + descriptionColor + "- resigns from the game\n" +
                    commandColor + "\tmoves <PIECE POSITION> " + descriptionColor + "- shows legal moves for selected piece\n" +
                    defaultColors
            );
        } else if (gameState == GameState.OBSERVING) {
            System.out.print(
                    commandColor + "\thelp " + descriptionColor + "- list possible commands\n" +
                    commandColor + "\tredraw " + descriptionColor + "- redraws the chess board\n" +
                    commandColor + "\tleave " + descriptionColor + "- leaves game game\n" +
                    commandColor + "\tmoves <PIECE POSITION> " + descriptionColor + "- shows legal moves for selected piece\n" +
                    defaultColors
            );
        } else {
            System.out.print(
                    commandColor + "\thelp " + descriptionColor + "- list possible commands\n" +
                    commandColor + "\tquit " + descriptionColor + "- exit the program\n" +
                    commandColor + "\tlogin <USERNAME> <PASSWORD> " + descriptionColor + "- login to user\n" +
                    commandColor + "\tregister <USERNAME> <PASSWORD> <EMAIL> " + descriptionColor + "- register a new account\n" +
                    defaultColors);
        }
    }

    public void register(String... params) {
        resigningCheck();
        isLoggedOut();
        if (params.length != 3) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }

        try {
            UserData userData = new UserData(params[0], params[1], params[2]);
            AuthData authData = server.registerUser(userData);
            authToken = authData.getAuthToken();
            gameState = GameState.LOGGED_IN;
            username = params[0];
            System.out.println("Registration successful. Logged in as " + params[0]);
        } catch (ResponseException e) {
            System.out.println(errorJsonToString(e.getMessage()));
        }
    }

    public void login(String... params) {
        resigningCheck();
        isLoggedOut();
        if (params.length != 2) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }

        try {
            LoginData loginData = new LoginData(params[0], params[1]);
            AuthData authData = server.loginUser(loginData);
            authToken = authData.getAuthToken();
            gameState = GameState.LOGGED_IN;
            System.out.println("Logged in as " + params[0]);
            username = params[0];
        } catch (ResponseException e) {
            System.out.println(errorJsonToString(e.getMessage()));
        }
    }

    public void logout() {
        resigningCheck();
        isLoggedIn();

        try {
            server.logoutUser(authToken);
            gameState = GameState.LOGGED_OUT;
            username = null;
            System.out.println("You have been logged out");
        } catch (ResponseException e) {
            System.out.println(e.getMessage());
        }
    }

    public void createGame(String... params) {
        resigningCheck();
        isLoggedIn();
        if (params.length != 1) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }

        try {
            Integer gameID = server.createGame(params[0], authToken);
            gameIdMapping.put(clientGameIdCount, gameID);
            System.out.println("Game was created successfully, type list to get gameID");
            clientGameIdCount++;
        } catch (ResponseException e) {
            System.out.println(e.getMessage());
        }
    }

    public void listGames() {
        resigningCheck();
        isLoggedIn();

        try {
            List<GameData> gameDataList = server.listGames(authToken);
            if (gameDataList.isEmpty()) {
                System.out.println("There are currently no games in the database. Use create command to make new game.");
                return;
            }
            List<Integer> foundGameIds = new ArrayList<>();
            for (Integer key : gameIdMapping.keySet()) {
                for (GameData game : gameDataList) {
                    if (gameIdMapping.get(key) == game.getID()) {
                        System.out.println(showGameData(key, game));
                        foundGameIds.add(game.getID());
                        break;
                    }
                }
            }
            if (foundGameIds.size() != gameDataList.size()) {
                for (GameData game : gameDataList) {
                    if (!foundGameIds.contains(game.getID())) {
                        gameIdMapping.put(clientGameIdCount, game.getID());
                        System.out.println(showGameData(clientGameIdCount, game));
                        clientGameIdCount++;
                    }
                }
            }
            scannedGames = true;
            clientGameIdCount = gameDataList.size() + 1;
        } catch (ResponseException e) {
            System.out.println(e.getMessage());
        }
    }

    public void joinGame(String... params) {
        resigningCheck();
        isLoggedIn();
        if (!scannedGames) {
            throw new InvalidParameters("Must run list games before joining a game");
        }
        if (params.length != 2) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }
        int publicGameId;
        try {
            publicGameId = Integer.parseInt(params[0]);
        } catch (Exception e) {
            throw new InvalidParameters("Game ID must be a int, please try again");
        }
        Integer gameID = convertId(publicGameId);
        if (gameID == null) {
            throw new InvalidParameters("Could not find a game with that ID");
        }

        try {
            if (Objects.equals(params[1], "white")) {
                playerColor = "WHITE";
            } else if (Objects.equals(params[1], "black")) {
                playerColor = "BLACK";
            } else {
                throw new InvalidParameters("Invalid team color, please try again");
            }
            JoinGameData joinGameData = new JoinGameData(playerColor, gameID);
            server.joinGame(joinGameData, authToken);
            ws.connect(authToken, publicGameId, playerColor);
            gameState = GameState.IN_GAME;
            currentGameId = gameID;
        } catch (ResponseException e) {
            System.out.println(errorJsonToString(e.getMessage()));
            playerColor = null;
            gameState = GameState.LOGGED_IN;
            currentGameId = null;
        } catch (InvalidParameters e) {
            playerColor = null;
            gameState = GameState.LOGGED_IN;
            currentGameId = null;
            throw new InvalidParameters(e.getMessage());
        }
    }

    public void observeGame(String... params) {
        resigningCheck();
        isLoggedIn();
        if (!scannedGames) {
            throw new InvalidParameters("Must run list games before joining a game");
        }
        if (params.length != 1) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }

        int publicGameId;
        try {
            publicGameId = Integer.parseInt(params[0]);
        } catch (Exception e) {
            throw new InvalidParameters("Game ID must be a int, please try again");
        }
        Integer internalGameId = gameIdMapping.get(publicGameId);
        if (internalGameId == null) {
            throw new InvalidParameters("Invalid gameID selected");
        }

        try {
            List<GameData> gameDataList = server.listGames(authToken);
            for (GameData game : gameDataList) {
                if (internalGameId == game.getID()) {
                    System.out.println("Observing the following game:");
                    ws.observe(authToken, publicGameId, username);
                    gameState = GameState.OBSERVING;
                    currentGameId = internalGameId;
                    printGame(currentGameId);
                }
            }
        } catch (ResponseException e) {
            System.out.println(e.getMessage());
        }
    }

    public void leave() {
        resigningCheck();
        isInGame();
        System.out.println("Leaving Game");
        ws.leave(authToken, currentGameId, username);
        currentGameId = null;
        gameState = GameState.LOGGED_IN;
        playerColor = null;
        currentGameStatus = null;
    }

    public void redraw() {
        resigningCheck();
        isInGame();
        printGame(currentGameId);
    }

    public void makeMove(String... params) {
        resigningCheck();
        if (params.length != 2) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }
        ChessPosition startPos = getChessPosition(params[0]);
        ChessPosition endPos = getChessPosition(params[1]);
        if (startPos == null || endPos == null) {
            throw new InvalidParameters("Invalid move. Should be input in the format colrow, for example a1");
        }
        validMoves = (ArrayList<ChessMove>) getValidMoves(getGameData(currentGameId), startPos);
        ChessMove chessMove = null;
        if (getGameData(currentGameId).getGame().getBoard().getPiece(startPos) == null) {
            throw new InvalidParameters("Invalid move, there is no piece at that position");
        }
        int numOfValid = 0;
        ChessMove validMove = null;
        for (ChessMove move : validMoves) {
            if (move.getEndPosition().equals(endPos)) {
                chessMove = new ChessMove(move);
                numOfValid += 1;
                validMove = move;
            }
        }
        if (chessMove == null) {throw new InvalidParameters("The piece at " + params[0] + " can not move to " + params[1] + " please try again");}
        if (numOfValid > 1) {
            this.startPos = startPos;
            this.endPos = endPos;
            System.out.println("What piece would you like to promote to? (q, k, r, b)");
            gettingPromotion = true;
        } else {
            ws.move(currentGameId, authToken, validMove);
        }
    }
    public ChessMove getPromotion(String... params) {
        if (!gettingPromotion) {throw new InvalidParameters("Unknown command, please try again or type \\\"help\\\" for more option");}
        if (params.length != 1) {throw new InvalidParameters("Invalid number of arguments");}
        ChessPiece.PieceType promotion = null;
        switch (params[0]){
            case "q": promotion = ChessPiece.PieceType.QUEEN;
            case "k": promotion = ChessPiece.PieceType.KNIGHT;
            case "b": promotion = ChessPiece.PieceType.BISHOP;
            case "r": promotion = ChessPiece.PieceType.ROOK;
        }
        if (promotion == null) {
            throw new InvalidParameters("That is not a valid piece try again");
        }
        for (ChessMove move : validMoves) {
            if (move.getStartPosition().equals(startPos) && move.getEndPosition().equals(endPos) && move.getPromotionPiece().equals(promotion)) {
                ws.move(currentGameId, authToken, move);
                gettingPromotion = false;
                startPos = null;
                endPos = null;
                validMoves = null;
                break;
            }
        }
        throw new InvalidParameters("Could not find a piece");
    }
    public void resign() {
        isPlayingGame();
        System.out.println(formatMessage("Are you sure you want to resign? (yes/no)"));
        checkingResign = true;
    }
    public void resignTrue() {
        isPlayingGame();
        if (checkingResign == false) {
            throw new InvalidParameters("Invalid input. Are you sure you want to resign? (yes/no)");
        }
        ws.resign(authToken, currentGameId, username);
        checkingResign = false;
    }
    public void resignFalse() {
        isPlayingGame();
        if (checkingResign == false) {
            throw new InvalidParameters("Invalid input. Are you sure you want to resign? (yes/no)");
        }
        System.out.println(formatMessage("Continuing with normal gameplay"));
        checkingResign = false;
    }
    public void setGameOver(String gameStatus) {
        currentGameStatus = gameStatus;
    }
    public void showValidMoves(String... params) {
        resigningCheck();
        isInGame();
        if (params.length != 1) {
            throw new InvalidParameters("Incorrect number of parameters, type \"help\" for more information");
        }

        ChessPosition position = getChessPosition(params[0]);
        Collection<ChessMove> validMoves = getValidMoves(getGameData(currentGameId), position);
        printGame(currentGameId, validMoves);
    }
    public Collection<ChessMove> getValidMoves(GameData gameData, ChessPosition startPos) {
        ChessGame chessGame = gameData.getGame();
        return chessGame.validMoves(startPos);
    }
    public ChessPosition getChessPosition(String coordinate) {
        try {
            Integer col = colMappings.get(coordinate.charAt(0));
            int row = coordinate.charAt(1) - '0';
            ChessPosition chessPosition = new ChessPosition(row, col);
            if (!chessPosition.inBounds()) {
                return null;
            }
            return chessPosition;
        } catch (Exception e) {
            return null;
        }
    }
    public Integer convertId(Integer publicGameId) {return gameIdMapping.get(publicGameId);}
    public GameData getGameData(Integer internalGameId) {
        List<GameData> gameDataList = server.listGames(authToken);
        for (GameData game : gameDataList) {
            if (game.getID() == internalGameId) {
                return game;
            }
        }
        return null;
    }
    public void printGame(Integer gameId, Collection<ChessMove> validMoves) {
        List<GameData> gameDataList = server.listGames(authToken);
        GameData gameData = null;
        for (GameData game : gameDataList) {
            if (game.getID() == gameId) {
                gameData = game;
                break;
            }
        }
        if (validMoves != null) {System.out.println(new BoardOutput().displayBoard(playerColor, gameData, validMoves));
        } else {System.out.println(new BoardOutput().displayBoard(playerColor, gameData));}
    }
    public void printGame(Integer gameId) {printGame(gameId, null);}
    public void clear() {
        try {
            server.clearDatabase();
        } catch (ResponseException e) {
            System.out.println(e.getMessage());
        }
    }
    public String showGameData(Integer visibleID, GameData gameData) {
        String out = "";
        String whiteUser = gameData.getWhiteUsername();
        String blackUser = gameData.getBlackUsername();
        if (whiteUser == null) {whiteUser = "None";}
        if (blackUser == null) {blackUser = "None";}
        out += "Game ID: " + visibleID + "\nGame Name: " + gameData.getGameName() + "\n" +
                "\tWhite Player: " + whiteUser + "\n" + "\tBlack Player: " + blackUser + "\n";
        return out;
    }
    public void resigningCheck() {
        if (checkingResign) {throw new InvalidParameters("Invalid input. Are you sure you want to resign? (yes/no)");}
    }
    public void isLoggedIn() {
        if (gameState != GameState.LOGGED_IN) {throw new UnauthorizedException("You must be logged in to do that action");}
    }
    public void isLoggedOut() {
        if (gameState != GameState.LOGGED_OUT) {throw new UnauthorizedException("Action is not accessible while logged in.");}
    }
    public void isPlayingGame() {
        if (gameState != GameState.IN_GAME) {throw new UnauthorizedException("Action is only accessible while playing");}
    }
    public void isInGame() {
        if (gameState != GameState.IN_GAME && gameState != GameState.OBSERVING) {
            throw new UnauthorizedException("Action is only accessible while in game menu");}
    }
    public String formatMessage(String msg) {return defaultColors + msg;}
    public String errorJsonToString(String json) {
        Map<String, String> map  = new Gson().fromJson(json, Map.class);
        if (map.get("message") != null) {
            return map.get("message");
        } else {
            return json;
        }
    }
}
