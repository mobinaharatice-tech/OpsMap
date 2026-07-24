package com.opsmap.server;

import com.opsmap.common.Message;
import com.opsmap.models.DrawingData;
import com.opsmap.models.User;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private static final int PORT = 5555;
    private static Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private static Map<String, User> onlineUsers = new ConcurrentHashMap<>(); // Track users with roles

    public static void main(String[] args) {
        System.out.println("Server starting on port " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = serverSocket.accept();
                ClientHandler client = new ClientHandler(socket);
                client.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static class ClientHandler extends Thread {
        private Socket socket;
        private ObjectOutputStream out;
        private ObjectInputStream in;
        private String username;
        private String userRole;

        public ClientHandler(Socket socket) {
            this.socket = socket;
            try {
                socket.setKeepAlive(true);
                socket.setTcpNoDelay(true);
            } catch (SocketException e) {
                e.printStackTrace();
            }
        }

        public void run() {
            try {
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                System.out.println("New client connected: " + socket.getInetAddress());

                while (true) {
                    Object obj = in.readObject();
                    if (obj instanceof Message) {
                        Message msg = (Message) obj;
                        handleMessage(msg);
                    }
                }
            } catch (Exception e) {
                System.out.println("Client disconnected: " + (username != null ? username : "Unknown"));
                if (username != null) {
                    clients.remove(username);
                    onlineUsers.remove(username);
                    broadcastUserList();
                }
            }
        }

        private void handleMessage(Message msg) {
            System.out.println("Server received: " + msg.getType() + " from " + username);

            switch (msg.getType()) {
                case "LOGIN":
                    if (msg.getData() instanceof User) {
                        User user = (User) msg.getData();
                        username = user.getUsername();
                        userRole = user.getRole();
                        user.setOnline(true);

                        clients.put(username, this);
                        onlineUsers.put(username, user);

                        System.out.println("User logged in: " + username + " (" + userRole + ")");
                    } else {
                        username = (String) msg.getData();
                        userRole = "Team Member"; // Default role

                        User user = new User(username, userRole, true);
                        clients.put(username, this);
                        onlineUsers.put(username, user);

                        System.out.println("User logged in: " + username + " (Team Member - default)");
                    }
                    broadcastUserList();
                    break;

                case "DRAWING":
                    DrawingData drawing = (DrawingData) msg.getData();
                    System.out.println("Drawing from " + drawing.getUsername() + ": " + drawing.getType());
                    broadcastDrawing(drawing);
                    break;

                case "MOUSE_POS":
                    Object[] pos = (Object[]) msg.getData();
                    broadcastMousePosition(pos);
                    break;

                default:
                    System.out.println("Unknown message type: " + msg.getType());
            }
        }

        private void broadcastDrawing(DrawingData drawing) {
            Message msg = new Message("DRAWING_BROADCAST", drawing);
            broadcastToAll(msg);
        }

        private void broadcastMousePosition(Object[] pos) {
            Message msg = new Message("MOUSE_BROADCAST", pos);
            broadcastToAllExceptSelf(msg);
        }

        private void broadcastUserList() {
            // Send list of User objects instead of just strings
            List<User> userList = new ArrayList<>(onlineUsers.values());
            Message msg = new Message("USER_LIST", userList);
            broadcastToAll(msg);
            System.out.println("Broadcasting user list: " + userList.size() + " users");
        }

        private void broadcastToAll(Message msg) {
            for (ClientHandler client : clients.values()) {
                try {
                    client.out.writeObject(msg);
                    client.out.flush();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        private void broadcastToAllExceptSelf(Message msg) {
            for (ClientHandler client : clients.values()) {
                if (client != this) {
                    try {
                        client.out.writeObject(msg);
                        client.out.flush();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}