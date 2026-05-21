package com.example.d1.chord;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Talker 线程：处理 Chord 协议请求，包括文件存储/读取。
 */
public class Talker implements Runnable {
    Socket talkSocket;
    private Node local;

    public Talker(Socket _talkSocket, Node _local) { talkSocket = _talkSocket; local = _local; }

    public void run() {
        try {
            InputStream input = talkSocket.getInputStream();
            String request = Helper.inputStreamToString(input);
            String response = processRequest(request);
            if (response != null) {
                OutputStream output = talkSocket.getOutputStream();
                output.write(response.getBytes());
            }
            input.close();
        } catch (IOException e) {
            throw new RuntimeException("Talk error", e);
        }
    }

    private String processRequest(String request) {
        InetSocketAddress result;
        if (request == null) return null;

        // Chord 协议命令
        if (request.startsWith("CLOSEST_")) {
            long id = Long.parseLong(request.split("_")[1]);
            result = local.closest_preceding_finger(id);
            return "MYCLOSEST_" + result.getAddress().toString().substring(1) + ":" + result.getPort();
        } else if (request.startsWith("YOURSUCC")) {
            result = local.getSuccessor();
            return result != null ? "MYSUCC_" + addrStr(result) : "NOTHING";
        } else if (request.startsWith("YOURPRE")) {
            result = local.getPredecessor();
            return result != null ? "MYPRE_" + addrStr(result) : "NOTHING";
        } else if (request.startsWith("FINDSUCC_")) {
            long id = Long.parseLong(request.split("_")[1]);
            result = local.find_successor(id);
            return "FOUNDSUCC_" + addrStr(result);
        } else if (request.startsWith("IAMPRE_")) {
            local.notified(Helper.createSocketAddress(request.split("_")[1]));
            return "NOTIFIED";
        } else if (request.startsWith("KEEP")) {
            return "ALIVE";
        }

        // 文件存储协议
        if (request.startsWith("STOREFILE_")) {
            // 格式: STOREFILE_fileId_fileSize\nfileData
            String[] parts = request.split("_", 3);
            if (parts.length >= 3) {
                String fileId = parts[1];
                String[] sizeAndData = parts[2].split("\n", 2);
                int size = Integer.parseInt(sizeAndData[0]);
                byte[] data = sizeAndData.length > 1 ? sizeAndData[1].getBytes() : new byte[0];
                // 存储到本地文件系统
                File dir = new File("chord_storage");
                if (!dir.exists()) dir.mkdirs();
                try {
                    FileOutputStream fos = new FileOutputStream(new File(dir, fileId));
                    fos.write(data, 0, Math.min(data.length, size));
                    fos.close();
                    return "STORED_" + fileId;
                } catch (IOException e) { return "STORE_FAIL"; }
            }
        } else if (request.startsWith("GETFILE_")) {
            String fileId = request.split("_")[1];
            File f = new File("chord_storage/" + fileId);
            if (f.exists()) return "FILESIZE_" + f.length();
            return "NOTFOUND";
        } else if (request.startsWith("SENDFILE_")) {
            String fileId = request.split("_")[1];
            File f = new File("chord_storage/" + fileId);
            if (f.exists()) {
                try {
                    FileInputStream fis = new FileInputStream(f);
                    OutputStream os = talkSocket.getOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = fis.read(buf)) >= 0) os.write(buf, 0, n);
                    fis.close();
                    os.flush();
                } catch (IOException e) {}
            }
            return null; // 数据已直接写入 socket
        }

        return null;
    }

    private String addrStr(InetSocketAddress addr) {
        return addr.getAddress().toString().replace("/", "") + ":" + addr.getPort();
    }
}
