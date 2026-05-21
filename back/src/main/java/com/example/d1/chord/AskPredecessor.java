package com.example.d1.chord;

import java.net.InetSocketAddress;

public class AskPredecessor extends Thread {
    private Node local;
    private boolean alive;
    public AskPredecessor(Node _local) { local = _local; alive = true; }

    @Override
    public void run() {
        while (alive) {
            InetSocketAddress pre = local.getPredecessor();
            if (pre != null) {
                String resp = Helper.sendRequest(pre, "KEEP");
                if (resp == null || !resp.equals("ALIVE")) local.clearPredecessor();
            }
            try { Thread.sleep(500); } catch (InterruptedException e) {}
        }
    }
    public void toDie() { alive = false; }
}
