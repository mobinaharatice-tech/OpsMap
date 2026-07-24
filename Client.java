package com.opsmap.client;

import com.opsmap.common.Message;
import java.io.*;
import java.net.*;

public class Client {
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private boolean connected = false;

    public boolean connect(String host, int port) {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 5000);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            socket.setKeepAlive(true);
            socket.setTcpNoDelay(true);
            connected = true;
            System.out.println("Connected to server");
            return true;
        } catch (IOException e) {
            System.out.println("Connection failed: " + e.getMessage());
            return false;
        }
    }

    public void sendMessage(Message message) {
        if (!connected || out == null) {
            System.out.println("Not connected to server");
            return;
        }
        try {
            out.writeObject(message);
            out.flush();
            System.out.println("Sent: " + message.getType());
        } catch (IOException e) {
            System.out.println("Error sending message: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Message receiveMessage() {
        if (!connected || in == null) {
            return null;
        }
        try {
            Object obj = in.readObject();
            if (obj instanceof Message) {
                Message msg = (Message) obj;
                System.out.println("Received: " + msg.getType());
                return msg;
            }
        } catch (ClassNotFoundException e) {
            System.out.println("Class not found: " + e.getMessage());
        } catch (EOFException e) {
            System.out.println("Server closed connection");
            connected = false;
        } catch (IOException e) {
            System.out.println("Error receiving message: " + e.getMessage());
            connected = false;
        }
        return null;
    }

    public boolean isConnected() {
        return connected;
    }

    public void disconnect() {
        try {
            if (socket != null) socket.close();
            connected = false;
            System.out.println("Disconnected from server");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}