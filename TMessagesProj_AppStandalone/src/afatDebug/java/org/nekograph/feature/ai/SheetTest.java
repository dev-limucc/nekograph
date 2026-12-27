package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.core.RichText;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.R;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** What Claude made of the text that is being written stands under it or takes its place. A chat is in front; the server is made up and in this app. */
public final class SheetTest {

    private static final String WRITTEN = "A text that somebody writes", ANSWER = "Made shorter";
    private static final String[] EVENTS = {
            "{\"type\":\"message_start\",\"message\":{\"usage\":{\"input_tokens\":9,\"output_tokens\":1}}}",
            "{\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"text\",\"text\":\"\"}}",
            "{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"" + ANSWER + "\"}}",
            "{\"type\":\"content_block_stop\",\"index\":0}",
            "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\"},\"usage\":{\"output_tokens\":4}}",
            "{\"type\":\"message_stop\"}"};

    private static AiSheet sheet;

    private SheetTest() {
    }

    public static String run(int account) throws IOException {
        final ServerSocket server = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"));
        new Thread(() -> {
            try {
                while (true) answer(server.accept());
            } catch (IOException e) {
                Check.say("the made-up server has ended");
            }
        }).start();
        final ChatActivityEnterView field = Proof.chat().getChatActivityEnterView();
        return new Proof("answer")
                .then(0, () -> {
                    Check.say(ClaudeTest.use("a made-up key", server.getLocalPort()));
                    ask(account, field);
                })
                .until(8000, SheetTest::isAnswered)
                .then(300, () -> press(R.string.NekoAiAdd))
                .then(700, () -> {
                    Check.same("the answer is added to the message", WRITTEN + "\n\n" + ANSWER, field.getFieldText());
                    ask(account, field);
                })
                .until(8000, SheetTest::isAnswered)
                .then(300, () -> press(R.string.NekoAiUse))
                .then(700, () -> Check.same("or takes its place", ANSWER, field.getFieldText()))
                .then(0, () -> {
                    field.setFieldText("");
                    ClaudeTest.use("none", 0);
                    server.close();
                }).run();
    }

    private static void ask(int account, ChatActivityEnterView field) {
        field.setFieldText(WRITTEN);
        sheet = new AiSheet(Proof.chat(), AiTool.REWRITE, RichText.of(account, field.getFieldText()), field);
        sheet.show();
    }

    private static boolean isAnswered() throws Exception {
        return SaveTest.field(sheet, "after") != null;
    }

    private static void press(int button) {
        Check.same("there is the button \"" + getString(button) + "\"", true, Check.press(sheet.getWindow().getDecorView(), getString(button)));
    }

    /** Reads one question to its end and answers it the way Anthropic's server does. */
    private static void answer(Socket socket) throws IOException {
        try (Socket s = socket) {
            final BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.ISO_8859_1));
            int length = 0;
            for (String line; (line = in.readLine()) != null && !line.isEmpty(); ) if (line.toLowerCase().startsWith("content-length:")) length = Integer.parseInt(line.substring(15).trim());
            while (length > 0 && in.read() >= 0) length--;
            final StringBuilder out = new StringBuilder("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\nConnection: close\r\n\r\n");
            for (String event : EVENTS) out.append("data: ").append(event).append("\n\n");
            s.getOutputStream().write(out.toString().getBytes(StandardCharsets.UTF_8));
        }
    }
}
