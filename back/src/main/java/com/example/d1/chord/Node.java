package com.example.d1.chord;

import java.net.InetSocketAddress;
import java.util.HashMap;

public class Node {
    private long localId;
    private InetSocketAddress localAddress;
    private InetSocketAddress predecessor;
    private HashMap<Integer, InetSocketAddress> finger;
    private Listener listener;
    private Stabilize stabilize;
    private FixFingers fix_fingers;
    private AskPredecessor ask_predecessor;

    public Node(InetSocketAddress address) {
        localAddress = address;
        localId = Helper.hashSocketAddress(localAddress);
        finger = new HashMap<>();
        for (int i = 1; i <= 32; i++) updateIthFinger(i, null);
        predecessor = null;
        listener = new Listener(this);
        stabilize = new Stabilize(this);
        fix_fingers = new FixFingers(this);
        ask_predecessor = new AskPredecessor(this);
    }

    public boolean join(InetSocketAddress contact) {
        if (contact != null && !contact.equals(localAddress)) {
            InetSocketAddress successor = Helper.requestAddress(contact, "FINDSUCC_" + localId);
            if (successor == null) { System.out.println("Cannot find node."); return false; }
            updateIthFinger(1, successor);
        }
        listener.start();
        stabilize.start();
        fix_fingers.start();
        ask_predecessor.start();
        return true;
    }

    public String notify(InetSocketAddress successor) {
        if (successor != null && !successor.equals(localAddress))
            return Helper.sendRequest(successor, "IAMPRE_" + localAddress.getAddress().toString() + ":" + localAddress.getPort());
        else return null;
    }

    public void notified(InetSocketAddress newpre) {
        if (predecessor == null || predecessor.equals(localAddress)) { this.setPredecessor(newpre); }
        else {
            long oldpre_id = Helper.hashSocketAddress(predecessor);
            long local_relative_id = Helper.computeRelativeId(localId, oldpre_id);
            long newpre_relative_id = Helper.computeRelativeId(Helper.hashSocketAddress(newpre), oldpre_id);
            if (newpre_relative_id > 0 && newpre_relative_id < local_relative_id) this.setPredecessor(newpre);
        }
    }

    public InetSocketAddress find_successor(long id) {
        InetSocketAddress ret = this.getSuccessor();
        InetSocketAddress pre = find_predecessor(id);
        if (!pre.equals(localAddress)) ret = Helper.requestAddress(pre, "YOURSUCC");
        if (ret == null) ret = localAddress;
        return ret;
    }

    private InetSocketAddress find_predecessor(long findid) {
        InetSocketAddress n = this.localAddress;
        InetSocketAddress n_successor = this.getSuccessor();
        InetSocketAddress most_recently_alive = this.localAddress;
        long n_successor_relative_id = 0;
        if (n_successor != null)
            n_successor_relative_id = Helper.computeRelativeId(Helper.hashSocketAddress(n_successor), Helper.hashSocketAddress(n));
        long findid_relative_id = Helper.computeRelativeId(findid, Helper.hashSocketAddress(n));
        while (!(findid_relative_id > 0 && findid_relative_id <= n_successor_relative_id)) {
            InetSocketAddress pre_n = n;
            if (n.equals(this.localAddress)) n = this.closest_preceding_finger(findid);
            else {
                InetSocketAddress result = Helper.requestAddress(n, "CLOSEST_" + findid);
                if (result == null) { n = most_recently_alive; n_successor = Helper.requestAddress(n, "YOURSUCC"); if (n_successor == null) return localAddress; continue; }
                else if (result.equals(n)) return result;
                else { most_recently_alive = n; n_successor = Helper.requestAddress(result, "YOURSUCC"); if (n_successor != null) n = result; else n_successor = Helper.requestAddress(n, "YOURSUCC"); }
                n_successor_relative_id = Helper.computeRelativeId(Helper.hashSocketAddress(n_successor), Helper.hashSocketAddress(n));
                findid_relative_id = Helper.computeRelativeId(findid, Helper.hashSocketAddress(n));
            }
            if (pre_n.equals(n)) break;
        }
        return n;
    }

    public InetSocketAddress closest_preceding_finger(long findid) {
        long findid_relative = Helper.computeRelativeId(findid, localId);
        for (int i = 32; i > 0; i--) {
            InetSocketAddress ith_finger = finger.get(i);
            if (ith_finger == null) continue;
            long ith_finger_relative_id = Helper.computeRelativeId(Helper.hashSocketAddress(ith_finger), localId);
            if (ith_finger_relative_id > 0 && ith_finger_relative_id < findid_relative) {
                String response = Helper.sendRequest(ith_finger, "KEEP");
                if (response != null && response.equals("ALIVE")) return ith_finger;
                else updateFingers(-2, ith_finger);
            }
        }
        return localAddress;
    }

