package com.example.d1.chord;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Listener extends Thread {
    private Node local;
    private ServerSocket serverSocket;
    private boolean alive;

    public Listener(Node n) {
        local = n;
        alive = true;
        try { serverSocket = new ServerSocket(local.getAddress().getPort()); }
        catch (IOException e) { throw new RuntimeException("Cannot open port " + local.getAddress().getPort(), e); }
    }

    @Override
    public void run() {
        while (alive) {
            try { Socket s = serverSocket.accept(); new Thread(new Talker(s, local)).start(); }
            catch (IOException e) { if (alive) throw new RuntimeException("Accept error", e); }
        }
    }

    public void toDie() { alive = false; try { serverSocket.close(); } catch (IOException e) {} }
}
