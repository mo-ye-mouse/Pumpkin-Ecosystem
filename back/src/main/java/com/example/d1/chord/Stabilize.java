package com.example.d1.chord;

import java.net.InetSocketAddress;

public class Stabilize extends Thread {
    private Node local;
    private boolean alive;
    public Stabilize(Node _local) { local = _local; alive = true; }

    @Override
    public void run() {
        while (alive) {
            InetSocketAddress successor = local.getSuccessor();
            if (successor == null || successor.equals(local.getAddress())) local.updateFingers(-3, null);
            successor = local.getSuccessor();
            if (successor != null && !successor.equals(local.getAddress())) {
                InetSocketAddress x = Helper.requestAddress(successor, "YOURPRE");
                if (x == null) local.updateFingers(-1, null);
                else if (!x.equals(successor)) {
                    long sid = Helper.computeRelativeId(Helper.hashSocketAddress(successor), Helper.hashSocketAddress(local.getAddress()));
                    long xid = Helper.computeRelativeId(Helper.hashSocketAddress(x), Helper.hashSocketAddress(local.getAddress()));
                    if (xid > 0 && xid < sid) local.updateFingers(1, x);
                } else local.notify(successor);
            }
            try { Thread.sleep(60); } catch (InterruptedException e) {}
        }
    }
    public void toDie() { alive = false; }
}
