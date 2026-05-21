package com.example.d1.chord;

import java.util.Random;

public class FixFingers extends Thread {
    private Node local;
    Random random;
    boolean alive;
    public FixFingers(Node node) { local = node; alive = true; random = new Random(); }

    @Override
    public void run() {
        while (alive) {
            int i = random.nextInt(31) + 2;
            local.updateFingers(i, local.find_successor(Helper.ithStart(local.getId(), i)));
            try { Thread.sleep(500); } catch (InterruptedException e) {}
        }
    }
    public void toDie() { alive = false; }
}
