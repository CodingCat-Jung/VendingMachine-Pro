package util;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientSocketSender {

    private static final String SERVER_IP = System.getenv().getOrDefault("VENDING_SERVER_HOST", "127.0.0.1");
    private static final int SERVER_PORT = Integer.parseInt(System.getenv().getOrDefault("VENDING_SERVER_PORT", "9999"));
    private static final int TIMEOUT_MS = 3000;

    public static void sendData(String data) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);
            try (OutputStream out = socket.getOutputStream()) {
                out.write(data.getBytes(StandardCharsets.UTF_8));
                out.flush();
                System.out.println("[OK] 암호화된 데이터 전송 완료");
            }
        } catch (Exception e) {
            System.err.println("[ERR] 서버 전송 실패: " + e.getMessage());
        }
    }
}
