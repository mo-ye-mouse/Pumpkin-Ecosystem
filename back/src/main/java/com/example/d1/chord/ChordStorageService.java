package com.example.d1.chord;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Chord 分布式存储服务。
 * 启动一个 Chord 节点，将文件通过一致性哈希分布到环上各节点。
 */
@Service
public class ChordStorageService {

    @Value("${chord.port:0}")
    private int chordPort;

    @Value("${chord.contact:}")
    private String contactNode;

    private Node node;
    private final String storageDir = "chord_storage";
    private boolean distributedMode = false;

    @PostConstruct
    public void init() {
        if (chordPort <= 0) {
            // 未配置 chord 端口，使用随机端口
            chordPort = 10000 + new Random().nextInt(50000);
        }
        try {
            String localIp = InetAddress.getLocalHost().getHostAddress();
            InetSocketAddress localAddr = Helper.createSocketAddress(localIp + ":" + chordPort);
            node = new Node(localAddr);
            // 确保存储目录存在
            new File(storageDir).mkdirs();

            if (contactNode != null && !contactNode.isEmpty()) {
                // 加入已有 Chord 环
                InetSocketAddress contact = Helper.createSocketAddress(contactNode);
                if (contact != null) {
                    boolean joined = node.join(contact);
                    if (joined) {
                        distributedMode = true;
                        System.out.println("[Chord] Joined ring via " + contactNode + ", listening on " + chordPort);
                    }
                }
            }
            if (!distributedMode) {
                // 创建新环（自己就是第一个节点）
                node.join(node.getAddress());
                distributedMode = true;
                System.out.println("[Chord] Created new ring, listening on " + chordPort);
            }
        } catch (Exception e) {
            System.err.println("[Chord] Init error: " + e.getMessage());
        }
    }

    @PreDestroy
    public void shutdown() {
        if (node != null) node.stopAllThreads();
    }

    /** 当前节点地址 */
    public InetSocketAddress getLocalAddress() { return node != null ? node.getAddress() : null; }

    /** 分布式模式是否启用 */
    public boolean isDistributedMode() { return distributedMode; }

    /** 获取 Chord 环状态信息 */
    public Map<String, Object> getRingStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        if (node == null) return status;
        status.put("localAddress", node.getAddress().toString());
        status.put("localId", Helper.longTo8DigitHex(node.getId()));
        status.put("localPosition", Helper.hexIdAndPosition(node.getAddress()));
        if (node.getPredecessor() != null) {
            status.put("predecessor", node.getPredecessor().toString());
            status.put("predecessorId", Helper.hexIdAndPosition(node.getPredecessor()));
        }
        if (node.getSuccessor() != null) {
            status.put("successor", node.getSuccessor().toString());
            status.put("successorId", Helper.hexIdAndPosition(node.getSuccessor()));
        }
        status.put("port", chordPort);
        status.put("distributedMode", distributedMode);
        return status;
    }

    /**
     * 通过 Chord 环查找文件所在节点。
     * 如果 fileId 的哈希落在当前节点管辖范围，返回当前节点地址；
     * 否则返回负责任节点地址。
     */
    public InetSocketAddress locateFile(String fileId) {
        if (node == null) return null;
        long hash = Helper.hashString(fileId);
        InetSocketAddress responsible = node.find_successor(hash);
        return responsible;
    }

    /** 判断文件是否应由本地节点存储 */
    public boolean shouldStoreLocally(String fileId) {
        InetSocketAddress responsible = locateFile(fileId);
        return responsible != null && responsible.equals(node.getAddress());
    }

    /**
     * 存储文件到分布式系统。
     * 如果应由本地存储，直接存本地；
     * 否则发送到负责任节点。
     */
    public boolean storeFile(String fileId, byte[] data) {
        InetSocketAddress target = locateFile(fileId);
        if (target == null) return false;
        if (target.equals(node.getAddress())) {
            return storeLocal(fileId, data);
        } else {
            return Helper.storeFile(target, fileId, data);
        }
    }

    /**
     * 从分布式系统读取文件。
     */
    public byte[] readFile(String fileId) {
        InetSocketAddress target = locateFile(fileId);
        if (target == null) return null;
        if (target.equals(node.getAddress())) {
            return readLocal(fileId);
        } else {
            return Helper.getFile(target, fileId);
        }
    }

    /** 本地文件存储 */
    private boolean storeLocal(String fileId, byte[] data) {
        try {
            Files.write(Path.of(storageDir, fileId), data);
            return true;
        } catch (IOException e) {
            System.err.println("[Chord] Store local error: " + e.getMessage());
            return false;
        }
    }

    /** 本地文件读取 */
    private byte[] readLocal(String fileId) {
        try {
            File f = new File(storageDir, fileId);
            if (f.exists()) return Files.readAllBytes(f.toPath());
        } catch (IOException e) {
            System.err.println("[Chord] Read local error: " + e.getMessage());
        }
        return null;
    }

    /** 获取本地存储文件列表 */
    public List<String> listLocalFiles() {
        File dir = new File(storageDir);
        File[] files = dir.listFiles();
        if (files == null) return List.of();
        return Arrays.stream(files).map(File::getName).toList();
    }
}
