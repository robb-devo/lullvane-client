package com.lullvane.client.gametest;

import net.minecraft.SharedConstants;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Answers status requests with a player count and never gets any further with a login, so that "Connecting" stays. */
public final class FakeServer {
    private static final int STATUS_REQUEST = 0;
    private static final int PING = 1;
    private static final int NEXT_STATE_STATUS = 1;

    private static ServerSocket socket;

    private FakeServer() {
    }

    static void start() throws IOException {
        socket = new ServerSocket(0, 0, InetAddress.getLoopbackAddress());
        Thread.ofVirtual().start(FakeServer::acceptClients);
    }

    private static void acceptClients() {
        try {
            while (true) {
                Socket client = socket.accept();
                Thread.ofVirtual().start(() -> serve(client));
            }
        } catch (IOException e) {
            ScreenTour.LOGGER.error("The fake server has stopped", e);
        }
    }

    public static InetSocketAddress address() {
        return (InetSocketAddress) socket.getLocalSocketAddress();
    }

    private static void serve(Socket client) {
        try {
            DataInputStream in = new DataInputStream(client.getInputStream());
            DataOutputStream out = new DataOutputStream(client.getOutputStream());
            byte[] handshake = readPacket(in);
            boolean status = handshake[handshake.length - 1] == NEXT_STATE_STATUS;
            while (true) {
                byte[] packet = readPacket(in);
                if (status && packet[0] == STATUS_REQUEST) {
                    byte[] answer = status().getBytes(StandardCharsets.UTF_8);
                    ByteArrayOutputStream body = new ByteArrayOutputStream();
                    body.write(STATUS_REQUEST);
                    writeVarInt(body, answer.length);
                    body.write(answer);
                    writePacket(out, body.toByteArray());
                } else if (status && packet[0] == PING) {
                    writePacket(out, packet);
                }
            }
        } catch (EOFException e) {
            // The client has seen enough.
        } catch (IOException e) {
            ScreenTour.LOGGER.warn("The fake server lost a client", e);
        }
    }

    private static String status() {
        var version = SharedConstants.getCurrentVersion();
        return "{\"version\":{\"name\":\"%s\",\"protocol\":%d},\"players\":{\"max\":100,\"online\":27},\"description\":\"Lullvane\"}"
            .formatted(version.getName(), version.getProtocolVersion());
    }

    private static byte[] readPacket(DataInputStream in) throws IOException {
        int length = 0;
        int shift = 0;
        int next;
        do {
            next = in.readUnsignedByte();
            length |= (next & 0x7F) << shift;
            shift += 7;
        } while ((next & 0x80) != 0);
        return in.readNBytes(length);
    }

    private static void writePacket(DataOutputStream out, byte[] packet) throws IOException {
        ByteArrayOutputStream framed = new ByteArrayOutputStream();
        writeVarInt(framed, packet.length);
        framed.write(packet);
        out.write(framed.toByteArray());
        out.flush();
    }

    private static void writeVarInt(ByteArrayOutputStream out, int value) {
        while ((value & ~0x7F) != 0) {
            out.write(value & 0x7F | 0x80);
            value >>>= 7;
        }
        out.write(value);
    }
}
