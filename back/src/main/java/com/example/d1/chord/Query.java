package com.example.d1.chord;

import java.net.InetSocketAddress;

/**
 * Query 工具类：向 Chord 环查询键的负责任节点
 */
public class Query {
    public static InetSocketAddress lookup(InetSocketAddress node, String key) {
        long hash = Helper.hashString(key);
        return Helper.requestAddress(node, "FINDSUCC_" + hash);
    }

    public static InetSocketAddress lookupById(InetSocketAddress node, long id) {
        return Helper.requestAddress(node, "FINDSUCC_" + id);
    }
}
