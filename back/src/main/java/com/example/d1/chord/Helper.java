package com.example.d1.chord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;

/**
 * Chord 辅助类：哈希、网络通信、地址解析
 */
public class Helper {
    private static HashMap<Integer, Long> powerOfTwo = null;

    public Helper() {
        powerOfTwo = new HashMap<>();
        long base = 1;
        for (int i = 0; i <= 32; i++) {
            powerOfTwo.put(i, base);
            base *= 2;
        }
    }

    public static long hashSocketAddress(InetSocketAddress addr) {
        int i = addr.hashCode();
        return hashHashCode(i);
    }

    public static long hashString(String s) {
        int i = s.hashCode();
        return hashHashCode(i);
    }

    private static long hashHashCode(int i) {
        byte[] hashbytes = new byte[4];
        hashbytes[0] = (byte) (i >> 24);
        hashbytes[1] = (byte) (i >> 16);
        hashbytes[2] = (byte) (i >> 8);
        hashbytes[3] = (byte) (i);
        MessageDigest md = null;
        try {
            md = MessageDigest.getInstance("SHA-1");
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        if (md != null) {
            md.reset();
            md.update(hashbytes);
            byte[] result = md.digest();
            byte[] compressed = new byte[4];
            for (int j = 0; j < 4; j++) {
                byte temp = result[j];
                for (int k = 1; k < 5; k++) temp = (byte) (temp ^ result[j + k]);
                compressed[j] = temp;
            }
            long ret = (compressed[0] & 0xFF) << 24 | (compressed[1] & 0xFF) << 16 | (compressed[2] & 0xFF) << 8 | (compressed[3] & 0xFF);
            ret = ret & 0xFFFFFFFFl;
            return ret;
        }
        return 0;
    }

    public static long computeRelativeId(long universal, long local) {
        long ret = universal - local;
        if (ret < 0) ret += powerOfTwo.get(32);
        return ret;
    }

    public static String hexIdAndPosition(InetSocketAddress addr) {
        long hash = hashSocketAddress(addr);
        return (longTo8DigitHex(hash) + " (" + hash * 100 / Helper.getPowerOfTwo(32) + "%)");
    }

    public static String longTo8DigitHex(long l) {
        String hex = Long.toHexString(l);
        int lack = 8 - hex.length();
        StringBuilder sb = new StringBuilder();
        for (int i = lack; i > 0; i--) sb.append("0");
        sb.append(hex);
        return sb.toString();
    }

    public static long ithStart(long nodeid, int i) {
        return (nodeid + powerOfTwo.get(i - 1)) % powerOfTwo.get(32);
    }

    public static long getPowerOfTwo(int k) {
        return powerOfTwo.get(k);
    }

    public static InetSocketAddress requestAddress(InetSocketAddress server, String req) {
        if (server == null || req == null) return null;
        String response = sendRequest(server, req);
        if (response == null) return null;
        else if (response.startsWith("NOTHING")) return server;
        else return Helper.createSocketAddress(response.split("_")[1]);
    }

    public static String sendRequest(InetSocketAddress server, String req) {
        if (server == null || req == null) return null;
        Socket talkSocket = null;
        try {
            talkSocket = new Socket(server.getAddress(), server.getPort());
            PrintStream output = new PrintStream(talkSocket.getOutputStream());
            output.println(req);
        } catch (IOException e) {
            return null;
        }
        try { Thread.sleep(60); } catch (InterruptedException e) { e.printStackTrace(); }
        InputStream input = null;
        try { input = talkSocket.getInputStream(); } catch (IOException e) { return null; }
        String response = Helper.inputStreamToString(input);
        try { talkSocket.close(); } catch (IOException e) { throw new RuntimeException("Cannot close socket", e); }
        return response;
    }

    public static InetSocketAddress createSocketAddress(String addr) {
        if (addr == null) return null;
        String[] splitted = addr.split(":");
        if (splitted.length >= 2) {
            String ip = splitted[0];
            if (ip.startsWith("/")) ip = ip.substring(1);
            InetAddress m_ip = null;
            try { m_ip = InetAddress.getByName(ip); } catch (UnknownHostException e) { return null; }
            int m_port = Integer.parseInt(splitted[1]);
            return new InetSocketAddress(m_ip, m_port);
        }
        return null;
    }

    public static String inputStreamToString(InputStream in) {
        if (in == null) return null;
        BufferedReader reader = new BufferedReader(new InputStreamReader(in));
        try { return reader.readLine(); } catch (IOException e) { return null; }
    }

    /** 发送文件存储请求 */
    public static boolean storeFile(InetSocketAddress node, String fileId, byte[] data) {
        String resp = sendRequest(node, "STOREFILE_" + fileId + "_" + data.length + "\n" + new String(data));
        return resp != null && resp.startsWith("STORED");
    }

    /** 请求文件数据 */
    public static byte[] getFile(InetSocketAddress node, String fileId) {
        // 先通知节点准备发送文件
        String meta = sendRequest(node, "GETFILE_" + fileId);
        if (meta == null || !meta.startsWith("FILESIZE_")) return null;
        int size = Integer.parseInt(meta.split("_")[1]);
        if (size <= 0) return null;
        // 建立新连接读取文件数据
        try {
            Socket s = new Socket(node.getAddress(), node.getPort());
            PrintStream out = new PrintStream(s.getOutputStream());
            out.println("SENDFILE_" + fileId);
            InputStream in = s.getInputStream();
            byte[] buf = new byte[size];
            int read = 0;
            while (read < size) {
                int r = in.read(buf, read, size - read);
                if (r < 0) break;
                read += r;
            }
            s.close();
            return buf;
        } catch (IOException e) {
            return null;
        }
    }
}
