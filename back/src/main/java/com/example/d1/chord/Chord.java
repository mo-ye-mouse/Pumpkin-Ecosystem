package com.example.d1.chord;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.Scanner;

/**
 * Chord 节点入口，支持创建新环或加入已有环。
 */
public class Chord {
    private static Node m_node;
    private static InetSocketAddress m_contact;
    private static Helper m_helper;

    public static void main(String[] args) {
        m_helper = new Helper();
        String local_ip = null;
        try {
            local_ip = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e1) {
            e1.printStackTrace();
        }
        m_node = new Node(Helper.createSocketAddress(local_ip + ":" + args[0]));

        if (args.length == 1) {
            m_contact = m_node.getAddress();
        } else if (args.length == 3) {
            m_contact = Helper.createSocketAddress(args[1] + ":" + args[2]);
            if (m_contact == null) {
                System.out.println("Cannot find address. Now exit.");
                return;
            }
        } else {
            System.out.println("Wrong input. Now exit.");
            System.exit(0);
        }

        boolean successful_join = m_node.join(m_contact);
        if (!successful_join) {
            System.out.println("Cannot connect. Now exit.");
            System.exit(0);
        }

        System.out.println("Joining the Chord ring.");
        System.out.println("Local IP: " + local_ip);
        m_node.printNeighbors();

        Scanner userinput = new Scanner(System.in);
        while (true) {
            System.out.println("\nType \"info\" or \"quit\": ");
            String command = userinput.next();
            if (command.startsWith("quit")) {
                m_node.stopAllThreads();
                System.out.println("Leaving the ring...");
                System.exit(0);
            } else if (command.startsWith("info")) {
                m_node.printDataStructure();
            }
        }
    }
}
