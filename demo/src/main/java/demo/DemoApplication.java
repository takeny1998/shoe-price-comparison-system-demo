package demo;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.io.IOException;

/** 시연 노트북이 보낸 요청을 한 줄씩 받아 네 서비스에 전하고 답을 돌려준다. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoApplication {
    public static void main(final String[] args) throws IOException {
        NotebookCommands.run(System.in, System.out);
    }
}
