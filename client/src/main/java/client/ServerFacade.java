package client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import model.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ServerFacade {
    private final String serverUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    public ServerFacade(String url) {
        serverUrl = url;
    }

    public void clearDatabase() throws ResponseException {
        var request = buildRequest("DELETE", "/db", null, null);
        sendRequest(request);
    }

    public AuthData registerUser(UserData userData) throws ResponseException {
        var request = buildRequest("POST", "/user", userData, null);
        var response = sendRequest(request);
        return handleResponse(response, AuthData.class);
    }

    public void logoutUser(String authToken) throws ResponseException {
        var request = buildRequest("DELETE", "/session", null, authToken);
        sendRequest(request);
    }

    public AuthData loginUser(LoginData loginData) {
        var request = buildRequest("POST", "/session", loginData, null);
        var response = sendRequest(request);
        return handleResponse(response, AuthData.class);
    }

    public int createGame(String gameName, String authToken) {
        Map<String, String> data = Map.of("gameName", gameName);
        var request = buildRequest("POST", "/game", data, authToken);
        var response = sendRequest(request);
        Number gameID = (Number) handleResponse(response, Map.class).get("gameID");
        return gameID.intValue();
    }

    public List<GameData> listGames(String authToken) {
        var request = buildRequest("GET", "/game", null, authToken);
        var response = sendRequest(request);
        ListGamesResponse reply = handleResponse(response, ListGamesResponse.class);
        return reply.games;
    }

    public void joinGame(JoinGameData joinGameData, String authToken) {
        var request = buildRequest("PUT", "/game", joinGameData, authToken);
        var response = sendRequest(request);
        handleResponse(response, null);
    }

    public void leaveGame(JoinGameData joinGameData, String authToken) {
        var request = buildRequest("DELETE", "/game", joinGameData, authToken);
        var response = sendRequest(request);
        handleResponse(response, null);
    }

    private static class ListGamesResponse {
        List<GameData> games;
    }

    private HttpRequest buildRequest(String method, String path, Object body, String authToken) {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if (authToken != null) {
            request.header("authorization", authToken);
        }
        if (body != null) {
            request.setHeader("Content-Type", "application/json");
        }
        return request.build();
    }

    private BodyPublisher makeRequestBody(Object request) {
        if (request != null) {
            return BodyPublishers.ofString(new Gson().toJson(request));
        } else {
            return BodyPublishers.noBody();
        }
    }

    private HttpResponse<String> sendRequest(HttpRequest request) {
        try {
            return client.send(request, BodyHandlers.ofString());
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    private <T> T handleResponse(HttpResponse<String> response, Class<T> responseClass) {
        if (response == null) {
            throw new ServerConnectionException("Did not get a response from the server");
        }

        var status = response.statusCode();
        if (status == 200) {
            if (responseClass != null) {
                return new Gson().fromJson(response.body(), responseClass);
            }
            return null;
        } else {
            var body = response.body();
            if (body != null) {
                throw new ResponseException(body);
            }
            throw new ResponseException("No body sent in response");
        }


    }
}
