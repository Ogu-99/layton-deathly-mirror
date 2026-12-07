package layton.desktop;

import com.nttdocomo.ui.IApplication;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import opendoja.host.DesktopLauncher;
import opendoja.host.LaunchConfig;

/** Run the chapter on the classpath as a desktop Java application. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        Properties chapter = readChapter();
        Path save = prepareSave(chapter.getProperty("chapter"));
        Class<? extends IApplication> game = Class.forName("c.Main").asSubclass(IApplication.class);
        LaunchConfig.Builder config = LaunchConfig.builder(game)
            .title("Professor Layton - Chapter " + chapter.getProperty("chapter"))
            .viewport(240, 240)
            .sourceUrl("http://mobage.gs.keitaiarchive.org/-global/jar/")
            .scratchpadSizes(new int[]{5000})
            .scratchpadPackedFile(save)
            .exitOnShutdown(true);

        for (String name : chapter.stringPropertyNames()) {
            config.parameter(name, chapter.getProperty(name));
        }

        // The game keeps control in its own frame loop. Staying in this JVM
        // lets IntelliJ breakpoints reach the recovered source directly.
        DesktopLauncher.launch(config.build());
    }

    private static Properties readChapter() throws Exception {
        Properties chapter = new Properties();
        try (InputStream stream = Main.class.getResourceAsStream("/chapter.properties")) {
            if (stream == null) {
                throw new IllegalStateException("Choose a chapter run configuration.");
            }
            chapter.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return chapter;
    }

    private static Path prepareSave(String chapter) throws Exception {
        Path path = Path.of("saves", "chapter-" + chapter + ".sp").toAbsolutePath();
        if (Files.exists(path)) {
            return path;
        }

        Files.createDirectories(path.getParent());
        try (InputStream stream = Main.class.getResourceAsStream("/initial-save.sp")) {
            if (stream == null) {
                throw new IllegalStateException("The chapter's initial save is missing.");
            }
            Files.copy(stream, path);
        }
        return path;
    }
}