    public synchronized void updateFingers(int i, InetSocketAddress value) {
        if (i > 0 && i <= 32) updateIthFinger(i, value);
        else if (i == -1) deleteSuccessor();
        else if (i == -2) deleteCertainFinger(value);
        else if (i == -3) fillSuccessor();
    }

    private void updateIthFinger(int i, InetSocketAddress value) {
        finger.put(i, value);
        if (i == 1 && value != null && !value.equals(localAddress)) notify(value);
    }

    private void deleteSuccessor() {
        InetSocketAddress successor = getSuccessor();
        if (successor == null) return;
        int i = 32;
        for (i = 32; i > 0; i--) { InetSocketAddress f = finger.get(i); if (f != null && f.equals(successor)) break; }
        for (int j = i; j >= 1; j--) updateIthFinger(j, null);
        if (predecessor != null && predecessor.equals(successor)) setPredecessor(null);
        fillSuccessor();
        successor = getSuccessor();
        if ((successor == null || successor.equals(successor)) && predecessor != null && !predecessor.equals(localAddress)) {
            InetSocketAddress p = predecessor;
            while (true) {
                InetSocketAddress p_pre = Helper.requestAddress(p, "YOURPRE");
                if (p_pre == null) break;
                if (p_pre.equals(p) || p_pre.equals(localAddress) || p_pre.equals(successor)) break;
                else p = p_pre;
            }
            updateIthFinger(1, p);
        }
    }

    private void deleteCertainFinger(InetSocketAddress f) {
        for (int i = 32; i > 0; i--) { InetSocketAddress f2 = finger.get(i); if (f2 != null && f2.equals(f)) finger.put(i, null); }
    }

    private void fillSuccessor() {
        InetSocketAddress successor = this.getSuccessor();
        if (successor == null || successor.equals(localAddress)) {
            for (int i = 2; i <= 32; i++) {
                InetSocketAddress f = finger.get(i);
                if (f != null && !f.equals(localAddress)) { for (int j = i - 1; j >= 1; j--) updateIthFinger(j, f); break; }
            }
        }
        successor = getSuccessor();
        if ((successor == null || successor.equals(localAddress)) && predecessor != null && !predecessor.equals(localAddress)) updateIthFinger(1, predecessor);
    }

    public void clearPredecessor() { setPredecessor(null); }

    private synchronized void setPredecessor(InetSocketAddress pre) { predecessor = pre; }

    public long getId() { return localId; }
    public InetSocketAddress getAddress() { return localAddress; }
    public InetSocketAddress getPredecessor() { return predecessor; }
    public InetSocketAddress getSuccessor() { if (finger != null && finger.size() > 0) return finger.get(1); return null; }

    public void printNeighbors() {
        System.out.println("Listening on port " + localAddress.getPort() + ". Position: " + Helper.hexIdAndPosition(localAddress));
        InetSocketAddress succ = finger.get(1);
        if ((predecessor == null || predecessor.equals(localAddress)) && (succ == null || succ.equals(localAddress)))
            System.out.println("Your predecessor & successor is yourself.");
        else {
            if (predecessor != null) System.out.println("Predecessor: " + predecessor + " " + Helper.hexIdAndPosition(predecessor));
            if (succ != null) System.out.println("Successor: " + succ + " " + Helper.hexIdAndPosition(succ));
        }
    }

    public void printDataStructure() {
        System.out.println("\n===== LOCAL: " + localAddress + " " + Helper.hexIdAndPosition(localAddress) + " =====");
        if (predecessor != null) System.out.println("PREDECESSOR: " + predecessor + " " + Helper.hexIdAndPosition(predecessor));
        else System.out.println("PREDECESSOR: NULL");
        System.out.println("FINGER TABLE:");
        for (int i = 1; i <= 32; i++) {
            long start = Helper.ithStart(Helper.hashSocketAddress(localAddress), i);
            InetSocketAddress f = finger.get(i);
            System.out.println(i + "\t" + Helper.longTo8DigitHex(start) + "\t" + (f != null ? f + " " + Helper.hexIdAndPosition(f) : "NULL"));
        }
    }

    public void stopAllThreads() {
        if (listener != null) listener.toDie();
        if (fix_fingers != null) fix_fingers.toDie();
        if (stabilize != null) stabilize.toDie();
        if (ask_predecessor != null) ask_predecessor.toDie();
    }
}
