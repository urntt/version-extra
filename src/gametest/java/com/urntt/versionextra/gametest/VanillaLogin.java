package com.urntt.versionextra.gametest;

import com.google.common.base.Charsets;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.TimeUnit;

/** Logs in to a server the way the client of 1.8.9 does without Forge, and reports how the server answers. */
final class VanillaLogin {
	private static final int TIMEOUT_MILLIS = (int) TimeUnit.SECONDS.toMillis(30);
	private static final int PROTOCOL_VERSION = 47;
	private static final int LOGIN_STATE = 2;
	private static final int DISCONNECT = 0;

	/** Whether the server let the client go on. */
	final boolean accepted;
	/** Why it did not, as the JSON text it sent. */
	final String reason;

	private VanillaLogin(final boolean accepted, final String reason) {
		this.accepted = accepted;
		this.reason = reason;
	}

	static VanillaLogin attempt(final int port) throws IOException {
		try (Socket socket = new Socket()) {
			socket.setSoTimeout(TIMEOUT_MILLIS);
			socket.connect(new InetSocketAddress("127.0.0.1", port), TIMEOUT_MILLIS);
			DataOutputStream out = new DataOutputStream(socket.getOutputStream());

			ByteArrayOutputStream handshake = new ByteArrayOutputStream();
			writeVarInt(handshake, 0);
			writeVarInt(handshake, PROTOCOL_VERSION);
			// Forge's client adds a marker of its own to the address.
			writeString(handshake, "127.0.0.1");
			handshake.write(port >> 8);
			handshake.write(port);
			writeVarInt(handshake, LOGIN_STATE);
			writePacket(out, handshake);

			ByteArrayOutputStream loginStart = new ByteArrayOutputStream();
			writeVarInt(loginStart, 0);
			writeString(loginStart, "Vanilla");
			writePacket(out, loginStart);

			DataInputStream in = new DataInputStream(socket.getInputStream());
			readVarInt(in);
			if (readVarInt(in) != DISCONNECT) {
				return new VanillaLogin(true, "");
			}
			byte[] text = new byte[readVarInt(in)];
			in.readFully(text);
			return new VanillaLogin(false, new String(text, Charsets.UTF_8));
		}
	}

	private static void writePacket(final DataOutputStream out, final ByteArrayOutputStream packet) throws IOException {
		ByteArrayOutputStream framed = new ByteArrayOutputStream();
		writeVarInt(framed, packet.size());
		packet.writeTo(framed);
		framed.writeTo(out);
		out.flush();
	}

	private static void writeString(final ByteArrayOutputStream out, final String text) throws IOException {
		byte[] bytes = text.getBytes(Charsets.UTF_8);
		writeVarInt(out, bytes.length);
		out.write(bytes);
	}

	private static void writeVarInt(final ByteArrayOutputStream out, final int value) {
		int rest = value;
		while ((rest & ~0x7F) != 0) {
			out.write(rest & 0x7F | 0x80);
			rest >>>= 7;
		}
		out.write(rest);
	}

	private static int readVarInt(final DataInputStream in) throws IOException {
		int value = 0;
		int shift = 0;
		int next;
		do {
			next = in.readUnsignedByte();
			value |= (next & 0x7F) << shift;
			shift += 7;
		} while ((next & 0x80) != 0);
		return value;
	}
}
